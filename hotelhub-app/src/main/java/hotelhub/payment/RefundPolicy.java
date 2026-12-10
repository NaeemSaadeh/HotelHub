package hotelhub.payment;

import hotelhub.model.MembershipLevel;
import java.math.BigDecimal;

public interface RefundPolicy {
    BigDecimal calculate(BigDecimal paid, long daysUntilCheckIn, MembershipLevel level);
}
