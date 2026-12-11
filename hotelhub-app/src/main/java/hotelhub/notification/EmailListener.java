package hotelhub.notification;

import java.io.PrintStream;
import java.util.Objects;

public class EmailListener implements BookingEventListener {
    private final PrintStream output;

    public EmailListener(PrintStream output) {
        this.output = Objects.requireNonNull(output, "output");
    }

    @Override
    public void onEvent(BookingEvent event) {
        output.println("[EMAIL] To: " + event.guestEmail().value()
                + " | Booking #" + event.bookingId()
                + " | Room " + event.roomNumber() + " | " + event.kind());
    }
}
