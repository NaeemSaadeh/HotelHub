package hotelhub.repository;

import hotelhub.payment.RefundRecord;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public interface RefundRepository {
    void save(RefundRecord record);

    Optional<RefundRecord> findByBookingId(int bookingId);

    List<RefundRecord> findByMonth(YearMonth month);
}
