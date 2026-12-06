# Part A – Legacy System Analysis

Student: Noor Yasin

Module: Rooms, Pricing & Reports

| # | File / Method | Problem | Principle or Smell | Consequence |
|---|---|---|---|---|
| 1 | HotelManager.java – bookRoom(), lines 46–60 | Room-specific pricing uses a switch on room type. | OCP | Adding a room type requires modifying existing pricing logic, increasing regression risk. |
| 2 | MaintenanceRoom.java – getPrice() and setPrice(), lines 8–16; HotelManager.java – line 34 | MaintenanceRoom overrides normal pricing operations to throw exceptions; the manager explicitly excludes it using instanceof. | LSP | MaintenanceRoom cannot safely substitute Room in operations relying on its pricing contract. |
| 3 | Room.java – line 4; HotelManager.java – lines 46–77 and 133–135 | Prices, booking totals and revenue use double; unrounded totals are stored. | Floating-point precision | Binary rounding artifacts accumulate and may affect financial reports. The legacy run stored 208.79999999999998 instead of 208.80. |
