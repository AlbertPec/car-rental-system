package org.example.repository.inmemory;

import org.example.model.Car;
import org.example.model.CarType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryCarRepositoryTest {

    private InMemoryCarRepository repository;
    private Car sedan;
    private Car suv;

    @BeforeEach
    void setUp() {
        repository = new InMemoryCarRepository();
        sedan = new Car(UUID.randomUUID(), CarType.SEDAN);
        suv = new Car(UUID.randomUUID(), CarType.SUV);
    }

    @Test
    void startsEmpty() {
        assertTrue(repository.findAll().isEmpty());
        assertTrue(repository.findByType(CarType.SEDAN).isEmpty());
        assertFalse(repository.findById(sedan.id()).isPresent());
    }

    @Test
    void savesAndFindsCarById() {
        assertEquals(sedan, repository.save(sedan));

        assertTrue(repository.findById(sedan.id()).isPresent());
        assertEquals(sedan, repository.findById(sedan.id()).orElseThrow());
    }

    @Test
    void findsAllSavedCars() {
        repository.save(sedan);
        repository.save(suv);

        assertEquals(Set.of(sedan, suv), new HashSet<>(repository.findAll()));
    }

    @Test
    void findsCarsByType() {
        Car secondSedan = new Car(UUID.randomUUID(), CarType.SEDAN);
        repository.save(sedan);
        repository.save(secondSedan);
        repository.save(suv);

        assertEquals(
                Set.of(sedan, secondSedan),
                new HashSet<>(repository.findByType(CarType.SEDAN))
        );
        assertEquals(Set.of(suv), new HashSet<>(repository.findByType(CarType.SUV)));
        assertTrue(repository.findByType(CarType.VAN).isEmpty());
    }

    @Test
    void rejectsNullCar() {
        assertThrows(NullPointerException.class, () -> repository.save(null));
        assertTrue(repository.findById(sedan.id()).isEmpty());
    }
}
