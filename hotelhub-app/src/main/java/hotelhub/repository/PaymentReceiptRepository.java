package hotelhub.repository;

import hotelhub.payment.PaymentReceipt;
import java.util.Optional;

public interface PaymentReceiptRepository {
    void save(PaymentReceipt receipt);

    Optional<PaymentReceipt> findByBookingId(int bookingId);
}
