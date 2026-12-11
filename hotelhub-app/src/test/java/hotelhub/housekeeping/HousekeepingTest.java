package hotelhub.housekeeping;

import hotelhub.exception.HousekeepingException;
import hotelhub.model.Email;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;
import hotelhub.model.SingleRoom;
import hotelhub.notification.BookingEvent;
import hotelhub.notification.BookingEventType;
import hotelhub.notification.HousekeepingListener;
import hotelhub.notification.InMemoryBookingEventPublisher;
import hotelhub.repository.InMemoryRoomRepository;
import hotelhub.ui.HousekeepingMenu;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class HousekeepingTest {
    @org.junit.jupiter.api.Test
    void runChecks() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        InMemoryRoomRepository rooms = new InMemoryRoomRepository();
        Room room = new SingleRoom(101);
        rooms.save(room);
        HousekeepingService service = new HousekeepingService(rooms);
        InMemoryBookingEventPublisher publisher = new InMemoryBookingEventPublisher();
        publisher.subscribe(new HousekeepingListener(service));
        for (BookingEventType type : BookingEventType.values()) {
            if (type != BookingEventType.CHECKED_OUT) {
                publisher.publish(event(type));
            }
        }
        check(service.listTasks().isEmpty(), "Other events do not create cleaning tasks");
        rejects(() -> service.createTask(1, 101), "Available room rejected");
        rejects(() -> service.createTask(1, 999), "Missing room rejected");

        room.setStatus(RoomStatus.DIRTY);
        publisher.publish(event(BookingEventType.CHECKED_OUT));
        publisher.publish(event(BookingEventType.CHECKED_OUT));
        check(service.listTasks().size() == 1, "Checkout creates exactly one task");
        CleaningTask first = service.listTasks().get(0);
        check(first.bookingId() == 1 && first.roomNumber() == 101 && !first.completed(),
                "Task contains booking and room");
        rejects(() -> service.createTask(2, 101), "Duplicate pending task for room rejected");
        List<CleaningTask> snapshot = service.listTasks();
        boolean immutable = false;
        try {
            snapshot.clear();
        } catch (UnsupportedOperationException error) {
            immutable = true;
        }
        check(immutable, "Task list is read-only");

        service.removeTask(1);
        check(service.listTasks().isEmpty(), "Undo support removes task");
        room.setStatus(RoomStatus.OCCUPIED);
        check(snapshot.size() == 1, "Old task list remains a stable snapshot");
        room.setStatus(RoomStatus.DIRTY);
        publisher.publish(event(BookingEventType.CHECKED_OUT));
        CleaningTask restored = service.listTasks().get(0);
        check(service.listTasks().size() == 1 && restored.id() != first.id(), "Redo support creates one new task");
        rejects(() -> service.markCleaned(first.id()), "Removed task ID cannot clean room");

        room.setStatus(RoomStatus.MAINTENANCE);
        rejects(() -> service.markCleaned(restored.id()), "Maintenance room cannot be cleaned by task");
        check(!service.listTasks().get(0).completed(), "Rejected cleaning leaves task pending");
        room.setStatus(RoomStatus.OCCUPIED);
        rejects(() -> service.removeTask(1), "Task removal refused after room reallocation");
        room.setStatus(RoomStatus.DIRTY);
        service.markCleaned(restored.id());
        check(room.getStatus() == RoomStatus.AVAILABLE && service.listTasks().get(0).completed(),
                "Cleaning completes task and makes room available");
        rejects(() -> service.markCleaned(restored.id()), "Completed task cannot run twice");
        rejects(() -> service.removeTask(1), "Undo refused after cleaning");
        publisher.publish(event(BookingEventType.CHECKED_OUT));
        check(service.listTasks().size() == 1 && room.getStatus() == RoomStatus.AVAILABLE,
                "Repeated old event does not reopen completed task");
        rejects(() -> service.removeTask(999), "Unknown booking rejected");

        room.setStatus(RoomStatus.DIRTY);
        service.createTask(2, 101);
        CleaningTask second = service.listTasks().get(1);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        String commands = "wrong\n2\nabc\n2\n999\n1\n2\n" + second.id() + "\n1\n0\n";
        new HousekeepingMenu(service, new Scanner(commands), output).run();
        String text = buffer.toString(StandardCharsets.UTF_8);
        check(text.contains("Choose 0, 1 or 2.") && text.contains("Enter a whole number")
                && text.contains("Cleaning task not found"), "Menu handles invalid input");
        check(text.contains("Pending") && text.contains("Completed")
                && text.contains("Task completed. Room is AVAILABLE."), "Menu displays and completes tasks");
        check(room.getStatus() == RoomStatus.AVAILABLE, "Menu updates shared room repository");
        new HousekeepingMenu(service, new Scanner("2\n"), output).run();
        new HousekeepingMenu(new HousekeepingService(rooms), new Scanner("1\n0\n"), output).run();
        check(buffer.toString(StandardCharsets.UTF_8).contains("No cleaning tasks."), "Empty task menu works");
        System.out.println("PASS: all housekeeping checks");
    }

    private static BookingEvent event(BookingEventType type) {
        return new BookingEvent(1, 101, type, new Email("guest@example.com"), Optional.empty());
    }

    private static void rejects(Runnable action, String label) {
        try {
            action.run();
        } catch (HousekeepingException expected) {
            System.out.println("PASS: " + label);
            return;
        }
        throw new AssertionError(label);
    }

    private static void check(boolean result, String label) {
        if (!result) {
            throw new AssertionError(label);
        }
        System.out.println("PASS: " + label);
    }
}
