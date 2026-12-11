package hotelhub;

import hotelhub.command.CancelBookingCommand;
import hotelhub.command.CheckOutCommand;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.exception.PaymentException;
import hotelhub.exception.RoomNotAvailableException;
import hotelhub.model.*;
import hotelhub.pricing.RamadanPricing;
import hotelhub.state.BookingStatus;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public class AcceptanceScenarios {
    private final BiFunction<Clock, PrintStream, ApplicationContext> factory;
    private final PrintStream output;
    private ByteArrayOutputStream notifications;
    private int passed;

    public AcceptanceScenarios(BiFunction<Clock, PrintStream, ApplicationContext> factory, PrintStream output) {
        this.factory = factory;
        this.output = output;
    }

    public int run() {
        passed = 0;
        check("P1", "174.00", () -> p1(fresh("2026-03-01")).getTotal().amount().toString());
        check("P2", "231.42", () -> p2(fresh("2026-11-01")).getTotal().amount().toString());
        check("P3", "1702.56", () -> p3(fresh("2026-06-01")).getTotal().amount().toString());
        check("P4", "266.22", () -> {
            ApplicationContext app = fresh("2026-02-01");
            app.pricing().setStrategy(new RamadanPricing());
            return app.bookings().create(builder(app, 201, "2026-02-15", "2026-02-18", MembershipLevel.REGULAR))
                    .getTotal().amount().toString();
        });
        check("P5", "231.42", () -> {
            ApplicationContext app = fresh("2026-11-01");
            Booking booking = p2(app);
            app.pricing().setStrategy(new RamadanPricing());
            return booking.getTotal().amount().toString();
        });
        check("Y1", "CONFIRMED", () -> {
            ApplicationContext app = fresh("2026-03-01");
            Booking booking = p1(app);
            app.bookings().pay(booking.getId());
            return booking.getStatus().name();
        });
        ApplicationContext paymentApp = fresh("2026-11-01");
        Booking expensive = paymentApp.bookings().create(builder(paymentApp, 301, "2026-11-01", "2026-11-21", MembershipLevel.REGULAR));
        check("Y2", "Declined; PENDING; 3784.50", () -> {
            paymentApp.payments().setGateway(paymentApp.globalPay());
            try {
                paymentApp.bookings().pay(expensive.getId());
                return "Unexpected success";
            } catch (PaymentException error) {
                return "Declined; " + expensive.getStatus() + "; " + expensive.getTotal().amount();
            }
        });
        check("Y3", "CONFIRMED", () -> {
            paymentApp.payments().setGateway(paymentApp.payFast());
            paymentApp.bookings().pay(expensive.getId());
            return expensive.getStatus().name();
        });
        check("R1", "174.00", () -> cancelP1("2026-03-01"));
        check("R2", "87.00", () -> cancelP1("2026-03-06"));
        check("R3", "0.00", () -> cancelP1("2026-03-09"));
        check("R4", "1702.56", () -> {
            ApplicationContext app = fresh("2026-06-30");
            Booking booking = p3(app);
            app.bookings().pay(booking.getId());
            return app.bookings().cancel(booking.getId()).amount().toString();
        });
        check("R5", "CANCELLED; 0.00", () -> {
            ApplicationContext app = fresh("2026-03-01");
            Booking booking = p1(app);
            Money refund = app.bookings().cancel(booking.getId());
            return booking.getStatus() + "; " + refund.amount();
        });
        check("L1", "Rejected", () -> {
            ApplicationContext app = fresh("2026-03-01");
            app.bookings().create(builder(app, 201, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR));
            try {
                app.bookings().create(builder(app, 201, "2026-03-12", "2026-03-14", MembershipLevel.REGULAR));
                return "Accepted";
            } catch (RoomNotAvailableException error) {
                return "Rejected";
            }
        });
        check("L2", "Accepted", () -> {
            ApplicationContext app = fresh("2026-03-01");
            app.bookings().create(builder(app, 201, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR));
            app.bookings().create(builder(app, 201, "2026-03-13", "2026-03-15", MembershipLevel.REGULAR));
            return "Accepted";
        });
        check("L3", "Rejected", () -> {
            ApplicationContext app = fresh("2026-03-01");
            try {
                app.bookings().create(builder(app, 302, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR));
                return "Accepted";
            } catch (RoomNotAvailableException error) {
                return "Rejected";
            }
        });
        check("L4", "Rejected", () -> {
            ApplicationContext app = fresh("2026-03-10");
            Booking booking = p1(app);
            try {
                app.bookings().checkIn(booking.getId());
                return "Accepted";
            } catch (InvalidStateTransitionException error) {
                return "Rejected";
            }
        });
        ApplicationContext flow = fresh("2026-03-10");
        ByteArrayOutputStream flowMessages = notifications;
        Booking booking = p1(flow);
        check("L5", "CHECKED_OUT; DIRTY; tasks=1; emails=4; events=4", () -> {
            flow.bookings().pay(booking.getId());
            flow.bookings().checkIn(booking.getId());
            flow.history().execute(new CheckOutCommand(flow.bookings(), booking.getId()));
            long events = flow.audit().getEntries().stream().filter(entry -> entry.contains(" | Booking #")).count();
            long emails = flowMessages.toString().lines().filter(line -> line.startsWith("[EMAIL]")).count();
            return booking.getStatus() + "; " + booking.getRoom().getStatus() + "; tasks="
                    + flow.housekeeping().listTasks().size() + "; emails=" + emails + "; events=" + events;
        });
        check("U1", "CHECKED_IN; OCCUPIED; tasks=0", () -> {
            flow.history().undo();
            return booking.getStatus() + "; " + booking.getRoom().getStatus()
                    + "; tasks=" + flow.housekeeping().listTasks().size();
        });
        check("U2", "CHECKED_OUT; DIRTY; tasks=1", () -> {
            flow.history().redo();
            return booking.getStatus() + "; " + booking.getRoom().getStatus()
                    + "; tasks=" + flow.housekeeping().listTasks().size();
        });
        check("L6", "AVAILABLE; completed=true", () -> {
            int taskId = flow.housekeeping().listTasks().get(0).id();
            flow.housekeeping().markCleaned(taskId);
            return booking.getRoom().getStatus() + "; completed=" + flow.housekeeping().listTasks().get(0).completed();
        });
        check("L7", "emails=1; sms=0", () -> {
            ApplicationContext app = fresh("2026-03-01");
            Booking noPhone = p1(app);
            notifications.reset();
            app.bookings().pay(noPhone.getId());
            long emails = notifications.toString().lines().filter(line -> line.startsWith("[EMAIL]")).count();
            long sms = notifications.toString().lines().filter(line -> line.startsWith("[SMS]")).count();
            return "emails=" + emails + "; sms=" + sms;
        });
        check("L8", "Rejected", () -> {
            try {
                new Email("ahmad.mail.com");
                return "Accepted";
            } catch (IllegalArgumentException error) {
                return "Rejected";
            }
        });
        check("U3", "Refused: a refunded cancellation cannot be undone", () -> {
            ApplicationContext app = fresh("2026-03-01");
            Booking paid = p1(app);
            app.bookings().pay(paid.getId());
            app.history().execute(new CancelBookingCommand(app.bookings(), paid.getId()));
            try {
                app.history().undo();
                return "Allowed";
            } catch (InvalidStateTransitionException error) {
                if (paid.getStatus() == BookingStatus.CANCELLED && error.getMessage().contains("refunded cancellation")) {
                    return "Refused: a refunded cancellation cannot be undone";
                }
                return error.getMessage();
            }
        });
        output.println("Acceptance scenarios: " + passed + "/24 passed");
        return passed;
    }

    private void check(String name, String expected, Supplier<String> action) {
        String actual;
        try {
            actual = action.get();
        } catch (RuntimeException error) {
            actual = "ERROR: " + error.getMessage();
        }
        boolean success = expected.equals(actual);
        if (success) {
            passed++;
        }
        output.println(name + " | expected: " + expected + " | actual: " + actual + " | " + (success ? "PASS" : "FAIL"));
    }

    private ApplicationContext fresh(String today) {
        notifications = new ByteArrayOutputStream();
        Clock clock = Clock.fixed(Instant.parse(today + "T12:00:00Z"), ZoneOffset.UTC);
        return factory.apply(clock, new PrintStream(notifications));
    }

    private BookingBuilder builder(ApplicationContext app, int room, String start, String end, MembershipLevel membership) {
        return new BookingBuilder().guest(new Guest("Guest", new Email("guest@example.com"), null, membership))
                .room(app.rooms().findById(room).orElseThrow())
                .dates(new DateRange(LocalDate.parse(start), LocalDate.parse(end)));
    }

    private Booking p1(ApplicationContext app) {
        return app.bookings().create(builder(app, 101, "2026-03-10", "2026-03-13", MembershipLevel.REGULAR));
    }

    private Booking p2(ApplicationContext app) {
        return app.bookings().create(builder(app, 201, "2026-11-05", "2026-11-07", MembershipLevel.SILVER)
                .addExtra(BookingExtra.EXTRA_BED));
    }

    private Booking p3(ApplicationContext app) {
        return app.bookings().create(builder(app, 301, "2026-07-01", "2026-07-09", MembershipLevel.GOLD)
                .addExtra(BookingExtra.AIRPORT_PICKUP).addExtra(BookingExtra.LATE_CHECKOUT));
    }

    private String cancelP1(String date) {
        ApplicationContext app = fresh(date);
        Booking booking = p1(app);
        app.bookings().pay(booking.getId());
        return app.bookings().cancel(booking.getId()).amount().toString();
    }
}
