package hotelhub.command;

import hotelhub.state.BookingState;
import hotelhub.model.RoomStatus;

public final class BookingSnapshot {

    private final int bookingId;
    private final BookingState previousState;
    private final RoomStatus previousRoomStatus;
    private final Integer taskId;

    public BookingSnapshot(int bookingId,
                           BookingState previousState,
                           RoomStatus previousRoomStatus,
                           Integer taskId) {

        this.bookingId = bookingId;
        this.previousState = previousState;
        this.previousRoomStatus = previousRoomStatus;
        this.taskId = taskId;
    }

    public int getBookingId() {
        return bookingId;
    }

    public BookingState getPreviousState() {
        return previousState;
    }

    public RoomStatus getPreviousRoomStatus() {
        return previousRoomStatus;
    }

    public Integer getTaskId() {
        return taskId;
    }
}
