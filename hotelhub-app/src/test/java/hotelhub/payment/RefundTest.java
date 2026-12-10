package hotelhub.payment;

import hotelhub.exception.PaymentException;
import hotelhub.model.Booking;
import hotelhub.model.BookingBuilder;
import hotelhub.model.SingleRoom;
import hotelhub.model.DateRange;
import hotelhub.model.Guest;
import hotelhub.model.Email;
import hotelhub.model.MembershipLevel;
import hotelhub.model.Money;
import hotelhub.repository.InMemoryPaymentReceiptRepository;
import hotelhub.repository.InMemoryRefundRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

public class RefundTest {
    @org.junit.jupiter.api.Test
    void runChecks() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        policyBoundaries();
        cancellationExamples();
        originalGatewayAndDuplicateRefund();
        failedRefundCanBeRetried();
        unpaidAndZeroRefunds();
        repositoryChecks();
        System.out.println("PASS: all refund checks");
    }

    private static void policyBoundaries() {
        RefundPolicy policy = new HotelRefundPolicy();
        long[] days = {9, 7, 6, 4, 2, 1, 0, -1};
        String[] expected = {"174.00", "174.00", "87.00", "87.00", "87.00", "0.00", "0.00", "0.00"};
        for (MembershipLevel level : MembershipLevel.values()) {
            for (int i = 0; i < days.length; i++) {
                String amount = expected[i];
                if (level == MembershipLevel.GOLD) {
                    amount = "174.00";
                }
                equal(policy.calculate(new BigDecimal("174.00"), days[i], level), amount,
                        "Policy " + level + " at " + days[i] + " days");
            }
        }
        equal(policy.calculate(new BigDecimal("10.01"), 2, MembershipLevel.REGULAR),
                "5.01", "Half-up rounding");
        boolean rejected = false;
        try {
            policy.calculate(new BigDecimal("-1.00"), 7, MembershipLevel.GOLD);
        } catch (PaymentException error) {
            rejected = true;
        }
        check(rejected, "Negative paid amount rejected");
    }

    private static void cancellationExamples() {
        String[] today = {"2026-03-01", "2026-03-06", "2026-03-09"};
        String[] expected = {"174.00", "87.00", "0.00"};
        for (int i = 0; i < today.length; i++) {
            TrackingGateway gateway = new TrackingGateway();
            InMemoryRefundRepository refunds = new InMemoryRefundRepository();
            PaymentService service = service(gateway, refunds, today[i]);
            Booking booking = booking(i + 1, "174.00", MembershipLevel.REGULAR);
            check(service.pay(booking), "Pay before R" + (i + 1));
            equal(service.refund(booking).amount(), expected[i], "R" + (i + 1));
            int count = i == 2 ? 0 : 1;
            check(gateway.refundCalls == count, "R" + (i + 1) + " provider calls");
            check(refunds.findByMonth(YearMonth.of(2026, 3)).size() == count,
                    "R" + (i + 1) + " stored records");
        }
        TrackingGateway gateway = new TrackingGateway();
        PaymentService service = service(gateway, new InMemoryRefundRepository(), "2026-03-09");
        Booking gold = booking(4, "1702.56", MembershipLevel.GOLD);
        service.pay(gold);
        equal(service.refund(gold).amount(), "1702.56", "R4 GOLD one day before arrival");
    }

    private static void originalGatewayAndDuplicateRefund() {
        TrackingGateway original = new TrackingGateway();
        TrackingGateway selected = new TrackingGateway();
        InMemoryRefundRepository refunds = new InMemoryRefundRepository();
        PaymentService service = service(original, refunds, "2026-02-28");
        Booking booking = booking(10, "174.00", MembershipLevel.REGULAR);
        service.pay(booking);
        service.setGateway(selected);
        equal(service.refund(booking).amount(), "174.00", "Original provider refund");
        check(original.refundCalls == 1 && selected.refundCalls == 0,
                "Refund ignores currently selected gateway");
        RefundRecord record = refunds.findByBookingId(10).orElseThrow();
        check(record.date().equals(LocalDate.of(2026, 2, 28)), "Date comes from injected Clock");
        check(refunds.findByMonth(YearMonth.of(2026, 2)).size() == 1
                && refunds.findByMonth(YearMonth.of(2026, 3)).isEmpty(), "Use refund month, not arrival month");
        boolean rejected = false;
        try {
            service.refund(booking);
        } catch (PaymentException error) {
            rejected = true;
        }
        check(rejected && original.refundCalls == 1, "Repeated refund blocked before provider call");
    }

    private static void failedRefundCanBeRetried() {
        TrackingGateway gateway = new TrackingGateway();
        InMemoryRefundRepository refunds = new InMemoryRefundRepository();
        PaymentService service = service(gateway, refunds, "2026-03-06");
        Booking booking = booking(20, "174.00", MembershipLevel.REGULAR);
        service.pay(booking);
        gateway.failRefund = true;
        boolean failed = false;
        try {
            service.refund(booking);
        } catch (PaymentException error) {
            failed = true;
        }
        check(failed, "Provider failure reaches caller");
        check(refunds.findByBookingId(20).isEmpty()
                && refunds.findByMonth(YearMonth.of(2026, 3)).isEmpty(), "Failed refund is not recorded");
        gateway.failRefund = false;
        equal(service.refund(booking).amount(), "87.00", "Retry after failed refund");
        check(refunds.findByMonth(YearMonth.of(2026, 3)).size() == 1, "One successful refund record");
    }

    private static void unpaidAndZeroRefunds() {
        TrackingGateway gateway = new TrackingGateway();
        InMemoryRefundRepository refunds = new InMemoryRefundRepository();
        PaymentService service = service(gateway, refunds, "2026-03-09");
        equal(service.refund(booking(30, "174.00", MembershipLevel.GOLD)).amount(),
                "0.00", "R5 unpaid GOLD booking has no refund");
        check(gateway.refundCalls == 0, "Unpaid refund skips provider");
        Booking booking = booking(31, "174.00", MembershipLevel.REGULAR);
        service.pay(booking);
        equal(service.refund(booking).amount(), "0.00", "Late cancellation has zero refund");
        check(gateway.refundCalls == 0 && refunds.findByMonth(YearMonth.of(2026, 3)).isEmpty(),
                "Zero refund skips provider and repository");
    }

    private static void repositoryChecks() {
        InMemoryRefundRepository refunds = new InMemoryRefundRepository();
        RefundRecord record = new RefundRecord(40, money("87.00"), LocalDate.of(2026, 3, 6));
        refunds.save(record);
        List<RefundRecord> records = refunds.findByMonth(YearMonth.of(2026, 3));
        boolean immutable = false;
        try {
            records.clear();
        } catch (UnsupportedOperationException error) {
            immutable = true;
        }
        check(immutable, "Report results cannot modify repository");
        boolean duplicate = false;
        try {
            refunds.save(record);
        } catch (PaymentException error) {
            duplicate = true;
        }
        check(duplicate && refunds.findByMonth(YearMonth.of(2026, 3)).size() == 1,
                "Repository rejects duplicate refund records");
        boolean zeroRejected = false;
        try {
            new RefundRecord(41, money("0.00"), LocalDate.of(2026, 3, 6));
        } catch (PaymentException error) {
            zeroRejected = true;
        }
        check(zeroRejected, "Only positive refunds can be recorded");
    }

    private static PaymentService service(TrackingGateway gateway, InMemoryRefundRepository refunds,
                                          String today) {
        Clock clock = Clock.fixed(Instant.parse(today + "T12:00:00Z"), ZoneOffset.UTC);
        return new PaymentService(gateway, new InMemoryPaymentReceiptRepository(),
                new HotelRefundPolicy(), refunds, clock);
    }

    private static Booking booking(int id, String amount, MembershipLevel level) {
        return new BookingBuilder()
                .guest(new Guest("Guest", new Email("guest@example.com"), null, level))
                .room(new SingleRoom(101))
                .dates(new DateRange(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 13)))
                .build(id, money(amount));
    }

    private static Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }

    private static void equal(BigDecimal actual, String expected, String label) {
        check(actual.equals(new BigDecimal(expected)), label + " = " + expected);
    }

    private static void check(boolean result, String label) {
        if (!result) {
            throw new AssertionError(label);
        }
        System.out.println("PASS: " + label);
    }

    private static class TrackingGateway implements PaymentGateway {
        private int refundCalls;
        private boolean failRefund;

        @Override
        public PaymentReceipt charge(int bookingId, Money amount) {
            return new PaymentReceipt(bookingId, this, Optional.of("test-" + bookingId), amount);
        }

        @Override
        public void refund(PaymentReceipt receipt, Money amount) {
            receipt.validateRefund(this, amount);
            refundCalls++;
            if (failRefund) {
                throw new PaymentException("Provider refund failed");
            }
        }
    }
}
