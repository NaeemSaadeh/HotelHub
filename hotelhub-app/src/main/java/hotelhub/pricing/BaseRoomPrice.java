package hotelhub.pricing;

import java.math.BigDecimal;

public final class BaseRoomPrice implements PriceCalculator {
    @Override
    public BigDecimal calculate(PricingContext context) {
        return context.room().charges(context.nights());
    }
}
