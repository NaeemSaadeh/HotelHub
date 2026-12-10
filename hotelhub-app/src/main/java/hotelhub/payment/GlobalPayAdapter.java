package hotelhub.payment;

import com.thirdparty.GlobalPayGateway;
import hotelhub.exception.PaymentException;
import hotelhub.model.Money;
import java.util.Optional;

public class GlobalPayAdapter implements PaymentGateway {
    private final GlobalPayGateway gateway;
    private final String apiToken;
    private final String currency;

    public GlobalPayAdapter(GlobalPayGateway gateway, String apiToken, String currency) {
        this.gateway = gateway;
        this.apiToken = apiToken;
        this.currency = currency;
    }

    @Override
    public PaymentReceipt charge(int bookingId, Money amount) {
        if (amount.amount().signum() <= 0) {
            throw new PaymentException("Charge must be positive");
        }
        try {
            String reference = gateway.charge(apiToken, amount.amount(), currency, String.valueOf(bookingId));
            return new PaymentReceipt(bookingId, this, Optional.of(reference), amount);
        } catch (GlobalPayGateway.GlobalPayException ex) {
            throw new PaymentException("GlobalPay charge failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void refund(PaymentReceipt receipt, Money amount) {
        receipt.validateRefund(this, amount);
        if (amount.amount().signum() == 0) return;
        String reference = receipt.providerReference()
                .orElseThrow(() -> new PaymentException("Missing GlobalPay transaction reference"));
        try {
            gateway.refund(apiToken, reference, amount.amount());
        } catch (GlobalPayGateway.GlobalPayException ex) {
            throw new PaymentException("GlobalPay refund failed: " + ex.getMessage(), ex);
        }
    }
}
