package hotelhub;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class AcceptanceScenariosTest {
    @Test
    void allTwentyFourScenariosUseRealServicesAndShowExpectedAndActualResults() {
        Path rooms = Path.of("rooms.txt");
        if (!Files.exists(rooms)) {
            rooms = Path.of("..", "rooms.txt");
        }
        Path config = rooms;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        AcceptanceScenarios runner = new AcceptanceScenarios((clock, notifications) -> {
            try {
                return Main.createContext(config, clock, notifications);
            } catch (java.io.IOException error) {
                throw new UncheckedIOException(error);
            }
        }, new PrintStream(output));
        assertEquals(24, runner.run(), output.toString());
        assertEquals(24, output.toString().lines().filter(line -> line.contains(" | expected:")).count());
        assertTrue(output.toString().contains("Acceptance scenarios: 24/24 passed"));
    }
}
