package hotelhub.notification;

import java.util.Objects;

public class AuditLogListener implements BookingEventListener {
    private final AuditLog audit;

    public AuditLogListener(AuditLog audit) {
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public void onEvent(BookingEvent event) {
        audit.record("Booking #" + event.bookingId()
                + " | Room " + event.roomNumber() + " | " + event.kind());
    }
}
