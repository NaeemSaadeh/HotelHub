package hotelhub.payment;

public final class PaymentService {
    private PaymentGateway gateway;

    public void setGateway(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    public PaymentGateway selectedGateway() {
        return gateway;
    }
}
