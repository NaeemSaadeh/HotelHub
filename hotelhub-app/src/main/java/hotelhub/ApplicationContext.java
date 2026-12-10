package hotelhub;

import hotelhub.command.CommandHistory;
import hotelhub.housekeeping.HousekeepingService;
import hotelhub.notification.InMemoryAuditLog;
import hotelhub.payment.PaymentGateway;
import hotelhub.payment.PaymentService;
import hotelhub.pricing.PricingService;
import hotelhub.report.ReportService;
import hotelhub.repository.BookingRepository;
import hotelhub.repository.RefundRepository;
import hotelhub.repository.RoomRepository;
import hotelhub.service.BookingService;

public record ApplicationContext(RoomRepository rooms, BookingRepository bookingRepository,
        RefundRepository refunds, BookingService bookings, PaymentService payments,
        PricingService pricing, ReportService reports, HousekeepingService housekeeping,
        InMemoryAuditLog audit, CommandHistory history, PaymentGateway payFast, PaymentGateway globalPay) {}
