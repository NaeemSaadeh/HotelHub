package hotelhub.notification;

public interface BookingEventPublisher {
    void publish(BookingEvent event);
}
