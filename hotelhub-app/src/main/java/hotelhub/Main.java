package hotelhub;

import hotelhub.repository.InMemoryRoomRepository;
import hotelhub.repository.RoomRepository;
import hotelhub.room.DoubleRoomFactory;
import hotelhub.room.RoomLoader;
import hotelhub.room.SingleRoomFactory;
import hotelhub.room.SuiteRoomFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Path roomsFile = Path.of("rooms.txt");
        if (args.length > 0) {
            roomsFile = Path.of(args[0]);
        } else if (!Files.exists(roomsFile)) {
            roomsFile = Path.of("..", "rooms.txt");
        }

        RoomLoader loader = new RoomLoader(Map.of(
                "SINGLE", new SingleRoomFactory(),
                "DOUBLE", new DoubleRoomFactory(),
                "SUITE", new SuiteRoomFactory()));
        RoomRepository rooms = new InMemoryRoomRepository();
        try {
            loader.load(roomsFile).forEach(rooms::save);
            System.out.println("HotelHub loaded " + rooms.findAll().size() + " rooms.");
        } catch (IOException error) {
            System.err.println("Could not load rooms: " + error.getMessage());
        }
    }
}
