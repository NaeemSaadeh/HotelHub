# HotelHub | Legacy Analysis — Kinda

Draft for the team’s Part A table. Sources are the Java files under `HotelHub_Starter/legacy-hotel`.

| # | File / method | Problem | Principle or smell violated | Consequence |
|---|---|---|---|---|
| 1 | `HotelManager.java` / `bookRoom()`, `cancelBooking()` | `HotelManager` constructs `EmailSender` directly and invokes it inside booking and cancellation. | Dependency Inversion Principle (DIP), hidden dependency | Tests cannot substitute a fake sender through the constructor. Adding an SMS channel requires editing booking logic. |
| 2 | `HotelService.java`, `HousekeepingStaff.java` | A housekeeping class must implement booking, cancellation, reporting, and promotional email methods. Some throw exceptions and others do nothing. | Interface Segregation Principle (ISP), fat interface | Callers can invoke unrelated operations on a housekeeping object and receive an exception or a silent no-op. |
| 3 | `HotelManager.java` / `cancelBooking()` | It chooses refund percentages from the length of the stay and a `VIP:` name prefix. The method calculates and emails a refund amount but never calls a payment provider. | Hard-coded business rules, missing side effect | A booking can be deleted and advertised as refunded even though no money was returned. The calculation also ignores the date-based rules in Part B. |

## Proposed fixes to discuss

1. Publish booking events to an injected publisher. Email, SMS, housekeeping, and audit can subscribe independently. Booking actions can be tested with a fake publisher.
2. Give the Housekeeping menu a focused service with operations to list tasks and mark a room cleaned. It needs no booking or reporting methods.
3. Calculate the amount with a refund policy and use the gateway that processed the original payment. Use `BigDecimal`, skip the SDK call for zero, and record whether a refund actually succeeded so the cancellation command can enforce the undo rule.

The team should merge these rows with the other analyses and verify that all five SOLID principles appear in the combined table.

## Legacy run

Running the supplied Main cancelled Ahmad’s booking of 174.00 USD. The program deleted the booking and printed an email quoting a 139.20 USD refund. Inspection of cancelBooking() confirms that it never calls a payment provider.
