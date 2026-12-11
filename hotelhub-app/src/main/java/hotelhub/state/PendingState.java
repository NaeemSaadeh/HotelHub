package hotelhub.state;

public final class PendingState extends AbstractBookingState {

    @Override
    public boolean blocksDates() {
        return true;
    }

    @Override
    public BookingStatus status() {
        return BookingStatus.PENDING;
    }

    @Override
    public BookingState pay() {
        return new ConfirmedState();
    }

    @Override
    public BookingState cancel() {
        return new CancelledState();
    }
}
