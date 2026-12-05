package org.example.utils;

import org.example.model.Car;
import org.example.model.CarType;
import org.example.repository.CarRepository;

import java.util.Map;
import java.util.Objects;

public class CarDataInitializer {
    public static final Map<CarType, Integer> INITIAL_CAR_COUNTS = Map.of(
            CarType.SEDAN, 5,
            CarType.SUV, 2,
            CarType.VAN, 3
    );

    private final CarRepository carRepository;

    public CarDataInitializer(CarRepository carRepository) {
        this.carRepository = Objects.requireNonNull(carRepository, "Car repository cannot be null");
    }

    public void initialize() {
        for (Map.Entry<CarType, Integer> entry : INITIAL_CAR_COUNTS.entrySet()) {
            for (int i = 0; i < entry.getValue(); i++) {
                carRepository.save(new Car(entry.getKey()));
            }
        }
    }
}
