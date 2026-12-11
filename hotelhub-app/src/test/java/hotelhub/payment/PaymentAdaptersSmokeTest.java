package hotelhub.payment;

import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;
import hotelhub.exception.PaymentException;
import hotelhub.model.Money;
import java.math.BigDecimal;

public final class PaymentAdaptersSmokeTest {
    @org.junit.jupiter.api.Test
    void runChecks() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        PaymentGateway payFast = new PayFastAdapter(new PayFastClient(), "demo", "USD");
        PaymentGateway globalPay = new GlobalPayAdapter(new GlobalPayGateway(), "demo", "USD");
        PaymentReceipt receipt = payFast.charge(1, money("174.00"));
        check(receipt.bookingId() == 1 && receipt.gateway() == payFast
                && receipt.paidAmount().equals(money("174.00")), "Receipt contents");
        check(receipt.providerReference().isEmpty(), "PayFast has no reference");
        payFast.refund(receipt, money("87.00"));
        rejects(() -> globalPay.refund(receipt, money("87.00")), "Wrong gateway");
        rejects(() -> payFast.refund(receipt, money("174.01")), "Refund above payment");
        rejects(() -> payFast.refund(receipt, money("-0.01")), "Negative refund");
        payFast.charge(2, money("5000.00"));
        rejects(() -> payFast.charge(2, money("5000.01")), "PayFast limit");
        PaymentReceipt globalReceipt = globalPay.charge(3, money("3000.00"));
        check(globalReceipt.providerReference().isPresent(), "GlobalPay reference");
        globalPay.refund(globalReceipt, money("1500.00"));
        rejects(() -> globalPay.charge(3, money("3000.01")), "GlobalPay limit");
        rejects(() -> globalPay.charge(4, money("3784.50")), "Y2 amount declined");
        payFast.charge(4, money("3784.50"));
        for (PaymentGateway gateway : new PaymentGateway[] {payFast, globalPay}) {
            rejects(() -> gateway.charge(5, money("0.00")), "Zero charge");
            rejects(() -> gateway.charge(5, money("-1.00")), "Negative charge");
        }
        rejects(() -> payFast.charge(6, money("92233720368547758.08")), "Cents overflow");
        PaymentGateway zeroFast = new PayFastAdapter(new PayFastClient() {
            @Override public int reverseTxn(String key, long cents) {
                throw new AssertionError("Zero refund reached PayFast SDK");
            }
        }, "demo", "USD");
        zeroFast.refund(zeroFast.charge(7, money("10.00")), money("0.00"));
        PaymentGateway zeroGlobal = new GlobalPayAdapter(new GlobalPayGateway() {
            @Override public void refund(String token, String reference, BigDecimal amount) {
                throw new AssertionError("Zero refund reached GlobalPay SDK");
            }
        }, "demo", "USD");
        zeroGlobal.refund(zeroGlobal.charge(8, money("10.00")), money("0.00"));
        System.out.println("PASS: payment adapter smoke checks");
    }

    private static Money money(String value) {
        return new Money(new BigDecimal(value));
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    private static void rejects(Runnable action, String label) {
        try {
            action.run();
        } catch (PaymentException expected) {
            System.out.println("PASS: " + label);
            return;
        }
        throw new AssertionError("Expected PaymentException: " + label);
    }
}
