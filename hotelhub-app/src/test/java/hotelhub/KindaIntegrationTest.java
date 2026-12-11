package hotelhub;

import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.exception.InvalidBookingDateException;
import hotelhub.exception.PaymentException;
import hotelhub.exception.RoomNotAvailableException;
import hotelhub.housekeeping.HousekeepingService;
import hotelhub.model.*;
import hotelhub.notification.*;
import hotelhub.payment.*;
import hotelhub.pricing.*;
import hotelhub.report.ReportService;
import hotelhub.report.TextReportExporter;
import hotelhub.repository.*;
import hotelhub.service.BookingService;
import hotelhub.state.BookingStatus;
import hotelhub.ui.ManagerMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class KindaIntegrationTest {
    @TempDir Path folder;

    @Test
    void declinedPaymentKeepsRealBookingPendingAndRetryConfirmsIt() {
        Setup setup = new Setup("2026-11-01");
        Booking booking = setup.book(setup.suite, "2026-11-01", "2026-11-21", MembershipLevel.REGULAR);
        assertEquals(money("3784.50"), booking.getTotal());
        setup.payments.setGateway(setup.globalPay);
        assertThrows(PaymentException.class, () -> setup.bookings.pay(booking.getId()));
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertTrue(setup.receipts.findByBookingId(booking.getId()).isEmpty());
        assertEquals(1, setup.audit.getEntries().size());
        setup.payments.setGateway(setup.payFast);
        setup.bookings.pay(booking.getId());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(2, setup.audit.getEntries().size());
        assertThrows(InvalidStateTransitionException.class, () -> setup.bookings.pay(booking.getId()));
        assertEquals(1, setup.fastClient.chargeCalls);
    }

    @Test
    void checkoutNotifiesAllObserversCreatesTaskAndCleaningUpdatesTheSharedRoom() {
        Setup setup = new Setup("2026-03-10");
        Booking booking = setup.book(setup.single, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR);
        setup.bookings.pay(booking.getId());
        setup.bookings.checkIn(booking.getId());
        assertEquals(RoomStatus.OCCUPIED, setup.single.getStatus());
        setup.bookings.checkOut(booking.getId());
        assertEquals(BookingStatus.CHECKED_OUT, booking.getStatus());
        assertEquals(RoomStatus.DIRTY, setup.single.getStatus());
        assertEquals(1, setup.housekeeping.listTasks().size());
        assertEquals(4, setup.audit.getEntries().size());
        assertEquals(4, setup.email.toString().lines().count());
        assertEquals(0, setup.sms.size());
        setup.housekeeping.markCleaned(setup.housekeeping.listTasks().get(0).id());
        assertEquals(RoomStatus.AVAILABLE, setup.rooms.findById(101).orElseThrow().getStatus());
        assertThrows(InvalidStateTransitionException.class, () -> setup.bookings.checkOut(booking.getId()));
        assertEquals(1, setup.housekeeping.listTasks().size());
    }

    @Test
    void successfulRefundUsesOriginalProviderAndFeedsNoorsReport() {
        Setup setup = new Setup("2026-03-06");
        Booking cancelled = setup.book(setup.single, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR);
        Booking confirmed = setup.book(setup.single, "2026-03-13", "2026-03-16", MembershipLevel.REGULAR);
        setup.bookings.pay(cancelled.getId());
        setup.bookings.pay(confirmed.getId());
        setup.payments.setGateway(setup.globalPay);
        assertEquals(money("87.00"), setup.bookings.cancel(cancelled.getId()));
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
        assertEquals(1, setup.fastClient.refundCalls);
        assertEquals(money("87.00"), setup.reports.generate(YearMonth.of(2026, 3)).revenue());
        assertEquals(3, setup.reports.generate(YearMonth.of(2026, 3)).bookedRoomNights());
        assertThrows(InvalidStateTransitionException.class, () -> setup.bookings.cancel(cancelled.getId()));
        assertEquals(1, setup.fastClient.refundCalls);
    }

    @Test
    void failedRefundLeavesBookingConfirmedAndEmitsNoCancellation() {
        Setup setup = new Setup("2026-03-06");
        setup.payments.setGateway(new GlobalPayAdapter(new GlobalPayGateway() {
            @Override
            public void refund(String token, String reference, BigDecimal amount) throws GlobalPayException {
                throw new GlobalPayException("Refund unavailable");
            }
        }, "demo", "USD"));
        Booking booking = setup.book(setup.single, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR);
        setup.bookings.pay(booking.getId());
        assertThrows(PaymentException.class, () -> setup.bookings.cancel(booking.getId()));
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertTrue(setup.refunds.findByMonth(YearMonth.of(2026, 3)).isEmpty());
        assertEquals(2, setup.audit.getEntries().size());
        assertFalse(setup.email.toString().contains("CANCELLED"));
        assertEquals(money("174.00"), setup.reports.generate(YearMonth.of(2026, 3)).revenue());
    }

    @Test
    void unpaidAndZeroRefundCancellationsSkipSdkButStillPublishCancellation() {
        Setup setup = new Setup("2026-03-09");
        Booking unpaid = setup.book(setup.single, "2026-03-10", "2026-03-13", MembershipLevel.GOLD);
        assertEquals(money("0.00"), setup.bookings.cancel(unpaid.getId()));
        Booking paid = setup.book(setup.single, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR);
        setup.bookings.pay(paid.getId());
        assertEquals(money("0.00"), setup.bookings.cancel(paid.getId()));
        assertEquals(0, setup.fastClient.refundCalls);
        assertTrue(setup.refunds.findByMonth(YearMonth.of(2026, 3)).isEmpty());
        assertEquals(2, setup.audit.getEntries().stream().filter(entry -> entry.endsWith("CANCELLED")).count());
    }

    @Test
    void stateDateAndRoomGuardsRunBeforeSideEffects() {
        Setup setup = new Setup("2026-03-09");
        Booking booking = setup.book(setup.single, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR);
        assertThrows(InvalidStateTransitionException.class, () -> setup.bookings.checkIn(booking.getId()));
        setup.bookings.pay(booking.getId());
        assertThrows(InvalidStateTransitionException.class, () -> setup.bookings.checkIn(booking.getId()));
        assertThrows(InvalidStateTransitionException.class, () -> setup.bookings.markNoShow(booking.getId()));
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(RoomStatus.AVAILABLE, setup.single.getStatus());
        assertEquals(2, setup.audit.getEntries().size());
        assertTrue(setup.housekeeping.listTasks().isEmpty());
    }

    @Test
    void dirtyCheckinIsRejectedAndNoShowDoesNotRefundEvenForGold() {
        Setup setup = new Setup("2026-03-10");
        Booking booking = setup.book(setup.single, "2026-03-10", "2026-03-13", MembershipLevel.GOLD);
        setup.bookings.pay(booking.getId());
        setup.single.setStatus(RoomStatus.DIRTY);
        assertThrows(RoomNotAvailableException.class, () -> setup.bookings.checkIn(booking.getId()));
        setup.bookings.markNoShow(booking.getId());
        assertEquals(BookingStatus.NO_SHOW, booking.getStatus());
        assertEquals(0, setup.fastClient.refundCalls);
        assertTrue(setup.refunds.findByMonth(YearMonth.of(2026, 3)).isEmpty());
        assertFalse(booking.blocksDates());
    }

    @Test
    void overlapAndMaintenanceAreRejectedAndAdjacentDatesAreAccepted() {
        Setup setup = new Setup("2026-03-01");
        setup.book(setup.single, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR);
        assertThrows(RoomNotAvailableException.class,
                () -> setup.book(setup.single, "2026-03-12", "2026-03-14", MembershipLevel.REGULAR));
        setup.book(setup.single, "2026-03-13", "2026-03-15", MembershipLevel.REGULAR);
        setup.suite.setStatus(RoomStatus.MAINTENANCE);
        assertThrows(RoomNotAvailableException.class,
                () -> setup.book(setup.suite, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR));
        assertEquals(2, setup.bookings.listBookings().size());
        assertThrows(UnsupportedOperationException.class, () -> setup.bookings.listBookings().clear());
    }

    @Test
    void managerMenuSwitchesFuturePaymentsAndPricingAndExportsActualReport() throws Exception {
        Setup setup = new Setup("2026-11-01");
        BookingBuilder builder = setup.builder(setup.doubleRoom, "2026-11-05", "2026-11-07", MembershipLevel.SILVER)
                .addExtra(BookingExtra.EXTRA_BED);
        Booking existing = setup.bookings.create(builder);
        assertEquals(money("231.42"), existing.getTotal());
        Path reportFile = folder.resolve("report.txt");
        String commands = "bad\n4\n2\n5\n2026-13\n6\n2026-11\n" + reportFile + "\n0\n";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new ManagerMenu(new Scanner(commands), new PrintStream(output), setup.pricing,
                new StandardPricing(), new RamadanPricing(), setup.payments, setup.payFast,
                setup.globalPay, setup.reports, new TextReportExporter()).run();
        assertEquals(money("231.42"), existing.getTotal());
        assertEquals(money("207.06"), setup.pricing.calculate(builder));
        setup.bookings.pay(existing.getId());
        assertSame(setup.globalPay, setup.receipts.findByBookingId(existing.getId()).orElseThrow().gateway());
        assertTrue(output.toString().contains("Invalid month."));
        assertTrue(Files.readString(reportFile).contains("Revenue: 0.00"));
        assertEquals(money("231.42"), setup.reports.generate(YearMonth.of(2026, 11)).revenue());
    }

    @Test
    void guestEmailAndDateValidationUseTheRealDomain() {
        assertThrows(IllegalArgumentException.class, () -> new Email("ahmad.mail.com"));
        assertThrows(IllegalArgumentException.class,
                () -> new DateRange(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 10)));
        assertThrows(NullPointerException.class, () -> new BookingBuilder().pricingContext());
    }

    @Test
    void pastArrivalIsRejectedBeforeSavingOrPublishingAnything() {
        Setup setup = new Setup("2026-12-11");
        InvalidBookingDateException error = assertThrows(InvalidBookingDateException.class,
                () -> setup.book(setup.single, "2026-11-10", "2026-11-13", MembershipLevel.REGULAR));
        assertEquals("Check-in date cannot be before today", error.getMessage());
        assertThrows(InvalidBookingDateException.class,
                () -> setup.book(setup.single, "2026-12-10", "2026-12-12", MembershipLevel.REGULAR));
        assertTrue(setup.bookings.listBookings().isEmpty());
        assertTrue(setup.audit.getEntries().isEmpty());
        assertEquals(0, setup.email.size());
        assertEquals(0, setup.sms.size());
        assertEquals(0, setup.fastClient.chargeCalls);
        assertEquals(RoomStatus.AVAILABLE, setup.single.getStatus());
        Booking valid = setup.book(setup.single, "2026-12-11", "2026-12-12", MembershipLevel.REGULAR);
        assertEquals(1, valid.getId());
    }

    @Test
    void arrivalTodayAndInFutureAreAcceptedUsingTheInjectedClock() {
        Setup setup = new Setup("2026-12-11");
        Booking today = setup.book(setup.single, "2026-12-11", "2026-12-12", MembershipLevel.REGULAR);
        Booking future = setup.book(setup.single, "2026-12-12", "2026-12-14", MembershipLevel.REGULAR);
        assertEquals(BookingStatus.PENDING, today.getStatus());
        assertEquals(BookingStatus.PENDING, future.getStatus());
        assertEquals(2, setup.bookings.listBookings().size());
    }

    @Test
    void redoCreationCannotRestoreAnArrivalThatHasBecomePast() {
        Setup setup = new Setup("2026-12-11");
        Booking booking = setup.book(setup.single, "2026-12-11", "2026-12-12", MembershipLevel.REGULAR);
        setup.bookings.removePending(booking.getId());
        Clock tomorrow = Clock.fixed(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
        BookingService nextDay = new BookingService(setup.bookingRepository, setup.rooms, setup.pricing,
                setup.payments, event -> fail("A rejected redo must not publish an event"), setup.housekeeping, tomorrow);
        assertThrows(InvalidBookingDateException.class, () -> nextDay.restoreCreated(booking));
        assertTrue(nextDay.listBookings().isEmpty());
    }

    @Test
    void bookingUsesTheSharedRoomFromTheRepository() {
        Setup setup = new Setup("2026-03-10");
        Booking booking = setup.book(new SingleRoom(101), "2026-03-10", "2026-03-13",
                MembershipLevel.REGULAR);
        assertSame(setup.single, booking.getRoom());
    }

    @Test
    void completedStayStillPreventsOverlappingBookedDates() {
        Setup setup = new Setup("2026-03-10");
        Booking booking = setup.book(setup.single, "2026-03-10", "2026-03-13",
                MembershipLevel.REGULAR);
        setup.bookings.pay(booking.getId());
        setup.bookings.checkIn(booking.getId());
        setup.bookings.checkOut(booking.getId());
        setup.housekeeping.markCleaned(setup.housekeeping.listTasks().get(0).id());
        assertThrows(RoomNotAvailableException.class,
                () -> setup.book(setup.single, "2026-03-12", "2026-03-14", MembershipLevel.REGULAR));
        assertEquals(BookingStatus.PENDING,
                setup.book(setup.single, "2026-03-13", "2026-03-15", MembershipLevel.REGULAR).getStatus());
    }

    private static Money money(String value) {
        return new Money(new BigDecimal(value));
    }

    private static class Setup {
        final InMemoryRoomRepository rooms = new InMemoryRoomRepository();
        final InMemoryBookingRepository bookingRepository = new InMemoryBookingRepository();
        final InMemoryPaymentReceiptRepository receipts = new InMemoryPaymentReceiptRepository();
        final InMemoryRefundRepository refunds = new InMemoryRefundRepository();
        final Room single = new SingleRoom(101);
        final Room doubleRoom = new DoubleRoom(201);
        final Room suite = new SuiteRoom(301);
        final CountingPayFast fastClient = new CountingPayFast();
        final PaymentGateway payFast = new PayFastAdapter(fastClient, "demo", "USD");
        final PaymentGateway globalPay = new GlobalPayAdapter(new GlobalPayGateway(), "demo", "USD");
        final PricingService pricing = new PricingService(new StandardPricing(), new PriceCalculatorFactory(
                new BaseRoomPrice(), Map.of(BookingExtra.EXTRA_BED, ExtraBedDecorator::new,
                BookingExtra.AIRPORT_PICKUP, AirportPickupDecorator::new,
                BookingExtra.LATE_CHECKOUT, LateCheckoutDecorator::new)));
        final HousekeepingService housekeeping = new HousekeepingService(rooms);
        final ByteArrayOutputStream email = new ByteArrayOutputStream();
        final ByteArrayOutputStream sms = new ByteArrayOutputStream();
        final InMemoryAuditLog audit;
        final PaymentService payments;
        final BookingService bookings;
        final ReportService reports = new ReportService(rooms, bookingRepository, refunds);

        Setup(String date) {
            Clock clock = Clock.fixed(Instant.parse(date + "T12:00:00Z"), ZoneOffset.UTC);
            rooms.save(single);
            rooms.save(doubleRoom);
            rooms.save(suite);
            audit = new InMemoryAuditLog(clock);
            payments = new PaymentService(payFast, receipts, new HotelRefundPolicy(), refunds, clock);
            InMemoryBookingEventPublisher events = new InMemoryBookingEventPublisher();
            events.subscribe(new HousekeepingListener(housekeeping));
            events.subscribe(new AuditLogListener(audit));
            events.subscribe(new EmailListener(new PrintStream(email)));
            events.subscribe(new SmsListener(new PrintStream(sms)));
            bookings = new BookingService(bookingRepository, rooms, pricing, payments, events, housekeeping, clock);
        }

        BookingBuilder builder(Room room, String start, String end, MembershipLevel level) {
            return new BookingBuilder().guest(new Guest("Guest", new Email("guest@example.com"), null, level))
                    .room(room).dates(new DateRange(LocalDate.parse(start), LocalDate.parse(end)));
        }

        Booking book(Room room, String start, String end, MembershipLevel level) {
            return bookings.create(builder(room, start, end, level));
        }
    }

    private static class CountingPayFast extends PayFastClient {
        int chargeCalls;
        int refundCalls;

        @Override
        public int makeTxn(String key, long cents, String currency) {
            chargeCalls++;
            return super.makeTxn(key, cents, currency);
        }

        @Override
        public int reverseTxn(String key, long cents) {
            refundCalls++;
            return super.reverseTxn(key, cents);
        }
    }
}
