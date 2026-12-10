package hotelhub.pricing;

import hotelhub.model.BookingExtra;
import hotelhub.model.DateRange;
import hotelhub.model.MembershipLevel;
import hotelhub.model.Room;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;

public record PricingContext(Room room, DateRange dates, MembershipLevel membership, Set<BookingExtra> extras) {
    public PricingContext {
        Objects.requireNonNull(room, "Room is required");
        Objects.requireNonNull(dates, "Dates are required");
        Objects.requireNonNull(membership, "Membership is required");
        extras = Set.copyOf(extras);
    }

    public long nights() {
        return dates.nights();
    }

    public LocalDate checkIn() {
        return dates.checkIn();
    }
}
