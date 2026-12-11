package hotelhub.notification;

import hotelhub.model.Email;
import java.util.Objects;
import java.util.Optional;

public record BookingEvent(int bookingId, int roomNumber, BookingEventType kind,
                           Email guestEmail, Optional<String> phone) {
    public BookingEvent {
        if (bookingId <= 0 || roomNumber <= 0) {
            throw new IllegalArgumentException("Booking ID and room number must be positive");
        }
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(guestEmail, "guestEmail");
        Objects.requireNonNull(phone, "phone");
        if (phone.isPresent()) {
            String number = phone.get().trim();
            if (number.isEmpty()) {
                phone = Optional.empty();
            } else {
                phone = Optional.of(number);
            }
        }
    }
}
