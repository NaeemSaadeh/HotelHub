package hotelhub.room;

import hotelhub.model.Room;
import hotelhub.model.DoubleRoom;

public final class DoubleRoomFactory extends RoomFactory {
    @Override
    protected Room makeRoom(int number) {
        return new DoubleRoom(number);
    }
}
