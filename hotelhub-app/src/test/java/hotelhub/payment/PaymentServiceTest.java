package hotelhub.payment;

import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;
import hotelhub.exception.PaymentException;
import hotelhub.model.Booking;
import hotelhub.model.BookingBuilder;
import hotelhub.model.SingleRoom;
import hotelhub.model.Money;
import hotelhub.model.DateRange;
import hotelhub.model.Guest;
import hotelhub.model.Email;
import hotelhub.model.MembershipLevel;
import java.time.LocalDate;
import hotelhub.repository.InMemoryPaymentReceiptRepository;
import hotelhub.repository.PaymentReceiptRepository;
import hotelhub.repository.InMemoryRefundRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

public class PaymentServiceTest {
    @org.junit.jupiter.api.Test
    void runChecks() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        InMemoryPaymentReceiptRepository receipts = new InMemoryPaymentReceiptRepository();
        CountingPayFast client = new CountingPayFast();
        PaymentGateway payFast = new PayFastAdapter(client, "demo", "USD");
        PaymentGateway globalPay = new GlobalPayAdapter(new GlobalPayGateway(), "demo", "USD");
        Clock clock = Clock.fixed(Instant.parse("2026-03-01T00:00:00Z"), ZoneOffset.UTC);
        PaymentService service = new PaymentService(globalPay, receipts,
                new HotelRefundPolicy(), new InMemoryRefundRepository(), clock);

        Booking expensive = booking(1, "3784.50");
        check(!service.pay(expensive), "GlobalPay decline returns false");
        check(receipts.findByBookingId(1).isEmpty(), "Decline does not save a receipt");
        service.setGateway(payFast);
        check(service.pay(expensive), "Retry with PayFast succeeds");
        PaymentReceipt first = receipts.findByBookingId(1).orElseThrow();
        check(first.paidAmount().equals(expensive.getTotal()), "Paid amount is saved");
        check(first.gateway() == payFast, "Original gateway is saved");

        boolean duplicateRejected = false;
        try {
            service.pay(expensive);
        } catch (PaymentException error) {
            duplicateRejected = true;
        }
        check(duplicateRejected && client.chargeCalls == 1, "Duplicate pay never reaches SDK");

        service.setGateway(globalPay);
        check(service.pay(booking(2, "174.00")), "New payment uses GlobalPay");
        check(receipts.findByBookingId(2).orElseThrow().gateway() == globalPay,
                "New receipt has selected gateway");
        check(receipts.findByBookingId(1).orElseThrow() == first,
                "Provider switch preserves old receipt");

        boolean overwriteRejected = false;
        try {
            receipts.save(new PaymentReceipt(1, globalPay, Optional.of("other"), expensive.getTotal()));
        } catch (PaymentException error) {
            overwriteRejected = true;
        }
        check(overwriteRejected && receipts.findByBookingId(1).orElseThrow() == first,
                "Repository protects original receipt");

        check(!service.pay(booking(3, "0.00")), "Zero payment fails");
        check(receipts.findByBookingId(3).isEmpty(), "Zero payment has no receipt");

        PaymentReceiptRepository brokenStorage = new PaymentReceiptRepository() {
            @Override
            public void save(PaymentReceipt receipt) {
                throw new PaymentException("Storage unavailable");
            }

            @Override
            public Optional<PaymentReceipt> findByBookingId(int bookingId) {
                return Optional.empty();
            }
        };
        PaymentService brokenService = new PaymentService(payFast, brokenStorage,
                new HotelRefundPolicy(), new InMemoryRefundRepository(), clock);
        boolean storageErrorReported = false;
        try {
            brokenService.pay(booking(4, "174.00"));
        } catch (PaymentException error) {
            storageErrorReported = error.getMessage().equals("Storage unavailable");
        }
        check(storageErrorReported, "Storage failure is not disguised as a decline");
        System.out.println("PASS: all payment service checks");
    }

    private static Booking booking(int id, String total) {
        return new BookingBuilder()
                .guest(new Guest("Guest", new Email("guest@example.com"), null, MembershipLevel.REGULAR))
                .room(new SingleRoom(101))
                .dates(new DateRange(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 13)))
                .build(id, new Money(new BigDecimal(total)));
    }

    private static void check(boolean result, String label) {
        if (!result) {
            throw new AssertionError(label);
        }
        System.out.println("PASS: " + label);
    }

    private static class CountingPayFast extends PayFastClient {
        private int chargeCalls;

        @Override
        public int makeTxn(String key, long cents, String currency) {
            chargeCalls++;
            return super.makeTxn(key, cents, currency);
        }
    }
}
