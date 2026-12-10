package hotelhub.notification;

import hotelhub.housekeeping.HousekeepingService;
import java.util.Objects;

public class HousekeepingListener implements BookingEventListener {
    private final HousekeepingService housekeeping;

    public HousekeepingListener(HousekeepingService housekeeping) {
        this.housekeeping = Objects.requireNonNull(housekeeping, "housekeeping");
    }

    @Override
    public void onEvent(BookingEvent event) {
        if (event.kind() == BookingEventType.CHECKED_OUT) {
            housekeeping.createTask(event.bookingId(), event.roomNumber());
        }
    }
}
