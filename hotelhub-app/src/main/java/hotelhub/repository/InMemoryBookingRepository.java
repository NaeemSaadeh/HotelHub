package hotelhub.repository;

import hotelhub.model.Booking;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryBookingRepository implements BookingRepository {

    private final Map<Integer, Booking> data = new LinkedHashMap<>();

    @Override
    public void save(Booking booking) {
        data.put(booking.getId(), booking);
    }

    @Override
    public Optional<Booking> findById(int id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public List<Booking> findAll() {
        return new ArrayList<>(data.values());
    }

    @Override
    public void remove(int id) {
        data.remove(id);
    }
}