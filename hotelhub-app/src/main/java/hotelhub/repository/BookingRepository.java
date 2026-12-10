package hotelhub.repository;

import hotelhub.model.Booking;
import java.util.List;
import java.util.Optional;

public interface BookingRepository {

    void save(Booking booking);

    Optional<Booking> findById(int id);

    List<Booking> findAll();

    void remove(int id);
}
