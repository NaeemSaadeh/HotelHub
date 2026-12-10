package hotelhub.room;

import hotelhub.exception.RoomLoadException;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RoomLoader {
    private final Map<String, RoomFactory> factories;

    public RoomLoader(Map<String, RoomFactory> factories) {
        this.factories = Map.copyOf(factories);
    }

    public List<Room> load(Path path) throws IOException {
        Map<Integer, Room> rooms = new LinkedHashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            int lineNumber = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String row = line.strip();
                if (row.isEmpty() || row.startsWith("#")) {
                    continue;
                }
                try {
                    Room room = parse(row);
                    if (rooms.putIfAbsent(room.getNumber(), room) != null) {
                        throw new IllegalArgumentException("Duplicate room number " + room.getNumber());
                    }
                } catch (IllegalArgumentException error) {
                    throw new RoomLoadException(path + ":" + lineNumber + ": " + error.getMessage(), error);
                }
            }
        }
        return List.copyOf(rooms.values());
    }

    private Room parse(String row) {
        String[] fields = row.split(";", -1);
        if (fields.length < 2 || fields.length > 3) {
            throw new IllegalArgumentException("Expected TYPE;NUMBER[;STATUS]");
        }
        String type = fields[0].strip();
        RoomFactory factory = factories.get(type);
        if (factory == null) {
            throw new IllegalArgumentException("Unknown room type " + type);
        }
        int number = Integer.parseInt(fields[1].strip());
        RoomStatus status = fields.length == 3
                ? RoomStatus.valueOf(fields[2].strip())
                : RoomStatus.AVAILABLE;
        return factory.create(number, status);
    }
}
