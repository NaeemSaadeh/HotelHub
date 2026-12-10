package hotelhub.report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TextReportExporter implements ReportExporter {
    @Override
    public void export(MonthlyReport report, Path path) throws IOException {
        Files.writeString(path, report.asText());
    }
}
