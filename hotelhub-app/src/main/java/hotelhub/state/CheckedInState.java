package hotelhub.state;

public final class CheckedInState extends AbstractBookingState {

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
        return BookingStatus.CHECKED_IN;
    }

    @Override
    public BookingState checkOut() {
        return new CheckedOutState();
    }
}
