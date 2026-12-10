package hotelhub.pricing;

import java.math.BigDecimal;

public interface PricingStrategy {
    BigDecimal adjust(BigDecimal subtotal, PricingContext context);
}
