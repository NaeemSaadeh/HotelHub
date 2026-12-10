package hotelhub.payment;

import hotelhub.model.Money;
import java.time.LocalDate;

public record RefundRecord(int bookingId, Money amount, LocalDate date) {}
