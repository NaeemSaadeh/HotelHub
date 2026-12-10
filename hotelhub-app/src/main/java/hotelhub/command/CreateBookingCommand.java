package hotelhub.command;

import hotelhub.model.Booking;
import hotelhub.model.BookingBuilder;
import hotelhub.service.BookingService;
import java.util.Objects;

public class CreateBookingCommand implements Command {
    private final BookingService service;
    private final BookingBuilder builder;
    private Booking booking;

    public CreateBookingCommand(BookingService service, BookingBuilder builder) {
        this.service = Objects.requireNonNull(service);
        this.builder = Objects.requireNonNull(builder);
    }

    @Override
    public void execute() {
        if (booking == null) {
            booking = service.create(builder);
        } else {
            service.restoreCreated(booking);
        }
    }

    @Override
    public void undo() {
        service.removePending(booking.getId());
    }

    public Booking getBooking() {
        return booking;
    }
}
