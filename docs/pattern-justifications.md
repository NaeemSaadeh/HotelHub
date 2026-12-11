# HotelHub — Part C: Design pattern justifications

These sections describe the integrated implementation on main (commit 0cabac697dd419f06289e1630c8378f10e6a719e). The diagrams are focused UML views of pattern roles; the detailed class diagram is a separate deliverable.

## 1. Factory Method

**Problem.** Room creation depends on the type in rooms.txt. Adding a room type should not require changing the loader.

**Implementation.** RoomLoader receives a map of RoomFactory objects. RoomFactory.create(number, status) calls the abstract makeRoom(number) and applies the status. SingleRoomFactory, DoubleRoomFactory and SuiteRoomFactory create their corresponding Room subclasses. Main registers the factories.

```mermaid
classDiagram
RoomLoader --> RoomFactory : registered factories
RoomFactory <|-- SingleRoomFactory
RoomFactory <|-- DoubleRoomFactory
RoomFactory <|-- SuiteRoomFactory
RoomFactory ..> Room : creates
Room <|-- SingleRoom
Room <|-- DoubleRoom
Room <|-- SuiteRoom
SingleRoomFactory ..> SingleRoom
DoubleRoomFactory ..> DoubleRoom
SuiteRoomFactory ..> SuiteRoom
```

**Without the pattern.** RoomLoader would contain a switch that constructs every room type.

**Trade-off.** More classes and factory registration are needed, but the loader stays unchanged when a new room type is registered.

## 2. Builder

**Problem.** A booking has required guest, room and dates, plus optional extras and special requests. A large constructor would be difficult to use correctly.

**Implementation.** BookingBuilder has fluent methods for required and optional values. pricingContext() validates required fields; DateRange validates the date interval. BookingService checks availability and calculates the total before build(id, total) creates a Booking with PendingState. Booking copies its extras into an unmodifiable set.

```mermaid
classDiagram
BookingService ..> BookingBuilder : uses
BookingBuilder ..> Booking : builds
BookingBuilder ..> PricingContext : creates
BookingBuilder ..> PendingState : creates
Booking --> Guest
Booking --> Room
Booking --> DateRange
```

**Without the pattern.** The caller would need a long constructor or several overloaded constructors with null arguments.

**Trade-off.** The builder is mutable and adds a class, but booking creation is readable and required values are checked in one place.

## 3. Strategy

**Problem.** Pricing policies must change at runtime without modifying existing bookings. Refund rules should also be independent of payment-provider logic.

**Implementation.** PricingService holds a PricingStrategy and exposes setStrategy(). StandardPricing applies the season, long-stay and membership adjustments; RamadanPricing replaces them with one offer. PricingService applies VAT and constructs Money for final rounding. The calculated total is stored in Booking. PaymentService uses RefundPolicy; HotelRefundPolicy implements the date and GOLD membership rules.

```mermaid
classDiagram
PricingService --> PricingStrategy
PricingStrategy <|.. StandardPricing
PricingStrategy <|.. RamadanPricing
PaymentService --> RefundPolicy
RefundPolicy <|.. HotelRefundPolicy
ManagerMenu ..> PricingService : switches policy
```

**Without the pattern.** A pricing method would use conditional branches for each policy, and refund percentages would be embedded in PaymentService.

**Trade-off.** Strategies need separate classes and a common interface, but new policies can be implemented without rewriting the services. Main and the menu still need wiring for new selectable policies.

## 4. Decorator

**Problem.** Guests can select any combination of extra bed, airport pickup and late checkout. A subclass for every combination would be impractical.

**Implementation.** BaseRoomPrice implements PriceCalculator and delegates to Room.charges(). ExtraDecorator implements the same interface and holds a wrapped PriceCalculator. ExtraBedDecorator, AirportPickupDecorator and LateCheckoutDecorator add their charges. PriceCalculatorFactory wraps the base calculator using registered decorator functions. Adjustments and VAT are applied after the extras.

```mermaid
classDiagram
PriceCalculator <|.. BaseRoomPrice
PriceCalculator <|.. ExtraDecorator
ExtraDecorator --> PriceCalculator : wrapped
ExtraDecorator <|-- ExtraBedDecorator
ExtraDecorator <|-- AirportPickupDecorator
ExtraDecorator <|-- LateCheckoutDecorator
PriceCalculatorFactory ..> PriceCalculator : builds chain
```

**Without the pattern.** Pricing would contain repeated conditions for extras, or many subclasses for combinations of extras.

**Trade-off.** The wrapper chain adds objects and can make debugging less direct. The benefit is that extras can be combined without changing the base room price class.

## 5. Adapter

**Problem.** PayFastClient uses cents and error codes, while GlobalPayGateway uses BigDecimal and exceptions.

**Implementation.** PaymentGateway defines charge() and refund(). PayFastAdapter and GlobalPayAdapter translate amounts, results and provider failures into the application's contract. PaymentService depends on PaymentGateway rather than SDK types. A successful PaymentReceipt stores the original gateway so a refund uses the same provider even after the manager changes the active gateway.

```mermaid
classDiagram
PaymentService --> PaymentGateway
PaymentGateway <|.. PayFastAdapter
PaymentGateway <|.. GlobalPayAdapter
PayFastAdapter --> PayFastClient
GlobalPayAdapter --> GlobalPayGateway
PaymentReceipt --> PaymentGateway : original provider
```

**Without the pattern.** PaymentService would contain provider-specific branches, amount conversions and SDK error handling.

**Trade-off.** Each provider needs its own adapter and tests, but SDK changes are isolated and payment logic uses one interface.

## 6. State

**Problem.** Booking actions depend on the current lifecycle state. A single large conditional method would be hard to maintain.

**Implementation.** Booking stores a BookingState. AbstractBookingState rejects invalid actions by default. PendingState allows payment and cancellation; ConfirmedState allows check-in, cancellation and no-show; CheckedInState allows check-out. CheckedOutState, CancelledState and NoShowState reject normal transitions. BookingService checks date and room rules and performs side effects before applying the returned state. State queries also control date blocking and report eligibility.

```mermaid
classDiagram
Booking --> BookingState : current state
BookingState <|.. AbstractBookingState
AbstractBookingState <|-- PendingState
AbstractBookingState <|-- ConfirmedState
AbstractBookingState <|-- CheckedInState
AbstractBookingState <|-- CheckedOutState
AbstractBookingState <|-- CancelledState
AbstractBookingState <|-- NoShowState
BookingService ..> BookingState : validates action
```

**Without the pattern.** BookingService would repeatedly switch on the booking status for every action.

**Trade-off.** There are more classes, and transitions must remain consistent with service side effects. Each state's allowed operations are easier to understand and test.

## 7. Observer

**Problem.** Booking events must notify email, SMS, housekeeping and audit components without coupling booking logic to every listener.

**Implementation.** BookingService publishes BookingEvent through BookingEventPublisher. InMemoryBookingEventPublisher sends each event to its registered BookingEventListener objects. EmailListener and SmsListener simulate delivery in the console; SMS is printed only when a phone is present. HousekeepingListener creates a task on CHECKED_OUT. AuditLogListener records events. Main registers all listeners.

```mermaid
classDiagram
BookingService --> BookingEventPublisher
BookingEventPublisher <|.. InMemoryBookingEventPublisher
InMemoryBookingEventPublisher --> "0..*" BookingEventListener : subscribers
BookingEventListener <|.. EmailListener
BookingEventListener <|.. SmsListener
BookingEventListener <|.. HousekeepingListener
BookingEventListener <|.. AuditLogListener
HousekeepingListener --> HousekeepingService
AuditLogListener --> AuditLog
```

**Without the pattern.** BookingService would directly call each notification, housekeeping and logging component whenever a booking changed.

**Trade-off.** Event flow is less direct. The current publisher is synchronous and does not isolate listener failures; the design is intended for the local console application, not guaranteed production message delivery.

## 8. Command

**Problem.** Receptionists need multi-level undo and redo while preserving business rules and an audit trail.

**Implementation.** ReceptionistMenu uses CommandHistory to execute CreateBookingCommand, CheckInCommand, CheckOutCommand and CancelBookingCommand. Command defines execute() and undo(). CommandHistory maintains two Deque stacks and records successful execute, undo and redo operations through Consumer<String>; Main supplies audit::record. Commands delegate to BookingService. Check-in, check-out and cancellation capture BookingSnapshot and the resulting state. Undoing check-out removes its cleaning task and restores the room and booking state. A completed cleaning task or a refunded cancellation prevents the corresponding undo. CreateBookingCommand retains its Booking for redo.

```mermaid
classDiagram
ReceptionistMenu --> CommandHistory
CommandHistory --> "0..*" Command : undo and redo
Command <|.. CreateBookingCommand
Command <|.. CheckInCommand
Command <|.. CheckOutCommand
Command <|.. CancelBookingCommand
CreateBookingCommand --> BookingService
CheckInCommand --> BookingService
CheckOutCommand --> BookingService
CancelBookingCommand --> BookingService
CheckInCommand --> BookingSnapshot
CheckOutCommand --> BookingSnapshot
CancelBookingCommand --> BookingSnapshot
```

**Without the pattern.** The menu would need custom undo code and a separate history representation for each operation.

**Trade-off.** Commands require extra state and guarded reversal logic. Not every operation can be reversed, especially a paid refund. Failed undo or redo operations leave the history stacks unchanged.

## Supporting design choices

- Repository interfaces isolate storage from services. In-memory implementations are wired in Main.
- Money, DateRange and Email are value objects. Money uses BigDecimal and final HALF_UP rounding.
- Clock is injected into date-dependent services and fixed in acceptance scenarios.
- Main is the composition root for the console application.
- The final integrated build passed 43 Maven/JUnit tests on main, including a test that runs all 24 Appendix A scenarios. This is evidence of tested behavior, not a guarantee against every unseen case.
