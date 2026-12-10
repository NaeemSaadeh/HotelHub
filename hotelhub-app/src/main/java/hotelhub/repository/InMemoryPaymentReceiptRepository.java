package hotelhub.repository;

import hotelhub.exception.PaymentException;
import hotelhub.payment.PaymentReceipt;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class InMemoryPaymentReceiptRepository implements PaymentReceiptRepository {
    private final Map<Integer, PaymentReceipt> receipts = new HashMap<>();

    @Override
    public void save(PaymentReceipt receipt) {
        Objects.requireNonNull(receipt, "receipt");
        int bookingId = receipt.bookingId();
        if (receipts.containsKey(bookingId)) {
            throw new PaymentException("A payment receipt already exists for booking " + bookingId);
        }
        receipts.put(bookingId, receipt);
    }

    @Override
    public Optional<PaymentReceipt> findByBookingId(int bookingId) {
        return Optional.ofNullable(receipts.get(bookingId));
    }
}
