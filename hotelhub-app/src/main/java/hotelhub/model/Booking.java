
package hotelhub.model;

import hotelhub.state.BookingState;
import hotelhub.state.BookingStatus;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class Booking {

    private final int id;
    private final Guest guest;
    private final Room room;
    private final DateRange dates;
    private final Set<BookingExtra> extras;
    private final String specialRequests;
    private final Money total;

    private BookingState state;

    Booking(int id, Guest guest, Room room,
            DateRange dates, Set<BookingExtra> extras,
            String specialRequests, Money total,
            BookingState state) {

        if (id <= 0) {
            throw new IllegalArgumentException("Invalid booking ID");
        }

        this.id = id;
        this.guest = Objects.requireNonNull(guest);
        this.room = Objects.requireNonNull(room);
        this.dates = Objects.requireNonNull(dates);

        this.extras = Collections.unmodifiableSet(
                new LinkedHashSet<>(Objects.requireNonNull(extras))
        );

        this.specialRequests = specialRequests == null
                ? "" : specialRequests.trim();

        this.total = Objects.requireNonNull(total);
        this.state = Objects.requireNonNull(state);
    }

    public int getId() {
        return id;
    }

    public Guest getGuest() {
        return guest;
    }

    public Room getRoom() {
        return room;
    }

    public DateRange getDates() {
        return dates;
    }

    public Set<BookingExtra> getExtras() {
        return extras;
    }

    public Optional<String> getSpecialRequests() {
        return specialRequests.isEmpty()
                ? Optional.empty()
                : Optional.of(specialRequests);
    }

    public Money getTotal() {
        return total;
    }

    public BookingStatus getStatus() {
        return state.status();
    }

    public boolean blocksDates() {
        return state.blocksDates();
    }

    public boolean countsForRevenue() {
        return state.countsForRevenue();
    }

    public boolean countsForOccupancy() {
        return state.countsForOccupancy();
    }

    public BookingState getState() {
        return state;
    }

    public void transitionTo(BookingState newState) {
        this.state = Objects.requireNonNull(newState);
    }
}
