package org.example.repository.inmemory;

import org.example.model.Reservation;
import org.example.repository.ReservationRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Objects;

public class InMemoryReservationRepository implements ReservationRepository {
    private final Map<UUID, Reservation> reservations = new HashMap<>();

    @Override
    public Reservation save(Reservation reservation) {
        Objects.requireNonNull(reservation, "Reservation cannot be null");
        reservations.put(reservation.id(), reservation);
        return reservation;
    }

    @Override
    public Optional<Reservation> findById(UUID id) {
        Objects.requireNonNull(id, "Reservation ID cannot be null");
        return Optional.ofNullable(reservations.get(id));
    }

    @Override
    public List<Reservation> findByCarId(UUID carId) {
        Objects.requireNonNull(carId, "Car ID cannot be null");
        return reservations.values().stream()
                .filter(reservation -> reservation.carId().equals(carId))
                .toList();
    }

    @Override
    public List<Reservation> findAll() {
        return new ArrayList<>(reservations.values());
    }

    @Override
    public void deleteById(UUID id) {
        Objects.requireNonNull(id, "Reservation ID cannot be null");
        reservations.remove(id);
    }
}
