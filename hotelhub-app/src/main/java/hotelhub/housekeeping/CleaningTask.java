package hotelhub.housekeeping;

public record CleaningTask(int id, int bookingId, int roomNumber, boolean completed) {
    public CleaningTask {
        if (id <= 0 || bookingId <= 0 || roomNumber <= 0) {
            throw new IllegalArgumentException("Task ID, booking ID and room number must be positive");
        }
    }
}
