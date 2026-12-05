package org.example;

import org.example.cli.CarRentalCli;
import org.example.repository.inmemory.InMemoryCarRepository;
import org.example.repository.inmemory.InMemoryReservationRepository;
import org.example.service.ReservationService;
import org.example.utils.CarDataInitializer;

import java.time.Clock;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        var carRepository = new InMemoryCarRepository();
        new CarDataInitializer(carRepository).initialize();
        var reservationRepository = new InMemoryReservationRepository();

        var reservationService = new ReservationService(
                carRepository,
                reservationRepository,
                Clock.systemDefaultZone()
        );

        try (var scanner = new Scanner(System.in)) {
            var controller = new CarRentalCli(
                    reservationService,
                    scanner,
                    System.out
            );

            controller.run();
        }
    }
}