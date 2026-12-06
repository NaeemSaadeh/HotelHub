# Part A - Legacy System Analysis

Student: Naeem Saadeh

| # | File / Method | Problem | Principle or Smell | Consequence |
|---|---|---|---|---|
| 1 | HotelManager.java - bookRoom() | The method handles booking, pricing, storage, notifications and receipts. | SRP | Changes in one responsibility may affect other operations. |
| 2 | HotelManager.java - Line 13 | Booking information is stored as a String instead of a Booking object. | Primitive Obsession | Data is difficult to manage and validate. |
| 3 | HotelManager.java - isBooked() | The method checks room numbers without checking booking dates. | Business Logic Bug | Valid bookings for different dates may be rejected. |
| 4 | HotelManager.java - bookRoom() | The guest email is not validated. | Missing Validation | Invalid email addresses can be accepted. |
