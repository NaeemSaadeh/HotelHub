package hotelhub.model;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class Room {
    private final int number;
    private RoomStatus status = RoomStatus.AVAILABLE;

    protected Room(int number) {
        if (number <= 0) {
            throw new IllegalArgumentException("Room number must be positive");
        }
        this.number = number;
    }

    public int getNumber() {
        return number;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = Objects.requireNonNull(status, "Room status is required");
    }

    public abstract BigDecimal charges(long nights);

    protected final BigDecimal nightlyCharges(BigDecimal rate, long nights) {
        if (nights <= 0) {
            throw new IllegalArgumentException("A stay must contain at least one night");
        }
        return rate.multiply(BigDecimal.valueOf(nights));
    }
}
