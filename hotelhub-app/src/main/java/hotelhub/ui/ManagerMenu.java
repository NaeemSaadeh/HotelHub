package hotelhub.ui;

import hotelhub.payment.PaymentGateway;
import hotelhub.payment.PaymentService;
import hotelhub.pricing.PricingService;
import hotelhub.pricing.PricingStrategy;
import hotelhub.report.ReportExporter;
import hotelhub.report.ReportService;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Scanner;

public final class ManagerMenu {
    private final Scanner input;
    private final PrintStream output;
    private final PricingService pricing;
    private final PricingStrategy standard;
    private final PricingStrategy ramadan;
    private final PaymentService payments;
    private final PaymentGateway payFast;
    private final PaymentGateway globalPay;
    private final ReportService reports;
    private final ReportExporter exporter;

    public ManagerMenu(Scanner input, PrintStream output, PricingService pricing,
                       PricingStrategy standard, PricingStrategy ramadan,
                       PaymentService payments, PaymentGateway payFast, PaymentGateway globalPay,
                       ReportService reports, ReportExporter exporter) {
        this.input = Objects.requireNonNull(input);
        this.output = Objects.requireNonNull(output);
        this.pricing = Objects.requireNonNull(pricing);
        this.standard = Objects.requireNonNull(standard);
        this.ramadan = Objects.requireNonNull(ramadan);
        this.payments = Objects.requireNonNull(payments);
        this.payFast = Objects.requireNonNull(payFast);
        this.globalPay = Objects.requireNonNull(globalPay);
        this.reports = Objects.requireNonNull(reports);
        this.exporter = Objects.requireNonNull(exporter);
    }

    public void run() {
        while (true) {
            output.println("""
                    Manager
                    1. Standard pricing
                    2. Ramadan Offer
                    3. Use PayFast
                    4. Use GlobalPay
                    5. Display monthly report
                    6. Export monthly report
                    0. Back""");
            if (!input.hasNextLine()) {
                return;
            }
            switch (input.nextLine().strip()) {
                case "0" -> { return; }
                case "1" -> {
                    pricing.setStrategy(standard);
                    output.println("Standard pricing selected.");
                }
                case "2" -> {
                    pricing.setStrategy(ramadan);
                    output.println("Ramadan Offer selected.");
                }
                case "3" -> {
                    payments.setGateway(payFast);
                    output.println("PayFast selected.");
                }
                case "4" -> {
                    payments.setGateway(globalPay);
                    output.println("GlobalPay selected.");
                }
                case "5" -> report(false);
                case "6" -> report(true);
                default -> output.println("Choose one of the listed options.");
            }
        }
    }

    private void report(boolean export) {
        output.println("Month (YYYY-MM):");
        if (!input.hasNextLine()) {
            return;
        }
        try {
            YearMonth month = YearMonth.parse(input.nextLine().strip());
            if (!export) {
                output.print(reports.generate(month).asText());
                return;
            }

            output.println("Text file path:");
            if (input.hasNextLine()) {
                String path = input.nextLine().strip();
                if (path.isEmpty()) {
                    output.println("Enter a file path.");
                    return;
                }
                exporter.export(reports.generate(month), Path.of(path));
                output.println("Report exported.");
            }
        } catch (DateTimeParseException error) {
            output.println("Invalid month. Use YYYY-MM.");
        } catch (IOException | IllegalArgumentException error) {
            output.println("Could not export report: " + error.getMessage());
        }
    }
}
