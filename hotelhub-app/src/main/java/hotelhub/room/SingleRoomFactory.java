package hotelhub.room;

import hotelhub.model.Room;
import hotelhub.model.SingleRoom;

public final class SingleRoomFactory extends RoomFactory {
    @Override
    protected Room makeRoom(int number) {
        return new SingleRoom(number);
    }
}
