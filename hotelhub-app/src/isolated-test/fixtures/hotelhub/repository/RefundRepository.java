package hotelhub.repository;

import hotelhub.payment.RefundRecord;
import java.time.YearMonth;
import java.util.List;

public interface RefundRepository {
    List<RefundRecord> findByMonth(YearMonth month);
}
