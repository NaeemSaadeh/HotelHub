package hotelhub.payment;

import hotelhub.model.Money;

public interface PaymentGateway {
    PaymentReceipt charge(int bookingId, Money amount);

    void refund(PaymentReceipt receipt, Money amount);
}
