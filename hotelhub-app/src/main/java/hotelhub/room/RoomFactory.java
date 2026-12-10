package hotelhub.room;

import hotelhub.model.Room;
import hotelhub.model.RoomStatus;

public abstract class RoomFactory {
    public final Room create(int number, RoomStatus status) {
        Room room = makeRoom(number);
        room.setStatus(status);
        return room;
    }

    protected abstract Room makeRoom(int number);
}
