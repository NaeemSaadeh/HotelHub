package hotelhub;

import hotelhub.command.*;
import hotelhub.exception.HousekeepingException;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.model.*;
import hotelhub.pricing.RamadanPricing;
import hotelhub.state.BookingStatus;
import org.junit.jupiter.api.Test;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import static org.junit.jupiter.api.Assertions.*;

class CommandIntegrationTest {
    @Test
    void createUndoRedoPreservesIdAndPriceAndNewCommandClearsRedo() throws Exception {
        ApplicationContext app = app("2026-03-10");
        CreateBookingCommand first = new CreateBookingCommand(app.bookings(), builder(app, "2026-03-10", "2026-03-13"));
        app.history().execute(first);
        Booking booking = first.getBooking();
        Money original = booking.getTotal();
        app.history().undo();
        assertTrue(app.bookings().listBookings().isEmpty());
        app.pricing().setStrategy(new RamadanPricing());
        app.history().redo();
        assertSame(booking, app.bookings().get(booking.getId()));
        assertEquals(original, booking.getTotal());
        app.history().undo();
        app.history().execute(new CreateBookingCommand(app.bookings(), builder(app, "2026-03-10", "2026-03-13")));
        assertThrows(IllegalStateException.class, () -> app.history().redo());
    }

    @Test
    void cannotUndoPaidCreationAndFailedUndoDoesNotLoseCommand() throws Exception {
        ApplicationContext app = app("2026-03-10");
        CreateBookingCommand create = new CreateBookingCommand(app.bookings(), builder(app, "2026-03-10", "2026-03-13"));
        app.history().execute(create);
        app.bookings().pay(create.getBooking().getId());
        assertThrows(InvalidStateTransitionException.class, () -> app.history().undo());
        assertThrows(InvalidStateTransitionException.class, () -> app.history().undo());
        assertEquals(1, app.bookings().listBookings().size());
    }

    @Test
    void multiLevelUndoRedoRestoresRoomsTasksAndAudit() throws Exception {
        ApplicationContext app = app("2026-03-10");
        Booking booking = app.bookings().create(builder(app, "2026-03-10", "2026-03-13"));
        app.bookings().pay(booking.getId());
        app.history().execute(new CheckInCommand(app.bookings(), booking.getId()));
        app.history().execute(new CheckOutCommand(app.bookings(), booking.getId()));
        app.history().undo();
        app.history().undo();
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(RoomStatus.AVAILABLE, booking.getRoom().getStatus());
        assertTrue(app.housekeeping().listTasks().isEmpty());
        app.history().redo();
        app.history().redo();
        assertEquals(BookingStatus.CHECKED_OUT, booking.getStatus());
        assertEquals(RoomStatus.DIRTY, booking.getRoom().getStatus());
        assertEquals(1, app.housekeeping().listTasks().size());
        assertEquals(2, app.audit().getEntries().stream().filter(entry -> entry.contains(" | Undo:")).count());
        assertEquals(2, app.audit().getEntries().stream().filter(entry -> entry.contains(" | Redo:")).count());
        app.housekeeping().markCleaned(app.housekeeping().listTasks().get(0).id());
        assertThrows(HousekeepingException.class, () -> app.history().undo());
        assertEquals(BookingStatus.CHECKED_OUT, booking.getStatus());
        assertEquals(RoomStatus.AVAILABLE, booking.getRoom().getStatus());
    }

    @Test
    void zeroRefundCancellationCanBeUndoneWithoutChargingAgain() throws Exception {
        ApplicationContext app = app("2026-03-09");
        Booking booking = app.bookings().create(builder(app, "2026-03-10", "2026-03-13"));
        app.bookings().pay(booking.getId());
        app.history().execute(new CancelBookingCommand(app.bookings(), booking.getId()));
        app.history().undo();
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        app.history().redo();
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertTrue(app.refunds().findByMonth(java.time.YearMonth.of(2026, 3)).isEmpty());
    }

    @Test
    void cannotRestoreCancellationWhenAnotherBookingTakesTheDates() throws Exception {
        ApplicationContext app = app("2026-03-09");
        Booking original = app.bookings().create(builder(app, "2026-03-10", "2026-03-13"));
        app.history().execute(new CancelBookingCommand(app.bookings(), original.getId()));
        app.bookings().create(builder(app, "2026-03-10", "2026-03-13"));
        assertThrows(hotelhub.exception.RoomNotAvailableException.class, () -> app.history().undo());
        assertEquals(BookingStatus.CANCELLED, original.getStatus());
    }

    private ApplicationContext app(String today) throws Exception {
        Path config = Path.of("rooms.txt");
        if (!Files.exists(config)) {
            config = Path.of("..", "rooms.txt");
        }
        return Main.createContext(config, Clock.fixed(Instant.parse(today + "T12:00:00Z"), ZoneOffset.UTC),
                new PrintStream(OutputStream.nullOutputStream()));
    }

    private BookingBuilder builder(ApplicationContext app, String from, String to) {
        return new BookingBuilder().guest(new Guest("Guest", new Email("guest@example.com"), null, MembershipLevel.REGULAR))
                .room(app.rooms().findById(101).orElseThrow())
                .dates(new DateRange(LocalDate.parse(from), LocalDate.parse(to)));
    }
}
