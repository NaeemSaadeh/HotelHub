package hotelhub.model;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyTest {
    @Test
    void roundsHalfUpAndSupportsExactArithmetic() {
        Money price = new Money(new BigDecimal("1.005"));
        assertEquals(new BigDecimal("1.01"), price.amount());
        assertEquals(new BigDecimal("-1.01"), new Money(new BigDecimal("-1.005")).amount());
        Money fee = new Money(new BigDecimal("2.5"));
        assertEquals(new BigDecimal("3.51"), price.add(fee).amount());
        assertEquals(new BigDecimal("-1.49"), price.subtract(fee).amount());
        assertEquals(new BigDecimal("1.01"), price.amount());
    }
}
