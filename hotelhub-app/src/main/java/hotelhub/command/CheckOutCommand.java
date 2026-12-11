package hotelhub.command;

import hotelhub.service.BookingService;
import hotelhub.state.BookingState;
import java.util.Objects;

public class CheckOutCommand implements Command {
    private final BookingService service;
    private final int bookingId;
    private BookingSnapshot before;
    private BookingState after;

    public CheckOutCommand(BookingService service, int bookingId) {
        this.service = Objects.requireNonNull(service);
        this.bookingId = bookingId;
    }

    @Override
    public void execute() {
        before = service.snapshot(bookingId);
        service.checkOut(bookingId);
        after = service.get(bookingId).getState();
    }

    @Override
    public void undo() {
        service.undoCheckOut(before, after);
    }
}
