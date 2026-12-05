package org.example.model;

import java.util.Objects;
import java.util.UUID;

public record Car(UUID id, CarType type) {

    public Car {
        Objects.requireNonNull(id, "Car ID cannot be null");
        Objects.requireNonNull(type, "Car type cannot be null");
    }

    public Car(CarType type) {
        this(UUID.randomUUID(), type);
    }
}