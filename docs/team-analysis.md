# HotelHub — Part A: Legacy diagnosis

Team: Naeem Saadeh, Noor Yasin, Kinda

Combined draft from the three reviewed contributions (rows 1–4 Naeem, 5–7 Noor, 8–10 Kinda).

| # | File / method | Problem | Principle or smell | Consequence |
|---|---|---|---|---|
| 1 | HotelManager.java - bookRoom() | The method handles booking, pricing, storage, notifications and receipts. | SRP | Changes in one responsibility may affect other operations. |
| 2 | HotelManager.java - Line 13 | Booking information is stored as a String instead of a Booking object. | Primitive Obsession | Data is difficult to manage and validate. |
| 3 | HotelManager.java - isBooked() | The method checks room numbers without checking booking dates. | Business Logic Bug | Valid bookings for different dates may be rejected. |
| 4 | HotelManager.java - bookRoom() | The guest email is not validated. | Missing Validation | Invalid email addresses can be accepted. |
| 5 | HotelManager.java – bookRoom(), lines 46–60 | Room-specific pricing uses a switch on room type. | OCP | Adding a room type requires modifying existing pricing logic, increasing regression risk. |
| 6 | MaintenanceRoom.java – getPrice() and setPrice(), lines 8–16; HotelManager.java – line 34 | MaintenanceRoom overrides normal pricing operations to throw exceptions; the manager explicitly excludes it using instanceof. | LSP | MaintenanceRoom cannot safely substitute Room in operations relying on its pricing contract. |
| 7 | Room.java – line 4; HotelManager.java – lines 46–77 and 133–135 | Prices, booking totals and revenue use double; unrounded totals are stored. | Floating-point precision | Binary rounding artifacts accumulate and may affect financial reports. The legacy run stored 208.79999999999998 instead of 208.80. |
| 8 | `HotelManager.java` / `bookRoom()`, `cancelBooking()` | `HotelManager` constructs `EmailSender` directly and invokes it inside booking and cancellation. | Dependency Inversion Principle (DIP), hidden dependency | Tests cannot substitute a fake sender through the constructor. Adding an SMS channel requires editing booking logic. |
| 9 | `HotelService.java`, `HousekeepingStaff.java` | A housekeeping class must implement booking, cancellation, reporting, and promotional email methods. Some throw exceptions and others do nothing. | Interface Segregation Principle (ISP), fat interface | Callers can invoke unrelated operations on a housekeeping object and receive an exception or a silent no-op. |
| 10 | `HotelManager.java` / `cancelBooking()` | It chooses refund percentages from the length of the stay and a `VIP:` name prefix. The method calculates and emails a refund amount but never calls a payment provider. | Hard-coded business rules, missing side effect | A booking can be deleted and advertised as refunded even though no money was returned. The calculation also ignores the date-based rules in Part B. |

## Implemented fixes after Part C

### 1. Single Responsibility Principle (SRP)

Before: `HotelManager.bookRoom()` handled pricing, persistence, notification and receipt output in one method.

After: `BookingService.create()` coordinates separate components. The following excerpt is from the integrated implementation:

```java
Booking booking = builder.build(nextId, pricing.calculate(builder));
bookings.save(booking);
nextId++;
publish(booking, BookingEventType.CREATED);
return booking;
```

`PricingService` calculates the price, `BookingRepository` stores the booking, and event listeners handle notifications. The UI handles console output. The service coordinates these responsibilities instead of implementing all of them itself.

### 2. Liskov Substitution Principle (LSP)

Before: `MaintenanceRoom` inherited `Room` but its `getPrice()` threw an exception. The legacy manager had to skip that subtype using `instanceof`.

After: maintenance is represented by a room status. In `RoomStatus.java`:

```java
public enum RoomStatus {
    AVAILABLE, OCCUPIED, DIRTY, MAINTENANCE
}
```

`BookingService.checkAvailability()` rejects a room under maintenance:

```java
if (room.getStatus() == RoomStatus.MAINTENANCE) {
    throw new RoomNotAvailableException("Room is under maintenance");
}
```

Single, double and suite rooms keep the common `Room.charges(long nights)` contract. Maintenance does not require a subtype that breaks the pricing contract.

### 3. Dependency Inversion Principle (DIP)

Before: `HotelManager` created its own concrete sender:

```java
private EmailSender email = new EmailSender();
```

After: `BookingService` depends on the `BookingEventPublisher` interface, received through its constructor. The following are excerpts from the field declaration and constructor:

```java
private final BookingEventPublisher events;
// Inside the constructor:
this.events = Objects.requireNonNull(events, "events");
```

`Main.createContext()` connects the concrete publisher and listeners:

```java
InMemoryBookingEventPublisher events = new InMemoryBookingEventPublisher();
events.subscribe(new HousekeepingListener(housekeeping));
events.subscribe(new AuditLogListener(audit));
events.subscribe(new EmailListener(output));
events.subscribe(new SmsListener(output));
```

The booking service publishes events without depending on concrete notification classes. Listeners can be changed or replaced without editing booking operations.

## Legacy run evidence

The team observed a successful legacy run, including stored total `208.79999999999998` and cancellation of Ahmad's booking with a printed refund of 139.20 USD. The legacy code does not actually call a payment provider.
