package hotelhub.service;

import hotelhub.model.Booking;
import hotelhub.repository.BookingRepository;

import java.util.Objects;
import java.util.NoSuchElementException;

public class BookingService {

    private final BookingRepository bookings;

    public BookingService(BookingRepository bookings) {
        this.bookings = Objects.requireNonNull(bookings);
    }

    public Booking get(int id) {
        return bookings.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException("Booking not found"));
    }
}