package hotelhub.exception;

import java.io.IOException;

public final class RoomLoadException extends IOException {
    public RoomLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}
