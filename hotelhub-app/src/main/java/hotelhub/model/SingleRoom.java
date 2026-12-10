package hotelhub.model;

import java.math.BigDecimal;

public final class SingleRoom extends Room {
    private static final BigDecimal NIGHTLY_RATE = new BigDecimal("50");

    public SingleRoom(int number) {
        super(number);
    }

    @Override
    public BigDecimal charges(long nights) {
        return nightlyCharges(NIGHTLY_RATE, nights);
    }
}
