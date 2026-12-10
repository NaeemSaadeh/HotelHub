package hotelhub.pricing;

import java.math.BigDecimal;
import java.time.Month;

public final class StandardPricing implements PricingStrategy {
    private static final BigDecimal SUMMER = new BigDecimal("1.20");
    private static final BigDecimal LONG_STAY = new BigDecimal("0.90");
    private static final BigDecimal SILVER = new BigDecimal("0.95");
    private static final BigDecimal GOLD = new BigDecimal("0.90");

    @Override
    public BigDecimal adjust(BigDecimal subtotal, PricingContext context) {
        Month month = context.checkIn().getMonth();
        if (month == Month.JULY || month == Month.AUGUST) {
            subtotal = subtotal.multiply(SUMMER);
        }
        if (context.nights() >= 7) {
            subtotal = subtotal.multiply(LONG_STAY);
        }
        return switch (context.membership()) {
            case REGULAR -> subtotal;
            case SILVER -> subtotal.multiply(SILVER);
            case GOLD -> subtotal.multiply(GOLD);
        };
    }
}
