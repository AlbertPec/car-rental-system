package org.example.utils;

import org.example.model.CarType;
import org.example.repository.inmemory.InMemoryCarRepository;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CarDataInitializerTest {

    @Test
    void initializesConfiguredNumberOfCarsForEachType() {
        Map<CarType, Integer> expectedCounts = CarDataInitializer.INITIAL_CAR_COUNTS;
        var carRepository = new InMemoryCarRepository();

        new CarDataInitializer(carRepository).initialize();

        assertEquals(expectedCounts.values().stream().mapToInt(Integer::intValue).sum(),
                carRepository.findAll().size());
        for (Map.Entry<CarType, Integer> entry : expectedCounts.entrySet()) {
            assertEquals(entry.getValue(), carRepository.findByType(entry.getKey()).size());
        }
    }
}
