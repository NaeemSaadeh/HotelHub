package hotelhub.pricing;

import java.math.BigDecimal;

public final class LateCheckoutDecorator extends ExtraDecorator {
    private static final BigDecimal PRICE = new BigDecimal("25");

    public LateCheckoutDecorator(PriceCalculator wrapped) {
        super(wrapped);
    }

    @Override
    public BigDecimal calculate(PricingContext context) {
        return wrapped.calculate(context).add(PRICE);
    }
}
