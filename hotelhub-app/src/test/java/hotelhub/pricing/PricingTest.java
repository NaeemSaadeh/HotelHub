package hotelhub.pricing;

import hotelhub.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static hotelhub.model.BookingExtra.*;
import static hotelhub.model.MembershipLevel.*;
import static org.junit.jupiter.api.Assertions.*;

class PricingTest {
    private final PriceCalculatorFactory calculators = new PriceCalculatorFactory(new BaseRoomPrice(),
            Map.of(EXTRA_BED, ExtraBedDecorator::new, AIRPORT_PICKUP, AirportPickupDecorator::new,
                    LATE_CHECKOUT, LateCheckoutDecorator::new));
    private final PricingService pricing = new PricingService(new StandardPricing(), calculators);

    @Test
    void matchesP1ThroughP4() {
        assertTotal("174.00", context(new SingleRoom(101), "2026-03-10", 3, REGULAR, Set.of()));
        assertTotal("231.42", context(new DoubleRoom(201), "2026-11-05", 2, SILVER, Set.of(EXTRA_BED)));
        assertTotal("1702.56", context(new SuiteRoom(301), "2026-07-01", 8, GOLD,
                Set.of(AIRPORT_PICKUP, LATE_CHECKOUT)));
        pricing.setStrategy(new RamadanPricing());
        assertTotal("266.22", context(new DoubleRoom(201), "2026-02-15", 3, REGULAR, Set.of()));
    }

    @Test
    void pricingSwitchChangesOnlyNewCalculationsAndRamadanReplacesAllAdjustments() {
        PricingContext context = context(new SuiteRoom(301), "2026-08-01", 7, GOLD, Set.of());
        Money previous = pricing.calculate(context);
        assertTotal("1448.86", context);
        pricing.setStrategy(new RamadanPricing());
        assertTotal("1267.01", context);
        assertEquals(new BigDecimal("1448.86"), previous.amount());
    }

    @Test
    void standardAdjustmentsStartOnCheckInAndSevenNightThreshold() {
        assertTotal("348.00", context(new SingleRoom(101), "2026-06-30", 6, REGULAR, Set.of()));
        assertTotal("438.48", context(new SingleRoom(101), "2026-08-31", 7, REGULAR, Set.of()));
        assertTotal("365.40", context(new SingleRoom(101), "2026-09-01", 7, REGULAR, Set.of()));
    }

    @Test
    void matchesTheY2PriceBeforePayment() {
        assertTotal("3784.50", context(new SuiteRoom(301), "2026-11-01", 20, REGULAR, Set.of()));
    }

    @Test
    void decoratorsComposeInAnyOrderAndContextCopiesExtras() {
        Set<BookingExtra> extras = EnumSet.allOf(BookingExtra.class);
        PricingContext context = context(new SingleRoom(101), "2026-03-10", 2, REGULAR, extras);
        extras.clear();
        assertEquals(3, context.extras().size());
        assertThrows(UnsupportedOperationException.class, () -> context.extras().clear());
        var first = new ExtraBedDecorator(new AirportPickupDecorator(new LateCheckoutDecorator(new BaseRoomPrice())));
        var second = new LateCheckoutDecorator(new ExtraBedDecorator(new AirportPickupDecorator(new BaseRoomPrice())));
        assertEquals(new BigDecimal("175"), first.calculate(context));
        assertEquals(first.calculate(context), second.calculate(context));
        assertTotal("203.00", context);
    }

    private void assertTotal(String expected, PricingContext context) {
        assertEquals(new BigDecimal(expected), pricing.calculate(context).amount());
    }

    private PricingContext context(Room room, String date, long nights, MembershipLevel membership,
                                   Set<BookingExtra> extras) {
        LocalDate checkIn = LocalDate.parse(date);
        return new PricingContext(room, new DateRange(checkIn, checkIn.plusDays(nights)), membership, extras);
    }
}
