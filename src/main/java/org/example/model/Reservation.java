package org.example.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public record Reservation(
        UUID id,
        UUID carId,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime
) {

    public Reservation {
        Objects.requireNonNull(id, "Reservation ID cannot be null");
        Objects.requireNonNull(carId, "Car ID cannot be null");
        Objects.requireNonNull(startDateTime, "Start date cannot be null");
        Objects.requireNonNull(endDateTime, "End date cannot be null");

        if (!endDateTime.isAfter(startDateTime)) {
            throw new IllegalArgumentException(
                    "Reservation end must be after start"
            );
        }
    }

    public Reservation(UUID carId, LocalDateTime startDateTime, LocalDateTime endDateTime) {
        this(UUID.randomUUID(), carId, startDateTime, endDateTime);
    }

    public boolean overlapsWith(LocalDateTime start, LocalDateTime end) {
        return startDateTime.isBefore(end)
                && start.isBefore(endDateTime);
    }
}
