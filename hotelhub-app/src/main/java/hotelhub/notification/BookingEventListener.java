package hotelhub.notification;

public interface BookingEventListener {
    void onEvent(BookingEvent event);
}
