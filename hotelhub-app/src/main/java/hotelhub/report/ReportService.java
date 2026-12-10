package hotelhub.report;

import hotelhub.model.Booking;
import hotelhub.model.DateRange;
import hotelhub.model.Money;
import hotelhub.payment.RefundRecord;
import hotelhub.repository.BookingRepository;
import hotelhub.repository.RefundRepository;
import hotelhub.repository.RoomRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public final class ReportService {
    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final RefundRepository refunds;

    public ReportService(RoomRepository rooms, BookingRepository bookings, RefundRepository refunds) {
        this.rooms = Objects.requireNonNull(rooms);
        this.bookings = Objects.requireNonNull(bookings);
        this.refunds = Objects.requireNonNull(refunds);
    }

    public MonthlyReport generate(YearMonth month) {
        LocalDate monthStart = month.atDay(1);
        LocalDate monthEnd = month.atEndOfMonth();
        long capacity = (long) rooms.findAll().size() * month.lengthOfMonth();
        long booked = 0;
        Money revenue = new Money(BigDecimal.ZERO);

        for (Booking booking : bookings.findAll()) {
            if (booking.countsForOccupancy()) {
                booked += nightsInMonth(booking.getDates(), monthStart, monthEnd);
            }
            if (booking.countsForRevenue() && month.equals(YearMonth.from(booking.getDates().checkIn()))) {
                revenue = revenue.add(booking.getTotal());
            }
        }
        for (RefundRecord refund : refunds.findByMonth(month)) {
            revenue = revenue.subtract(refund.amount());
        }

        BigDecimal occupancy = capacity == 0 ? BigDecimal.ZERO.setScale(4)
                : BigDecimal.valueOf(booked).divide(BigDecimal.valueOf(capacity), 4, RoundingMode.HALF_UP);
        return new MonthlyReport(month, booked, capacity, occupancy, revenue);
    }

    private long nightsInMonth(DateRange dates, LocalDate monthStart, LocalDate monthEnd) {
        LocalDate first = dates.checkIn().isBefore(monthStart) ? monthStart : dates.checkIn();
        if (first.isAfter(monthEnd)) {
            return 0;
        }
        LocalDate checkout = dates.checkOut();
        return checkout.isAfter(monthEnd)
                ? ChronoUnit.DAYS.between(first, monthEnd) + 1
                : Math.max(0, ChronoUnit.DAYS.between(first, checkout));
    }
}
