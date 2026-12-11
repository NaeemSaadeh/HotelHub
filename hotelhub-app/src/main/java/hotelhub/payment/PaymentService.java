package hotelhub.payment;

import hotelhub.exception.PaymentException;
import hotelhub.model.Booking;
import hotelhub.model.Money;
import hotelhub.repository.PaymentReceiptRepository;
import hotelhub.repository.RefundRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

public class PaymentService {
    private PaymentGateway activeGateway;
    private final PaymentReceiptRepository receipts;
    private final RefundPolicy refundPolicy;
    private final RefundRepository refunds;
    private final Clock clock;

    public PaymentService(PaymentGateway activeGateway, PaymentReceiptRepository receipts,
                          RefundPolicy refundPolicy, RefundRepository refunds, Clock clock) {
        this.activeGateway = Objects.requireNonNull(activeGateway, "activeGateway");
        this.receipts = Objects.requireNonNull(receipts, "receipts");
        this.refundPolicy = Objects.requireNonNull(refundPolicy, "refundPolicy");
        this.refunds = Objects.requireNonNull(refunds, "refunds");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public boolean pay(Booking booking) {
        Objects.requireNonNull(booking, "booking");
        if (receipts.findByBookingId(booking.getId()).isPresent()) {
            throw new PaymentException("Booking " + booking.getId() + " has already been paid");
        }

        PaymentReceipt receipt;
        try {
            receipt = activeGateway.charge(booking.getId(), booking.getTotal());
        } catch (PaymentException error) {
            return false;
        }

        receipts.save(receipt);
        return true;
    }

    public Money refund(Booking booking) {
        Objects.requireNonNull(booking, "booking");
        Optional<PaymentReceipt> savedReceipt = receipts.findByBookingId(booking.getId());
        if (savedReceipt.isEmpty()) {
            return new Money(BigDecimal.ZERO);
        }
        if (refunds.findByBookingId(booking.getId()).isPresent()) {
            throw new PaymentException("Booking " + booking.getId() + " has already been refunded");
        }

        PaymentReceipt receipt = savedReceipt.get();
        LocalDate today = LocalDate.now(clock);
        long days = ChronoUnit.DAYS.between(today, booking.getDates().checkIn());
        Money amount = new Money(refundPolicy.calculate(receipt.paidAmount().amount(), days,
                booking.getGuest().getMembership()));
        receipt.validateRefund(receipt.gateway(), amount);
        if (amount.amount().signum() == 0) {
            return amount;
        }

        receipt.gateway().refund(receipt, amount);
        refunds.save(new RefundRecord(booking.getId(), amount, today));
        return amount;
    }

    public void setGateway(PaymentGateway gateway) {
        activeGateway = Objects.requireNonNull(gateway, "gateway");
    }
}
