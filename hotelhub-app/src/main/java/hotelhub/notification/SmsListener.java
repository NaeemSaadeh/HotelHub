package hotelhub.notification;

import java.io.PrintStream;
import java.util.Objects;

public class SmsListener implements BookingEventListener {
    private final PrintStream output;

    public SmsListener(PrintStream output) {
        this.output = Objects.requireNonNull(output, "output");
    }

    @Override
    public void onEvent(BookingEvent event) {
        if (event.phone().isPresent()) {
            output.println("[SMS] To: " + event.phone().get()
                    + " | Booking #" + event.bookingId()
                    + " | Room " + event.roomNumber() + " | " + event.kind());
        }
    }
}
