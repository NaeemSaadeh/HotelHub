package hotelhub.command;

import hotelhub.service.BookingService;
import hotelhub.state.BookingState;
import hotelhub.model.Money;
import java.util.Objects;

public class CancelBookingCommand implements Command {
    private final BookingService service;
    private final int bookingId;
    private BookingSnapshot before;
    private BookingState after;
    private Money refunded;

    public CancelBookingCommand(BookingService service, int bookingId) {
        this.service = Objects.requireNonNull(service);
        this.bookingId = bookingId;
    }

    @Override
    public void execute() {
        before = service.snapshot(bookingId);
        refunded = service.cancel(bookingId);
        after = service.get(bookingId).getState();
    }

    @Override
    public void undo() {
        service.undoCancellation(before, after, refunded);
    }

    public Money getRefunded() {
        return refunded;
    }
}
