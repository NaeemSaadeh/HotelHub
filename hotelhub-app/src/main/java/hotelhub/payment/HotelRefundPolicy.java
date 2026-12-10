package hotelhub.payment;

import hotelhub.exception.PaymentException;
import hotelhub.model.MembershipLevel;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class HotelRefundPolicy implements RefundPolicy {
    @Override
    public BigDecimal calculate(BigDecimal paid, long daysUntilCheckIn, MembershipLevel level) {
        Objects.requireNonNull(paid, "paid");
        Objects.requireNonNull(level, "level");
        if (paid.signum() < 0) {
            throw new PaymentException("Paid amount cannot be negative");
        }

        BigDecimal refund;
        if (level == MembershipLevel.GOLD || daysUntilCheckIn >= 7) {
            refund = paid;
        } else if (daysUntilCheckIn >= 2) {
            refund = paid.multiply(new BigDecimal("0.50"));
        } else {
            refund = BigDecimal.ZERO;
        }
        return refund.setScale(2, RoundingMode.HALF_UP);
    }
}
