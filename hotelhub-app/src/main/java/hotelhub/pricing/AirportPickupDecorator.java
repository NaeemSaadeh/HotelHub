package hotelhub.pricing;

import java.math.BigDecimal;

public final class AirportPickupDecorator extends ExtraDecorator {
    private static final BigDecimal PRICE = new BigDecimal("20");

    public AirportPickupDecorator(PriceCalculator wrapped) {
        super(wrapped);
    }

    @Override
    public BigDecimal calculate(PricingContext context) {
        return wrapped.calculate(context).add(PRICE);
    }
}
