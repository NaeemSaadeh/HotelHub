package hotelhub.state;

public final class ConfirmedState extends AbstractBookingState {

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
        return BookingStatus.CONFIRMED;
    }

    @Override
    public BookingState checkIn() {
        return new CheckedInState();
    }

    @Override
    public BookingState cancel() {
        return new CancelledState();
    }

    @Override
    public BookingState markNoShow() {
        return new NoShowState();
    }
}
