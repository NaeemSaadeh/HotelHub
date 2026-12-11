package hotelhub;

import hotelhub.repository.InMemoryRoomRepository;
import hotelhub.repository.RoomRepository;
import hotelhub.room.DoubleRoomFactory;
import hotelhub.room.RoomLoader;
import hotelhub.room.SingleRoomFactory;
import hotelhub.room.SuiteRoomFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Scanner;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import com.thirdparty.PayFastClient;
import com.thirdparty.GlobalPayGateway;
import hotelhub.command.CommandHistory;
import hotelhub.housekeeping.HousekeepingService;
import hotelhub.model.BookingExtra;
import hotelhub.notification.*;
import hotelhub.payment.*;
import hotelhub.pricing.*;
import hotelhub.repository.*;
import hotelhub.report.ReportService;
import hotelhub.report.TextReportExporter;
import hotelhub.service.BookingService;
import hotelhub.ui.*;

public class Main {
    public static void main(String[] args) {
        Path roomsFile = Path.of("rooms.txt");
        if (args.length > 0) {
            roomsFile = Path.of(args[0]);
        } else if (!Files.exists(roomsFile)) {
            roomsFile = Path.of("..", "rooms.txt");
        }

        try {
            Clock clock = Clock.systemDefaultZone();
            if (args.length > 1) {
                clock = Clock.fixed(LocalDate.parse(args[1]).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
            }
            ApplicationContext app = createContext(roomsFile, clock, System.out);
            Scanner input = new Scanner(System.in);
            ReceptionistMenu receptionist = new ReceptionistMenu(app.bookings(), app.rooms(), app.history(), input, System.out);
            HousekeepingMenu housekeeping = new HousekeepingMenu(app.housekeeping(), input, System.out);
            ManagerMenu manager = new ManagerMenu(input, System.out, app.pricing(), new StandardPricing(),
                    new RamadanPricing(), app.payments(), app.payFast(), app.globalPay(), app.reports(), new TextReportExporter());
            Path config = roomsFile;
            AcceptanceScenarios scenarios = new AcceptanceScenarios((testClock, testOutput) -> {
                try {
                    return createContext(config, testClock, testOutput);
                } catch (IOException error) {
                    throw new UncheckedIOException(error);
                }
            }, System.out);
            boolean running = true;
            while (running) {
                System.out.println("HotelHub | Today: " + LocalDate.now(clock));
                System.out.println("1. Receptionist  2. Housekeeping  3. Manager");
                System.out.println("4. Run acceptance scenarios  5. Audit log  0. Exit");
                if (!input.hasNextLine()) {
                    return;
                }
                switch (input.nextLine().trim()) {
                    case "1": receptionist.run(); break;
                    case "2": housekeeping.run(); break;
                    case "3": manager.run(); break;
                    case "4": scenarios.run(); break;
                    case "5":
                        for (String entry : app.audit().getEntries()) {
                            System.out.println(entry);
                        }
                        break;
                    case "0": running = false; break;
                    default: System.out.println("Choose a listed option.");
                }
            }
        } catch (IOException | IllegalArgumentException error) {
            System.err.println("Could not start HotelHub: " + error.getMessage());
        }
    }

    public static ApplicationContext createContext(Path roomsFile, Clock clock, PrintStream output) throws IOException {
        RoomLoader loader = new RoomLoader(Map.of(
                "SINGLE", new SingleRoomFactory(),
                "DOUBLE", new DoubleRoomFactory(),
                "SUITE", new SuiteRoomFactory()));
        RoomRepository rooms = new InMemoryRoomRepository();
        loader.load(roomsFile).forEach(rooms::save);
        BookingRepository bookingRepository = new InMemoryBookingRepository();
        PaymentReceiptRepository receipts = new InMemoryPaymentReceiptRepository();
        RefundRepository refunds = new InMemoryRefundRepository();
        PaymentGateway payFast = new PayFastAdapter(new PayFastClient(), "demo", "USD");
        PaymentGateway globalPay = new GlobalPayAdapter(new GlobalPayGateway(), "demo", "USD");
        PaymentService payments = new PaymentService(payFast, receipts, new HotelRefundPolicy(), refunds, clock);
        PricingService pricing = new PricingService(new StandardPricing(), new PriceCalculatorFactory(
                new BaseRoomPrice(), Map.of(BookingExtra.EXTRA_BED, ExtraBedDecorator::new,
                BookingExtra.AIRPORT_PICKUP, AirportPickupDecorator::new,
                BookingExtra.LATE_CHECKOUT, LateCheckoutDecorator::new)));
        HousekeepingService housekeeping = new HousekeepingService(rooms);
        InMemoryAuditLog audit = new InMemoryAuditLog(clock);
        InMemoryBookingEventPublisher events = new InMemoryBookingEventPublisher();
        events.subscribe(new HousekeepingListener(housekeeping));
        events.subscribe(new AuditLogListener(audit));
        events.subscribe(new EmailListener(output));
        events.subscribe(new SmsListener(output));
        BookingService bookings = new BookingService(bookingRepository, rooms, pricing, payments, events, housekeeping, clock);
        ReportService reports = new ReportService(rooms, bookingRepository, refunds);
        CommandHistory history = new CommandHistory(audit::record);
        return new ApplicationContext(rooms, bookingRepository, refunds, bookings, payments, pricing,
                reports, housekeeping, audit, history, payFast, globalPay);
    }
}
