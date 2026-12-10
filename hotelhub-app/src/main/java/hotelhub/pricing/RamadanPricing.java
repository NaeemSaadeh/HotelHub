package hotelhub.pricing;

import java.math.BigDecimal;

public final class RamadanPricing implements PricingStrategy {
    private static final BigDecimal OFFER = new BigDecimal("0.85");

    @Override
    public BigDecimal adjust(BigDecimal subtotal, PricingContext context) {
        return subtotal.multiply(OFFER);
    }
}
