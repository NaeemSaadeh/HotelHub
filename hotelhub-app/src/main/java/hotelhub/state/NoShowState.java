package hotelhub.state;

public final class NoShowState extends AbstractBookingState {

    @Override
    public BookingStatus status() {
        return BookingStatus.NO_SHOW;
    }
}
