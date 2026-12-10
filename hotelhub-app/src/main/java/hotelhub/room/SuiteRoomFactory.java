package hotelhub.room;

import hotelhub.model.Room;
import hotelhub.model.SuiteRoom;

public final class SuiteRoomFactory extends RoomFactory {
    @Override
    protected Room makeRoom(int number) {
        return new SuiteRoom(number);
    }
}
