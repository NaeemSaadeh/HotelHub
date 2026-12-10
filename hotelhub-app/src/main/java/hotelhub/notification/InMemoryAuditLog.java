package hotelhub.notification;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class InMemoryAuditLog implements AuditLog {
    private final List<String> entries = new ArrayList<>();
    private final Clock clock;

    public InMemoryAuditLog(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void record(String message) {
        Objects.requireNonNull(message, "message");
        if (message.isBlank()) {
            throw new IllegalArgumentException("Audit message cannot be empty");
        }
        entries.add(Instant.now(clock) + " | " + message);
    }

    public List<String> getEntries() {
        return List.copyOf(entries);
    }
}
