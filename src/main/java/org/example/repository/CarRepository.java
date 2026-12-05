package org.example.repository;

import org.example.model.Car;
import org.example.model.CarType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CarRepository {
    Car save(Car car);

    List<Car> findAll();
    
    Optional<Car> findById(UUID id);

    List<Car> findByType(CarType type);
}
