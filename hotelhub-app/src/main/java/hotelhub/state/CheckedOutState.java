package hotelhub.state;

public final class CheckedOutState extends AbstractBookingState {

    @Override
    public boolean blocksDates() {
        return true;
    }

    @Override
    public boolean countsForRevenue() {
        return true;
    }

    @Override
    public boolean countsForOccupancy() {
        return true;
    }

    @Override
    public BookingStatus status() {
        return BookingStatus.CHECKED_OUT;
    }
}
