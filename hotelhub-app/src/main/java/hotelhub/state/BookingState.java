
package hotelhub.state;

public interface BookingState {

    BookingStatus status();

    BookingState pay();

    BookingState checkIn();

    BookingState checkOut();

    BookingState cancel();

    BookingState markNoShow();

    boolean blocksDates();

    boolean countsForRevenue();

    boolean countsForOccupancy();
}
