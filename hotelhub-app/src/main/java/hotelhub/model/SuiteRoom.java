package hotelhub.model;

import java.math.BigDecimal;

public final class SuiteRoom extends Room {
    private static final BigDecimal NIGHTLY_RATE = new BigDecimal("180");
    private static final BigDecimal WELCOME_BASKET = new BigDecimal("25");

    public SuiteRoom(int number) {
        super(number);
    }

    @Override
    public BigDecimal charges(long nights) {
        return nightlyCharges(NIGHTLY_RATE, nights).add(WELCOME_BASKET);
    }
}
