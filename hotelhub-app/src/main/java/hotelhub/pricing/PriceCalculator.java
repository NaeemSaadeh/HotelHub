package hotelhub.pricing;

import java.math.BigDecimal;

public interface PriceCalculator {
    BigDecimal calculate(PricingContext context);
}
