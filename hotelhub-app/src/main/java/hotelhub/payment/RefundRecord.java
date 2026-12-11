package hotelhub.payment;

import hotelhub.model.Money;
import hotelhub.exception.PaymentException;
import java.time.LocalDate;
import java.util.Objects;

public record RefundRecord(int bookingId, Money amount, LocalDate date) {
    public RefundRecord {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(date, "date");
        if (bookingId <= 0 || amount.amount().signum() <= 0) {
            throw new PaymentException("A refund record needs a valid booking ID and a positive amount");
        }
    }
}
