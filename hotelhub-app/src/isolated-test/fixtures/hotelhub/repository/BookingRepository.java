package hotelhub.repository;

import hotelhub.model.Booking;
import java.util.List;

public interface BookingRepository {
    List<Booking> findAll();
}
