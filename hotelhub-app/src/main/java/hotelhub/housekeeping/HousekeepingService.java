package hotelhub.housekeeping;

import hotelhub.exception.HousekeepingException;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;
import hotelhub.repository.RoomRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HousekeepingService {
    private final RoomRepository rooms;
    private final Map<Integer, CleaningTask> tasks = new LinkedHashMap<>();
    private int nextId = 1;

    public HousekeepingService(RoomRepository rooms) {
        this.rooms = Objects.requireNonNull(rooms, "rooms");
    }

    public void createTask(int bookingId, int roomNumber) {
        if (bookingId <= 0) {
            throw new HousekeepingException("Invalid booking ID");
        }
        for (CleaningTask task : tasks.values()) {
            if (task.bookingId() == bookingId) {
                if (task.roomNumber() != roomNumber) {
                    throw new HousekeepingException("This booking already has a task for another room");
                }
                return;
            }
        }
        Room room = findRoom(roomNumber);
        if (room.getStatus() != RoomStatus.DIRTY) {
            throw new HousekeepingException("A cleaning task requires a DIRTY room after checkout");
        }
        for (CleaningTask task : tasks.values()) {
            if (task.roomNumber() == roomNumber && !task.completed()) {
                throw new HousekeepingException("This room already has an unfinished cleaning task");
            }
        }
        CleaningTask task = new CleaningTask(nextId, bookingId, roomNumber, false);
        tasks.put(nextId, task);
        nextId++;
    }

    public List<CleaningTask> listTasks() {
        return List.copyOf(tasks.values());
    }

    public void markCleaned(int taskId) {
        CleaningTask task = tasks.get(taskId);
        if (task == null) {
            throw new HousekeepingException("Cleaning task not found: " + taskId);
        }
        if (task.completed()) {
            throw new HousekeepingException("This cleaning task is already completed");
        }
        Room room = findRoom(task.roomNumber());
        if (room.getStatus() != RoomStatus.DIRTY) {
            throw new HousekeepingException("Only a DIRTY room can be marked cleaned");
        }
        room.setStatus(RoomStatus.AVAILABLE);
        rooms.save(room);
        tasks.put(taskId, new CleaningTask(task.id(), task.bookingId(), task.roomNumber(), true));
    }

    public void removeTask(int bookingId) {
        CleaningTask found = null;
        for (CleaningTask task : tasks.values()) {
            if (task.bookingId() == bookingId) {
                found = task;
                break;
            }
        }
        if (found == null) {
            throw new HousekeepingException("No cleaning task for booking " + bookingId);
        }
        if (found.completed()) {
            throw new HousekeepingException("Cannot undo checkout after cleaning is completed");
        }
        if (findRoom(found.roomNumber()).getStatus() != RoomStatus.DIRTY) {
            throw new HousekeepingException("Cannot remove task after the room status has changed");
        }
        tasks.remove(found.id());
    }

    private Room findRoom(int roomNumber) {
        return rooms.findById(roomNumber).orElseThrow(
                () -> new HousekeepingException("Room not found: " + roomNumber));
    }
}
