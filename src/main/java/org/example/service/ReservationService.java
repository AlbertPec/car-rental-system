package org.example.service;

import org.example.exception.CarUnavailableException;
import org.example.model.Car;
import org.example.model.CarType;
import org.example.model.Reservation;
import org.example.repository.CarRepository;
import org.example.repository.ReservationRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class ReservationService {

    private final CarRepository carRepository;
    private final ReservationRepository reservationRepository;
    private final Clock clock;

    public ReservationService(
            CarRepository carRepository,
            ReservationRepository reservationRepository,
            Clock clock
    ) {
        this.carRepository = Objects.requireNonNull(carRepository);
        this.reservationRepository = Objects.requireNonNull(reservationRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    public Reservation reserve(
            CarType carType,
            LocalDateTime startDateTime,
            int numberOfDays
    ) {
        validateReservationRequest(carType, startDateTime, numberOfDays);

        LocalDateTime endDateTime = startDateTime.plusDays(numberOfDays);

        List<Car> cars = carRepository.findByType(carType);

        for (Car car : cars) {
            if (isCarAvailable(car, startDateTime, endDateTime)) {
                Reservation reservation = new Reservation(
                        car.id(),
                        startDateTime,
                        endDateTime
                );

                return reservationRepository.save(reservation);
            }
        }

        throw new CarUnavailableException(
                "No available cars of type: " + carType
        );
    }

    private boolean isCarAvailable(
            Car car,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime
    ) {
        return reservationRepository.findByCarId(car.id())
                .stream()
                .noneMatch(reservation ->
                        reservation.overlapsWith(startDateTime, endDateTime)
                );
    }

    private void validateReservationRequest(
            CarType carType,
            LocalDateTime startDateTime,
            int numberOfDays
    ) {
        Objects.requireNonNull(carType, "Car type cannot be null");
        Objects.requireNonNull(startDateTime, "Start date cannot be null");

        if (numberOfDays <= 0) {
            throw new IllegalArgumentException(
                    "Number of days must be positive"
            );
        }

        if (startDateTime.isBefore(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException(
                    "Reservation cannot start in the past"
            );
        }
    }

    public List<Car> getAllCars() {
        return carRepository.findAll();
    }

    public List<Car> getAvailableCars(
            CarType carType,
            LocalDateTime startDateTime,
            int numberOfDays
    ) {
        validateReservationRequest(carType, startDateTime, numberOfDays);

        LocalDateTime endDateTime = startDateTime.plusDays(numberOfDays);
        return carRepository.findByType(carType).stream()
                .filter(car -> isCarAvailable(
                        car,
                        startDateTime,
                        endDateTime
                ))
                .toList();
    }

    public List<Reservation> getReservations() {
        return reservationRepository.findAll();
    }
}