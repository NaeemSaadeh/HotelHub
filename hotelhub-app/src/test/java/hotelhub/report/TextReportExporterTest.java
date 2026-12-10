package hotelhub.report;

import hotelhub.model.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class TextReportExporterTest {
    @TempDir Path folder;

    @Test
    void writesTheSameTextShownInConsoleIncludingNegativeRevenue() throws Exception {
        MonthlyReport report = new MonthlyReport(YearMonth.of(2028, 2), 2, 29,
                new BigDecimal("0.0690"), new Money(new BigDecimal("-87")));
        Path path = folder.resolve("report.txt");
        new TextReportExporter().export(report, path);
        assertEquals(report.asText(), Files.readString(path));
        assertTrue(report.asText().contains("Occupancy: 6.90%"));
        assertTrue(report.asText().contains("Revenue: -87.00"));
    }
}
