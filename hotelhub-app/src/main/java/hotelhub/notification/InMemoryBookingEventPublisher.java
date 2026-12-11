package hotelhub.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class InMemoryBookingEventPublisher implements BookingEventPublisher {
    private final List<BookingEventListener> listeners = new ArrayList<>();

    public void subscribe(BookingEventListener listener) {
        Objects.requireNonNull(listener, "listener");
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    @Override
    public void publish(BookingEvent event) {
        Objects.requireNonNull(event, "event");
        for (BookingEventListener listener : List.copyOf(listeners)) {
            listener.onEvent(event);
        }
    }
}
