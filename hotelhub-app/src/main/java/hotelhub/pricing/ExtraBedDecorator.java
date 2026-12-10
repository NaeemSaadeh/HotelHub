package hotelhub.pricing;

import java.math.BigDecimal;

public final class ExtraBedDecorator extends ExtraDecorator {
    private static final BigDecimal PRICE = new BigDecimal("15");

    public ExtraBedDecorator(PriceCalculator wrapped) {
        super(wrapped);
    }

    @Override
    public BigDecimal calculate(PricingContext context) {
        return wrapped.calculate(context).add(PRICE.multiply(BigDecimal.valueOf(context.nights())));
    }
}
