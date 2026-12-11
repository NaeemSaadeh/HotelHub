package hotelhub.payment;

import hotelhub.model.Money;
import hotelhub.exception.PaymentException;
import java.util.Objects;
import java.util.Optional;

public record PaymentReceipt(int bookingId, PaymentGateway gateway,
                             Optional<String> providerReference, Money paidAmount) {
    public PaymentReceipt {
        Objects.requireNonNull(gateway, "gateway");
        Objects.requireNonNull(providerReference, "providerReference");
        Objects.requireNonNull(paidAmount, "paidAmount");
    }

    void validateRefund(PaymentGateway provider, Money amount) {
        if (provider != gateway) {
            throw new PaymentException("Refund must use the original payment gateway");
        }
        if (amount.amount().signum() < 0 || amount.amount().compareTo(paidAmount.amount()) > 0) {
            throw new PaymentException("Refund must be between zero and the paid amount");
        }
    }
}
