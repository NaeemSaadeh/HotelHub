package hotelhub.model;

import java.math.BigDecimal;

public final class DoubleRoom extends Room {
    private static final BigDecimal NIGHTLY_RATE = new BigDecimal("90");

    public DoubleRoom(int number) {
        super(number);
    }

    @Override
    public BigDecimal charges(long nights) {
        return nightlyCharges(NIGHTLY_RATE, nights);
    }
}
