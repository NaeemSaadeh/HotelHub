package hotelhub.pricing;

import hotelhub.model.BookingBuilder;
import hotelhub.model.Money;

import java.math.BigDecimal;
import java.util.Objects;

public final class PricingService {
    private static final BigDecimal VAT = new BigDecimal("1.16");

    private PricingStrategy strategy;
    private final PriceCalculatorFactory calculators;

    public PricingService(PricingStrategy strategy, PriceCalculatorFactory calculators) {
        this.strategy = Objects.requireNonNull(strategy);
        this.calculators = Objects.requireNonNull(calculators);
    }

    public void setStrategy(PricingStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy);
    }

    public Money calculate(BookingBuilder builder) {
        return calculate(builder.pricingContext());
    }

    Money calculate(PricingContext context) {
        BigDecimal subtotal = calculators.create(context.extras()).calculate(context);
        return new Money(strategy.adjust(subtotal, context).multiply(VAT));
    }
}
