package org.example.repository;

import org.example.model.Reservation;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository {
    Reservation save(Reservation reservation);

    Optional<Reservation> findById(UUID id);

    List<Reservation> findByCarId(UUID carId);

    List<Reservation> findAll();

    void deleteById(UUID id);
}
