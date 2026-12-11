package hotelhub.service;

import hotelhub.exception.BookingNotFoundException;
import hotelhub.exception.InvalidBookingDateException;
import hotelhub.command.BookingSnapshot;
import hotelhub.housekeeping.HousekeepingService;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.exception.PaymentException;
import hotelhub.exception.RoomNotAvailableException;
import hotelhub.model.Booking;
import hotelhub.model.BookingBuilder;
import hotelhub.model.DateRange;
import hotelhub.model.Money;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;
import hotelhub.notification.BookingEvent;
import hotelhub.notification.BookingEventPublisher;
import hotelhub.notification.BookingEventType;
import hotelhub.payment.PaymentService;
import hotelhub.pricing.PricingContext;
import hotelhub.pricing.PricingService;
import hotelhub.repository.BookingRepository;
import hotelhub.repository.RoomRepository;
import hotelhub.state.BookingState;
import hotelhub.state.BookingStatus;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class BookingService {
    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final PricingService pricing;
    private final PaymentService payments;
    private final BookingEventPublisher events;
    private final Clock clock;
    private final HousekeepingService housekeeping;
    private int nextId = 1;

    public BookingService(BookingRepository bookings, RoomRepository rooms, PricingService pricing,
                          PaymentService payments, BookingEventPublisher events,
                          HousekeepingService housekeeping, Clock clock) {
        this.bookings = Objects.requireNonNull(bookings, "bookings");
        this.rooms = Objects.requireNonNull(rooms, "rooms");
        this.pricing = Objects.requireNonNull(pricing, "pricing");
        this.payments = Objects.requireNonNull(payments, "payments");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.housekeeping = Objects.requireNonNull(housekeeping, "housekeeping");
        for (Booking booking : bookings.findAll()) {
            nextId = Math.max(nextId, booking.getId() + 1);
        }
    }

    public Booking create(BookingBuilder builder) {
        PricingContext context = builder.pricingContext();
        checkNewBookingDate(context.dates());
        Room room = rooms.findById(context.room().getNumber()).orElseThrow(
                () -> new RoomNotAvailableException("Room not found: " + context.room().getNumber()));
        checkAvailability(room, context.dates(), -1);
        builder.room(room);
        Booking booking = builder.build(nextId, pricing.calculate(builder));
        bookings.save(booking);
        nextId++;
        publish(booking, BookingEventType.CREATED);
        return booking;
    }

    public Booking get(int id) {
        return bookings.findById(id).orElseThrow(
                () -> new BookingNotFoundException("Booking not found: " + id));
    }

    public List<Booking> listBookings() {
        return bookings.findAll();
    }

    public void pay(int id) {
        Booking booking = get(id);
        BookingState next = booking.getState().pay();
        if (!payments.pay(booking)) {
            throw new PaymentException("Payment declined. Booking remains PENDING.");
        }
        booking.transitionTo(next);
        bookings.save(booking);
        publish(booking, BookingEventType.CONFIRMED);
    }

    public void checkIn(int id) {
        Booking booking = get(id);
        BookingState next = booking.getState().checkIn();
        if (!LocalDate.now(clock).equals(booking.getDates().checkIn())) {
            throw new InvalidStateTransitionException("Check-in is only allowed on the arrival date");
        }
        if (booking.getRoom().getStatus() != RoomStatus.AVAILABLE) {
            throw new RoomNotAvailableException("Room must be AVAILABLE before check-in");
        }
        booking.getRoom().setStatus(RoomStatus.OCCUPIED);
        rooms.save(booking.getRoom());
        booking.transitionTo(next);
        bookings.save(booking);
        publish(booking, BookingEventType.CHECKED_IN);
    }

    public void checkOut(int id) {
        Booking booking = get(id);
        BookingState next = booking.getState().checkOut();
        if (booking.getRoom().getStatus() != RoomStatus.OCCUPIED) {
            throw new RoomNotAvailableException("Checked-in room must be OCCUPIED");
        }
        booking.getRoom().setStatus(RoomStatus.DIRTY);
        rooms.save(booking.getRoom());
        booking.transitionTo(next);
        bookings.save(booking);
        publish(booking, BookingEventType.CHECKED_OUT);
    }

    public Money cancel(int id) {
        Booking booking = get(id);
        BookingState next = booking.getState().cancel();
        Money refund = payments.refund(booking);
        booking.transitionTo(next);
        bookings.save(booking);
        publish(booking, BookingEventType.CANCELLED);
        return refund;
    }

    public void markNoShow(int id) {
        Booking booking = get(id);
        BookingState next = booking.getState().markNoShow();
        if (LocalDate.now(clock).isBefore(booking.getDates().checkIn())) {
            throw new InvalidStateTransitionException("No-show is only allowed on or after arrival");
        }
        booking.transitionTo(next);
        bookings.save(booking);
        publish(booking, BookingEventType.NO_SHOW);
    }

    public BookingSnapshot snapshot(int id) {
        Booking booking = get(id);
        return new BookingSnapshot(id, booking.getState(), booking.getRoom().getStatus(), null);
    }

    public void removePending(int id) {
        Booking booking = get(id);
        booking.getState().pay();
        bookings.remove(id);
    }

    public void restoreCreated(Booking booking) {
        if (bookings.findById(booking.getId()).isPresent()) {
            throw new InvalidStateTransitionException("Booking already exists");
        }
        booking.getState().pay();
        checkNewBookingDate(booking.getDates());
        checkAvailability(booking.getRoom(), booking.getDates(), booking.getId());
        bookings.save(booking);
        publish(booking, BookingEventType.CREATED);
    }

    public void undoCheckIn(BookingSnapshot before, BookingState expected) {
        Booking booking = validateRestore(before, expected);
        if (booking.getRoom().getStatus() != RoomStatus.OCCUPIED) {
            throw new InvalidStateTransitionException("Room changed after check-in");
        }
        booking.getRoom().setStatus(before.getPreviousRoomStatus());
        rooms.save(booking.getRoom());
        booking.transitionTo(before.getPreviousState());
        bookings.save(booking);
        publish(booking, BookingEventType.CONFIRMED);
    }

    public void undoCheckOut(BookingSnapshot before, BookingState expected) {
        Booking booking = validateRestore(before, expected);
        housekeeping.removeTask(booking.getId());
        booking.getRoom().setStatus(before.getPreviousRoomStatus());
        rooms.save(booking.getRoom());
        booking.transitionTo(before.getPreviousState());
        bookings.save(booking);
        publish(booking, BookingEventType.CHECKED_IN);
    }

    public void undoCancellation(BookingSnapshot before, BookingState expected, Money refunded) {
        if (refunded.amount().signum() > 0) {
            throw new InvalidStateTransitionException("A refunded cancellation cannot be undone");
        }
        Booking booking = validateRestore(before, expected);
        booking.transitionTo(before.getPreviousState());
        bookings.save(booking);
        Map<BookingStatus, BookingEventType> restoredEvents = Map.of(
                BookingStatus.PENDING, BookingEventType.CREATED,
                BookingStatus.CONFIRMED, BookingEventType.CONFIRMED);
        publish(booking, restoredEvents.get(booking.getStatus()));
    }

    private Booking validateRestore(BookingSnapshot before, BookingState expected) {
        Booking booking = get(before.getBookingId());
        if (booking.getState() != expected) {
            throw new InvalidStateTransitionException("Booking changed after the command; cannot undo it");
        }
        if (before.getPreviousState().blocksDates()) {
            checkAvailability(booking.getRoom(), booking.getDates(), booking.getId());
        }
        return booking;
    }

    private void checkNewBookingDate(DateRange dates) {
        if (dates.checkIn().isBefore(LocalDate.now(clock))) {
            throw new InvalidBookingDateException("Check-in date cannot be before today");
        }
    }

    private void checkAvailability(Room room, DateRange dates, int excludedId) {
        Room stored = rooms.findById(room.getNumber()).orElseThrow(
                () -> new RoomNotAvailableException("Room not found: " + room.getNumber()));
        if (stored != room) {
            throw new RoomNotAvailableException("Use the room stored in the shared repository");
        }
        if (room.getStatus() == RoomStatus.MAINTENANCE) {
            throw new RoomNotAvailableException("Room is under maintenance");
        }
        for (Booking other : bookings.findAll()) {
            if (other.getId() != excludedId && other.getRoom().getNumber() == room.getNumber()
                    && other.blocksDates() && other.getDates().overlaps(dates)) {
                throw new RoomNotAvailableException("Room is already booked for overlapping dates");
            }
        }
    }

    private void publish(Booking booking, BookingEventType type) {
        events.publish(new BookingEvent(booking.getId(), booking.getRoom().getNumber(), type,
                booking.getGuest().getEmail(), booking.getGuest().getPhone()));
    }
}
