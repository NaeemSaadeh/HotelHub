package hotelhub.pricing;

import java.util.Objects;

public abstract class ExtraDecorator implements PriceCalculator {
    protected final PriceCalculator wrapped;

    protected ExtraDecorator(PriceCalculator wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped);
    }
}
