package org.example.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CarTest {

    @Test
    void canonicalConstructorPreservesIdAndType() {
        UUID id = UUID.randomUUID();

        Car car = new Car(id, CarType.SUV);

        assertEquals(id, car.id());
        assertEquals(CarType.SUV, car.type());
    }

    @Test
    void typeConstructorGeneratesId() {
        Car car = new Car(CarType.VAN);

        assertNotNull(car.id());
        assertEquals(CarType.VAN, car.type());
    }

    @Test
    void rejectsNullId() {
        assertThrows(NullPointerException.class, () -> new Car(null, CarType.SEDAN));
    }

    @Test
    void rejectsNullType() {
        assertThrows(NullPointerException.class, () -> new Car(UUID.randomUUID(), null));
    }
}
