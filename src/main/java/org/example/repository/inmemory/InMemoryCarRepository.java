package org.example.repository.inmemory;

import org.example.model.Car;
import org.example.model.CarType;
import org.example.repository.CarRepository;

import java.util.*;

public class InMemoryCarRepository implements CarRepository {
    private final Map<UUID, Car> cars = new HashMap<>();

    @Override
    public Car save(Car car) {
        Objects.requireNonNull(car, "Car cannot be null");
        cars.put(car.id(), car);
        return car;
    }

    @Override
    public List<Car> findAll() {
        return new ArrayList<>(cars.values());
    }

    @Override
    public Optional<Car> findById(UUID id) {
        return Optional.ofNullable(cars.get(id));
    }

    @Override
    public List<Car> findByType(CarType type) {
        return cars.values().stream()
                .filter(car -> car.type() == type)
                .toList(); 
    }
}
