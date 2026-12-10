package hotelhub.report;

import java.io.IOException;
import java.nio.file.Path;

public interface ReportExporter {
    void export(MonthlyReport report, Path path) throws IOException;
}
