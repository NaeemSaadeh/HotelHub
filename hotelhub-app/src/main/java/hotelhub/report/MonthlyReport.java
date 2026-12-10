package hotelhub.report;

import hotelhub.model.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Objects;

public record MonthlyReport(YearMonth month, long bookedRoomNights, long capacityRoomNights,
                            BigDecimal occupancyRate, Money revenue) {
    public MonthlyReport {
        Objects.requireNonNull(month);
        Objects.requireNonNull(occupancyRate);
        Objects.requireNonNull(revenue);
    }

    public String asText() {
        BigDecimal percentage = occupancyRate.movePointRight(2).setScale(2, RoundingMode.HALF_UP);
        return "HotelHub report for " + month + "\n"
                + "Booked room-nights: " + bookedRoomNights + "\n"
                + "Capacity room-nights: " + capacityRoomNights + "\n"
                + "Occupancy: " + percentage.toPlainString() + "%\n"
                + "Revenue: " + revenue.amount().toPlainString() + "\n";
    }
}
