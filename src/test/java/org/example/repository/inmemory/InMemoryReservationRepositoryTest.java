package org.example.repository.inmemory;

import org.example.model.Reservation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryReservationRepositoryTest {

    private static final UUID FIRST_CAR_ID = UUID.randomUUID();
    private static final UUID SECOND_CAR_ID = UUID.randomUUID();

    private InMemoryReservationRepository repository;
    private Reservation firstReservation;
    private Reservation secondReservation;
    private Reservation otherCarReservation;

    @BeforeEach
    void setUp() {
        repository = new InMemoryReservationRepository();
        firstReservation = reservation(FIRST_CAR_ID, "2026-12-10T10:00");
        secondReservation = reservation(FIRST_CAR_ID, "2026-12-12T10:00");
        otherCarReservation = reservation(SECOND_CAR_ID, "2026-12-10T10:00");
    }

    @Test
    void startsEmpty() {
        assertTrue(repository.findAll().isEmpty());
        assertTrue(repository.findByCarId(FIRST_CAR_ID).isEmpty());
        assertFalse(repository.findById(firstReservation.id()).isPresent());
    }

    @Test
    void savesAndFindsReservationById() {
        assertEquals(firstReservation, repository.save(firstReservation));

        assertEquals(
                firstReservation,
                repository.findById(firstReservation.id()).orElseThrow()
        );
    }

    @Test
    void findsAllSavedReservations() {
        repository.save(firstReservation);
        repository.save(secondReservation);
        repository.save(otherCarReservation);

        assertEquals(
                Set.of(firstReservation, secondReservation, otherCarReservation),
                new HashSet<>(repository.findAll())
        );
    }

    @Test
    void findsReservationsByCarId() {
        repository.save(firstReservation);
        repository.save(secondReservation);
        repository.save(otherCarReservation);

        assertEquals(
                Set.of(firstReservation, secondReservation),
                new HashSet<>(repository.findByCarId(FIRST_CAR_ID))
        );
        assertEquals(
                Set.of(otherCarReservation),
                new HashSet<>(repository.findByCarId(SECOND_CAR_ID))
        );
        assertTrue(repository.findByCarId(UUID.randomUUID()).isEmpty());
    }

    @Test
    void deletesReservationById() {
        repository.save(firstReservation);
        repository.save(secondReservation);

        repository.deleteById(firstReservation.id());

        assertFalse(repository.findById(firstReservation.id()).isPresent());
        assertEquals(Set.of(secondReservation), new HashSet<>(repository.findAll()));
    }

    @Test
    void rejectsNullValues() {
        assertThrows(NullPointerException.class, () -> repository.save(null));
        assertThrows(NullPointerException.class, () -> repository.findById(null));
        assertThrows(NullPointerException.class, () -> repository.findByCarId(null));
        assertThrows(NullPointerException.class, () -> repository.deleteById(null));
    }

    private Reservation reservation(UUID carId, String startDateTime) {
        LocalDateTime start = LocalDateTime.parse(startDateTime);
        return new Reservation(carId, start, start.plusDays(1));
    }
}
