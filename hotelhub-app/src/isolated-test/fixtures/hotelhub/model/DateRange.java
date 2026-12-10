package hotelhub.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record DateRange(LocalDate checkIn, LocalDate checkOut) {
    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }
}
