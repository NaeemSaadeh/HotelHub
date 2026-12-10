package hotelhub.payment;

import com.thirdparty.PayFastClient;
import hotelhub.exception.PaymentException;
import hotelhub.model.Money;
import java.util.Optional;

public class PayFastAdapter implements PaymentGateway {
    private final PayFastClient client;
    private final String merchantKey;
    private final String currency;

    public PayFastAdapter(PayFastClient client, String merchantKey, String currency) {
        this.client = client;
        this.merchantKey = merchantKey;
        this.currency = currency;
    }

    private long cents(Money amount) {
        try {
            return amount.amount().movePointRight(2).longValueExact();
        } catch (ArithmeticException ex) {
            throw new PaymentException("Amount exceeds PayFast's supported range", ex);
        }
    }

    @Override
    public PaymentReceipt charge(int bookingId, Money amount) {
        if (amount.amount().signum() <= 0) {
            throw new PaymentException("Charge must be positive");
        }
        int result = client.makeTxn(merchantKey, cents(amount), currency);
        if (result != 0) {
            throw new PaymentException("PayFast declined charge (code " + result + ")");
        }
        return new PaymentReceipt(bookingId, this, Optional.empty(), amount);
    }

    @Override
    public void refund(PaymentReceipt receipt, Money amount) {
        receipt.validateRefund(this, amount);
        if (amount.amount().signum() == 0) return;
        int result = client.reverseTxn(merchantKey, cents(amount));
        if (result != 0) {
            throw new PaymentException("PayFast rejected refund (code " + result + ")");
        }
    }
}
