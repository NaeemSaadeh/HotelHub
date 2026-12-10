package hotelhub.state;

public final class CheckedOutState extends AbstractBookingState {

    @Override
    public BookingStatus status() {
        return BookingStatus.CHECKED_OUT;
    }
}