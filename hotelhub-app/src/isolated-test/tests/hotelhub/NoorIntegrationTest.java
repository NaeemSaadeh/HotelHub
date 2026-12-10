package hotelhub;

import hotelhub.model.*;
import hotelhub.payment.*;
import hotelhub.pricing.*;
import hotelhub.report.*;
import hotelhub.repository.InMemoryRoomRepository;
import hotelhub.ui.ManagerMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

import static hotelhub.model.BookingExtra.EXTRA_BED;
import static hotelhub.model.MembershipLevel.SILVER;
import static org.junit.jupiter.api.Assertions.*;

class NoorIntegrationTest {
    @TempDir Path folder;
    private final PricingStrategy standard = new StandardPricing();
    private final PricingStrategy ramadan = new RamadanPricing();
    private final PricingService pricing = new PricingService(standard,
            new PriceCalculatorFactory(new BaseRoomPrice(), Map.of(EXTRA_BED, ExtraBedDecorator::new)));

    @Test
    void p5PriceSnapshotStaysTheSameAfterTheManagerSwitchesThePolicy() {
        DateRange dates = dates("2026-11-05", "2026-11-07");
        var builder = new BookingBuilder(new PricingContext(new DoubleRoom(201), dates, SILVER, Set.of(EXTRA_BED)));
        var booking = new Booking(dates, pricing.calculate(builder), true, true);
        pricing.setStrategy(ramadan);
        assertEquals(new BigDecimal("231.42"), booking.getTotal().amount());
        assertEquals(new BigDecimal("207.06"), pricing.calculate(builder).amount());
    }

    @Test
    void countsOnlyEligibleNightsInMonthAndAttributesMoneyByTransactionRules() {
        var rooms = new InMemoryRoomRepository();
        rooms.save(new SingleRoom(101));
        rooms.save(new SingleRoom(102));
        List<Booking> bookings = List.of(
                booking("2028-01-30", "2028-02-03", "400", true),
                booking("2028-02-28", "2028-03-03", "500", true),
                booking("2028-02-26", "2028-02-29", "700", false),
                booking("2028-02-01", "2028-02-04", "800", false),
                booking("2028-02-10", "2028-02-11", "900", false),
                booking("2028-01-29", "2028-02-01", "300", true));
        var service = new ReportService(rooms, () -> bookings,
                month -> month.equals(YearMonth.of(2028, 2))
                        ? List.of(new RefundRecord(1, money("100"), LocalDate.of(2028, 2, 1)))
                        : List.of());

        MonthlyReport report = service.generate(YearMonth.of(2028, 2));
        assertEquals(4, report.bookedRoomNights());
        assertEquals(58, report.capacityRoomNights());
        assertEquals(new BigDecimal("0.0690"), report.occupancyRate());
        assertEquals(money("400"), report.revenue());
        assertEquals(money("700"), service.generate(YearMonth.of(2028, 1)).revenue());
    }

    @Test
    void handlesZeroCapacity() {
        var service = new ReportService(new InMemoryRoomRepository(), List::of, month -> List.of());
        MonthlyReport report = service.generate(YearMonth.of(2028, 2));
        assertEquals(0, report.occupancyRate().signum());
        assertEquals(money("0"), report.revenue());
    }

    @Test
    void managerSwitchesPoliciesAndProvidersAndRecoversFromBadInput() throws Exception {
        Path path = folder.resolve("report.txt");
        String commands = "invalid\n4\n3\n2\n5\n2028-13\n5\n2028-02\n6\n2028-02\n" + path + "\n0\n";
        var output = new ByteArrayOutputStream();
        var payments = new PaymentService();
        PaymentGateway payFast = new PaymentGateway() {};
        PaymentGateway globalPay = new PaymentGateway() {};
        var reports = new ReportService(new InMemoryRoomRepository(), List::of, month -> List.of());
        var menu = new ManagerMenu(new Scanner(commands), new PrintStream(output), pricing, standard,
                ramadan, payments, payFast, globalPay, reports, new TextReportExporter());
        menu.run();
        assertSame(payFast, payments.selectedGateway());
        assertTrue(output.toString().contains("GlobalPay selected."));
        assertTrue(output.toString().contains("Invalid month."));
        assertTrue(output.toString().contains("HotelHub report for 2028-02"));
        assertEquals(reports.generate(YearMonth.of(2028, 2)).asText(), Files.readString(path));
        var builder = new BookingBuilder(new PricingContext(new DoubleRoom(201),
                dates("2026-11-05", "2026-11-07"), SILVER, Set.of(EXTRA_BED)));
        assertEquals(money("207.06"), pricing.calculate(builder));
    }

    private Booking booking(String start, String end, String amount, boolean eligible) {
        return new Booking(dates(start, end), money(amount), eligible, eligible);
    }

    private DateRange dates(String start, String end) {
        return new DateRange(LocalDate.parse(start), LocalDate.parse(end));
    }

    private Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }
}
