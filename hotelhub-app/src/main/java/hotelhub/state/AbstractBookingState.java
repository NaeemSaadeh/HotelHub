package hotelhub.state;

import hotelhub.exception.InvalidStateTransitionException;

public abstract class AbstractBookingState implements BookingState {

    @Override
    public BookingState pay() {
        throw new InvalidStateTransitionException("Payment is not allowed");
    }

    @Override
    public BookingState checkIn() {
        throw new InvalidStateTransitionException("Check-in is not allowed");
    }

    @Override
    public BookingState checkOut() {
        throw new InvalidStateTransitionException("Check-out is not allowed");
    }

    @Override
    public BookingState cancel() {
        throw new InvalidStateTransitionException("Cancellation is not allowed");
    }

    @Override
    public BookingState markNoShow() {
        throw new InvalidStateTransitionException("No-show is not allowed");
    }
}