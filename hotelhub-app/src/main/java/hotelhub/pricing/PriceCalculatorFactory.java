package hotelhub.pricing;

import hotelhub.model.BookingExtra;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;

public final class PriceCalculatorFactory {
    private final PriceCalculator base;
    private final Map<BookingExtra, UnaryOperator<PriceCalculator>> decorators;

    public PriceCalculatorFactory(PriceCalculator base, Map<BookingExtra, UnaryOperator<PriceCalculator>> decorators) {
        this.base = Objects.requireNonNull(base);
        this.decorators = Map.copyOf(decorators);
    }

    public PriceCalculator create(Set<BookingExtra> extras) {
        PriceCalculator calculator = base;
        for (BookingExtra extra : extras) {
            UnaryOperator<PriceCalculator> decorator = decorators.get(extra);
            if (decorator == null) {
                throw new IllegalArgumentException("No price calculator registered for " + extra);
            }
            calculator = decorator.apply(calculator);
        }
        return calculator;
    }
}
