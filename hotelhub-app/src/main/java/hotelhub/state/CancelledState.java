package hotelhub.state;

public final class CancelledState extends AbstractBookingState {

    @Override
    public BookingStatus status() {
        return BookingStatus.CANCELLED;
    }
}
