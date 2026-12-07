# HotelHub — Shared contracts for design checkpoint

**Status: proposed team design, not implemented or instructor-approved.**

Keep the six original contribution files in `docs/`. Add the three team review files separately. Review these contracts and manually update the detailed UML together before the checkpoint. This file records proposed integration decisions; do not treat them as implemented behavior. The assignment requires a final UML matching the code and does not accept purely auto-generated diagrams.

## 1. Ownership and packages

| Owner | Packages / responsibilities |
|---|---|
| Naeem | `model` (Guest, Booking, Email, DateRange, MembershipLevel, BookingExtra), `service` (BookingService), `state`, `command`, booking repositories, ReceptionistMenu |
| Noor | `model` (Room, subclasses, RoomStatus, Money), `room` (factory and loader), `pricing`, `report`, room repositories, ManagerMenu |
| Kinda | `payment`, `notification`, `housekeeping`, payment/refund repositories, HousekeepingMenu, Main wiring with team |
| All | `repository` interfaces and in-memory implementations (each owner creates their own), `ui` menu contracts, `exception`, integration and AcceptanceScenarios |

Use one root package, proposed `hotelhub`, in the new Java project. Names in the individual drafts are logical package labels; agree on the actual Java imports together. `Main` alone wires the concrete infrastructure. Constructors of services accept dependencies. Keep legacy-hotel and payment-sdk unchanged. Use Java 17 and a separate new source tree.

## 2. Booking and pricing (Naeem + Noor)

- `Guest`: `getName(): String`, `getEmail(): Email`, `getPhone(): Optional<String>`, `getMembership(): MembershipLevel`; validate name and email, keep optional phone.
- `DateRange`: immutable; `checkIn()`, `checkOut()` return `LocalDate`, `nights(): long`, `overlaps(DateRange): boolean`. Half-open interval [checkIn, checkOut); reject end <= start.
- `Room`: `getNumber(): int`, `getStatus(): RoomStatus`, `setStatus(RoomStatus): void`, `charges(long nights): BigDecimal`. Maintenance is status, not a room subtype.
- `RoomRepository`: `findById(int): Optional<Room>`, `findAll(): List<Room>`, `save(Room): void`.
- `BookingBuilder`: fluent setters from Naeem's draft, `pricingContext(): PricingContext`, `build(int id, Money total): Booking`. Both validate required fields. `PricingContext` provides room, dates, membership and an immutable copy of extras. Use `specialRequests` as unpriced text.
- `PricingService.calculate(BookingBuilder): Money` uses `builder.pricingContext()`. `setStrategy(PricingStrategy): void` changes only future bookings. `Money.amount(): BigDecimal`, `add(Money)`, `subtract(Money)` return immutable values. Round final result HALF_UP to scale 2; no intermediate rounding. Existing booking total is immutable.
- `Booking`: `getId(): int`, `getGuest()`, `getRoom()`, `getDates()`, `getTotal()`, `getStatus()`. Add read-only state-based queries `blocksDates()`, `countsForRevenue()`, `countsForOccupancy()` delegated to `BookingState`; do not branch on status with switch/if chains.
- `BookingRepository`: `save(Booking): void`, `findById(int): Optional<Booking>`, `findAll(): List<Booking>`, `remove(int): void`. Return unmodifiable views or copies.

## 3. Payment and refund (Kinda + Naeem + Noor)

| API | Proposed contract |
|---|---|
| `PaymentService.pay(Booking)` | boolean; true only after charge succeeds and receipt saved. False on decline; leave PENDING. |
| `PaymentService.refund(Booking)` | Money; zero if no refund due. On provider failure raise project-level exception, do not mark cancellation successful. |
| `PaymentService.setGateway(PaymentGateway)` | void; manager changes provider for future payments only. |
| `PaymentGateway.charge(int bookingId, Money amount)` | PaymentReceipt; SDK details stay inside adapter. |
| `PaymentGateway.refund(PaymentReceipt receipt, Money amount)` | void on success; throw domain error on failure. |
| `RefundPolicy.calculate(BigDecimal paid, long daysUntilCheckIn, MembershipLevel level)` | BigDecimal; 7+ days 100%, 2–6 days 50%, less than 2 days 0%; GOLD always 100%. |
| `PaymentReceiptRepository.findByBookingId(int)` | Optional<PaymentReceipt>; retains original gateway and provider reference. |
| `RefundRepository.findByMonth(YearMonth)` | List<RefundRecord>; successful positive refunds only; use injected Clock for transaction date. |

PayFast uses exact cents (5,000.00 limit; no transaction ID from SDK). GlobalPay uses BigDecimal and transaction reference (3,000.00 limit). Do not modify either SDK. Both adapters translate errors to meaningful project exceptions. Refund via original gateway, not currently selected gateway. Do not call SDK for zero. A pending cancellation must not call a refund provider.

## 4. Lifecycle, events and commands (Naeem + Kinda)

- State classes determine permissible actions and next state. Use `BookingState` methods `pay`, `checkIn`, `checkOut`, `cancel`, `markNoShow`, `status`, plus the state-based query methods above. Invalid actions throw `InvalidStateTransitionException`. `BookingService` checks dates and room constraints before side effects. Call the state action to validate before changing state; apply only after the operation succeeds. Inject Clock. `RoomNotAvailableException` for overlap or maintenance; dirty room cannot be checked in.
- Proposed blocking states: PENDING, CONFIRMED, CHECKED_IN; CHECKED_OUT, CANCELLED and NO_SHOW release future availability. Same-day checkout/check-in allowed by date overlap calculation but cleaning must finish before check-in.
- `BookingService.cancel(int): Money` returns refund actually paid; `snapshot(int): BookingSnapshot`, `restore(BookingSnapshot): void`, `removePending(int): void`, `restoreCreated(Booking): void` support command history. Agree on package-private domain mutation boundaries; expose controlled service methods rather than public setters for state.
- `BookingEventPublisher.publish(BookingEvent): void` is an interface; `InMemoryBookingEventPublisher.subscribe(BookingEventListener): void` wires observers in Main. `BookingEventType`: CREATED, CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED, NO_SHOW. Events contain booking id, room number, guest email and optional phone; publish after successful changes. Email always, SMS only if phone exists. Checkout generates exactly one cleaning task.
- `HousekeepingService` receives RoomRepository; `createTask(int bookingId,int roomNumber)`, `removeTask(int bookingId)`, `listTasks(): List<CleaningTask>`, `markCleaned(int taskId)`; marking cleaned sets room AVAILABLE and completes task. `CleaningTask` records id, booking id, room number and completion.
- `AuditLog.record(String): void` shared by `AuditLogListener` and `CommandHistory`. Audit both state events and command execute/undo/redo (including explanatory refused-operation entries as a proposed decision). Never report a failed refund as successful.
- `CommandHistory` uses undo/redo stacks. Only successful operations move between stacks, and a new successful command clears redo. Checkout undo restores CHECKED_IN/OCCUPIED and removes the associated task; redo replays checkout and creates one task. Refunded cancellation is not undoable. Proposed safety guards: refuse undo of create if already paid, refuse checkout undo if cleaning completed or room reallocated; confirm with instructor. Redo create preserves original id and price and rechecks availability. A zero-refund cancellation may be undone only if its restoration is valid; preserve original receipt. Keep snapshots sufficient to restore prior state/room without recharging or refunding twice.

## 5. Reports (Noor + Kinda)

The specification explicitly gives monthly occupancy formula and revenue = totals of CONFIRMED, CHECKED_IN, CHECKED_OUT minus refunds. Keep these exact requirements. For implementation, proposed: count the intersection of qualifying booking dates with the selected month, use all rooms × days as denominator, exclude PENDING/CANCELLED/NO_SHOW from occupancy, group eligible revenue by check-in month and successful refunds by refund transaction month. Ask the instructor to confirm status eligibility and month attribution, especially cancellations and cross-month stays; do not silently replace the required revenue formula. `ReportService.generate(YearMonth): MonthlyReport`; `ReportExporter.export(MonthlyReport, Path): void`.

## 6. Before starting Part C

- Team reviews and manually edits the combined UML in draw.io, resolves reference aliases and package labels, and adds missing constructor signatures, custom exceptions, Main and acceptance runner details. Shared contract pages supplement the preserved original detail pages; where older pages omit a new method or field, update them during review.
- Confirm instructor feedback, including reporting and undo edge cases. Keep agreed changes on a feature branch with review and merge, not directly on main.
- Each member implements their own reviewed classes, tests and meaningful commits. Run all Appendix A scenarios: P1–P5, Y1–Y3, R1–R5, L1–L8, U1–U3 (24 total); compare actual and expected results. No tests of the new system have been run yet.
- Complete the three Part A before/after code examples after Part C, pattern justifications, contribution and AI Usage Statement; tag v1.0 before change request and v1.1 after. Document actual contributions and assistance accurately.
