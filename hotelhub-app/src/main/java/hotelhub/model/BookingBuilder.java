package hotelhub.model;

import hotelhub.room.Room;
import hotelhub.pricing.Money;
import hotelhub.state.PendingState;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public final class BookingBuilder {

    private Guest guest;
    private Room room;
    private DateRange dates;
    private final Set<BookingExtra> extras = new LinkedHashSet<>();
    private String specialRequests;

    public BookingBuilder guest(Guest guest) {
        this.guest = guest;
        return this;
    }

    public BookingBuilder room(Room room) {
        this.room = room;
        return this;
    }

    public BookingBuilder dates(DateRange dates) {
        this.dates = dates;
        return this;
    }

    public BookingBuilder addExtra(BookingExtra extra) {
        extras.add(Objects.requireNonNull(extra));
        return this;
    }

    public BookingBuilder specialRequests(String text) {
        this.specialRequests = text;
        return this;
    }

    public Booking build(int id, Money total) {
        return new Booking(
                id,
                guest,
                room,
                dates,
                extras,
                specialRequests,
                total,
                new PendingState()
        );
    }
}