package hotelhub.room;

import hotelhub.exception.RoomLoadException;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;
import hotelhub.model.SingleRoom;
import hotelhub.repository.InMemoryRoomRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RoomsTest {
    @TempDir Path folder;
    private final RoomLoader loader = new RoomLoader(Map.of(
            "SINGLE", new SingleRoomFactory(), "DOUBLE", new DoubleRoomFactory(), "SUITE", new SuiteRoomFactory()));

    @Test
    void loadsStarterRoomsAndMaintenanceStatus() throws Exception {
        Path starter = Path.of("rooms.txt");
        List<Room> rooms = loader.load(Files.exists(starter) ? starter : Path.of("../rooms.txt"));
        assertEquals(8, rooms.size());
        Room suite = rooms.get(7);
        assertEquals(302, suite.getNumber());
        assertEquals(RoomStatus.MAINTENANCE, suite.getStatus());
        assertEquals(new BigDecimal("385"), suite.charges(2));
        assertEquals(new BigDecimal("180"), rooms.get(3).charges(2));
        assertEquals(new BigDecimal("100"), rooms.get(0).charges(2));
        assertEquals(RoomStatus.AVAILABLE, rooms.get(0).getStatus());
        assertThrows(UnsupportedOperationException.class, rooms::clear);
    }

    @Test
    void storesRoomsAndReflectsTheirStatusChanges() {
        var repository = new InMemoryRoomRepository();
        Room room = new SingleRoom(101);
        assertTrue(repository.findById(101).isEmpty());
        repository.save(room);
        for (RoomStatus status : RoomStatus.values()) {
            room.setStatus(status);
            assertEquals(status, repository.findById(101).orElseThrow().getStatus());
        }
        assertThrows(UnsupportedOperationException.class, () -> repository.findAll().clear());
        assertThrows(NullPointerException.class, () -> room.setStatus(null));
        assertThrows(IllegalArgumentException.class, () -> room.charges(0));
        assertThrows(IllegalArgumentException.class, () -> new SingleRoom(-1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"INVALID;102", "SINGLE;101", "SINGLE;0", "SINGLE;abc",
            "SINGLE;102;", "SINGLE;102;BAD", "SUITE", "SUITE;302;AVAILABLE;EXTRA"})
    void reportsMalformedRowsWithLineNumber(String invalidRow) throws Exception {
        Path path = Files.writeString(folder.resolve("rooms.txt"), "# rooms\nSINGLE;101\n" + invalidRow);
        RoomLoadException error = assertThrows(RoomLoadException.class, () -> loader.load(path));
        assertTrue(error.getMessage().startsWith(path + ":3:"));
    }
}
