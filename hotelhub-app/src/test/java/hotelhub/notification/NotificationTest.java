package hotelhub.notification;

import hotelhub.model.Email;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class NotificationTest {
    @org.junit.jupiter.api.Test
    void runChecks() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        ByteArrayOutputStream emailOutput = new ByteArrayOutputStream();
        ByteArrayOutputStream smsOutput = new ByteArrayOutputStream();
        EmailListener email = new EmailListener(new PrintStream(emailOutput, true, StandardCharsets.UTF_8));
        SmsListener sms = new SmsListener(new PrintStream(smsOutput, true, StandardCharsets.UTF_8));
        Clock clock = Clock.fixed(Instant.parse("2026-03-10T09:00:00Z"), ZoneOffset.UTC);
        InMemoryAuditLog audit = new InMemoryAuditLog(clock);
        InMemoryBookingEventPublisher publisher = new InMemoryBookingEventPublisher();
        publisher.subscribe(email);
        publisher.subscribe(sms);
        publisher.subscribe(new AuditLogListener(audit));
        publisher.subscribe(email);

        for (BookingEventType type : BookingEventType.values()) {
            publisher.publish(new BookingEvent(1, 201, type,
                    new Email("guest@example.com"), Optional.of(" 0599000000 ")));
        }

        String emails = emailOutput.toString(StandardCharsets.UTF_8);
        String messages = smsOutput.toString(StandardCharsets.UTF_8);
        int eventCount = BookingEventType.values().length;
        check(emails.lines().count() == eventCount, "One email per event despite duplicate subscription");
        check(messages.lines().count() == eventCount, "One SMS per event with phone");
        check(audit.getEntries().size() == eventCount, "All event types recorded");
        for (BookingEventType type : BookingEventType.values()) {
            check(emails.contains("| " + type) && messages.contains("| " + type),
                    "Email and SMS include " + type);
        }
        check(emails.contains("guest@example.com") && emails.contains("Booking #1")
                && emails.contains("Room 201"), "Email has recipient and booking details");
        check(messages.contains("To: 0599000000 |"), "Phone whitespace removed");

        publisher.publish(new BookingEvent(2, 202, BookingEventType.CONFIRMED,
                new Email("no-phone@example.com"), Optional.empty()));
        check(emailOutput.toString(StandardCharsets.UTF_8).lines().count() == eventCount + 1,
                "L7 email sent without phone");
        check(smsOutput.toString(StandardCharsets.UTF_8).lines().count() == eventCount,
                "L7 no SMS without phone");
        publisher.publish(new BookingEvent(3, 203, BookingEventType.CREATED,
                new Email("blank-phone@example.com"), Optional.of("   ")));
        check(smsOutput.toString(StandardCharsets.UTF_8).lines().count() == eventCount,
                "Blank phone does not receive SMS");
        check(audit.getEntries().size() == eventCount + 2, "No-phone events still audited");
        check(audit.getEntries().get(0).startsWith("2026-03-10T09:00:00Z |"),
                "Audit timestamp uses injected Clock");

        Consumer<String> commandAudit = audit::record;
        commandAudit.accept("Execute: CheckOutCommand");
        commandAudit.accept("Undo: CheckOutCommand");
        commandAudit.accept("Redo: CheckOutCommand");
        List<String> entries = audit.getEntries();
        check(entries.get(entries.size() - 3).endsWith("Execute: CheckOutCommand")
                && entries.get(entries.size() - 2).endsWith("Undo: CheckOutCommand")
                && entries.get(entries.size() - 1).endsWith("Redo: CheckOutCommand"),
                "Audit supports CommandHistory callback");

        boolean protectedEntries = false;
        try {
            entries.clear();
        } catch (UnsupportedOperationException error) {
            protectedEntries = true;
        }
        check(protectedEntries, "Audit entries cannot be changed externally");
        audit.record("Another event");
        check(audit.getEntries().size() == entries.size() + 1, "Returned entries are a stable copy");
        new InMemoryBookingEventPublisher().publish(new BookingEvent(4, 204,
                BookingEventType.CREATED, new Email("guest@example.com"), Optional.empty()));
        System.out.println("PASS: all notification checks");
    }

    private static void check(boolean result, String label) {
        if (!result) {
            throw new AssertionError(label);
        }
        System.out.println("PASS: " + label);
    }
}
