package hotelhub.service;

import hotelhub.exception.RoomNotAvailableException;
import hotelhub.model.Booking;
import hotelhub.model.BookingBuilder;
import hotelhub.model.Money;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;
import hotelhub.pricing.PricingContext;
import hotelhub.pricing.PricingService;
import hotelhub.repository.BookingRepository;
import hotelhub.repository.RoomRepository;
import hotelhub.state.BookingState;
import hotelhub.state.BookingStatus;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.NoSuchElementException;
import java.util.Set;

public class BookingService {

    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final PricingService pricing;
    private final Clock clock;

    private int nextId = 1;

    private static final Set<BookingStatus> RESERVED_STATES = Set.of(
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN,
            BookingStatus.CHECKED_OUT
    );

    public BookingService(BookingRepository bookings,
                          RoomRepository rooms,
                          PricingService pricing) {
        this(bookings, rooms, pricing, Clock.systemDefaultZone());
    }

    public BookingService(BookingRepository bookings,
                          RoomRepository rooms,
                          PricingService pricing,
                          Clock clock) {

        this.bookings = Objects.requireNonNull(bookings);
        this.rooms = Objects.requireNonNull(rooms);
        this.pricing = Objects.requireNonNull(pricing);
        this.clock = Objects.requireNonNull(clock);

        for (Booking booking : bookings.findAll()) {
            nextId = Math.max(nextId, booking.getId() + 1);
        }
    }

    public Booking create(BookingBuilder builder) {

        PricingContext context = builder.pricingContext();

        Room room = rooms.findById(context.room().getNumber())
                .orElseThrow(() ->
                        new RoomNotAvailableException("Room not found"));

        if (room.getStatus() == RoomStatus.MAINTENANCE) {
            throw new RoomNotAvailableException(
                    "Room is under maintenance");
        }

        for (Booking booking : bookings.findAll()) {

            if (booking.getRoom().getNumber() == room.getNumber()
                    && RESERVED_STATES.contains(booking.getStatus())
                    && booking.getDates().overlaps(context.dates())) {

                throw new RoomNotAvailableException(
                        "Room is not available for these dates");
            }
        }

        builder.room(room);

        Money total = pricing.calculate(builder);

        Booking booking = builder.build(nextId, total);

        bookings.save(booking);
        nextId++;

        return booking;
    }

    public Booking get(int id) {
        return bookings.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException("Booking not found"));
    }

    public void checkIn(int id) {

        Booking booking = get(id);
        BookingState nextState = booking.getState().checkIn();

        if (!booking.getDates().checkIn().equals(LocalDate.now(clock))) {
            throw new IllegalStateException("Invalid check-in date");
        }

        Room room = booking.getRoom();

        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new RoomNotAvailableException("Room is not ready");
        }

        booking.transitionTo(nextState);
        room.setStatus(RoomStatus.OCCUPIED);

        bookings.save(booking);
        rooms.save(room);
    }

    public void markNoShow(int id) {

        Booking booking = get(id);
        BookingState nextState = booking.getState().markNoShow();

        if (LocalDate.now(clock).isBefore(booking.getDates().checkIn())) {
            throw new IllegalStateException(
                    "It is too early to mark no-show");
        }

        booking.transitionTo(nextState);
        bookings.save(booking);
    }
}