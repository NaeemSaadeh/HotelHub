package hotelhub.repository;

import hotelhub.exception.PaymentException;
import hotelhub.payment.RefundRecord;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class InMemoryRefundRepository implements RefundRepository {
    private final Map<Integer, RefundRecord> refunds = new HashMap<>();

    @Override
    public void save(RefundRecord record) {
        Objects.requireNonNull(record, "record");
        if (refunds.containsKey(record.bookingId())) {
            throw new PaymentException("Booking " + record.bookingId() + " has already been refunded");
        }
        refunds.put(record.bookingId(), record);
    }

    @Override
    public Optional<RefundRecord> findByBookingId(int bookingId) {
        return Optional.ofNullable(refunds.get(bookingId));
    }

    @Override
    public List<RefundRecord> findByMonth(YearMonth month) {
        Objects.requireNonNull(month, "month");
        List<RefundRecord> result = new ArrayList<>();
        for (RefundRecord record : refunds.values()) {
            if (YearMonth.from(record.date()).equals(month)) {
                result.add(record);
            }
        }
        return List.copyOf(result);
    }
}
