package org.example.cli;

import org.example.exception.CarUnavailableException;
import org.example.model.Car;
import org.example.model.CarType;
import org.example.model.Reservation;
import org.example.service.ReservationService;

import java.io.PrintStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class CarRentalCli {

    private static final String PROMPT = "car-rental> ";
    private static final String USAGE_AVAILABLE = "available <type> <date-time> <days>";
    private static final String USAGE_RESERVE = "reserve <type> <date-time> <days>";

    private final ReservationService reservationService;
    private final Scanner scanner;
    private final PrintStream out;

    public CarRentalCli(
            ReservationService reservationService,
            Scanner scanner,
            PrintStream out
    ) {
        this.reservationService = reservationService;
        this.scanner = scanner;
        this.out = out;
    }

    public void run() {
        printWelcomeMessage();

        boolean running = true;

        while (running) {
            out.print(PROMPT);

            if (!scanner.hasNextLine()) {
                break;
            }

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            String[] args = input.split("\\s+");
            String command = args[0].toLowerCase();

            try {
                switch (command) {
                    case "help" -> printHelp();
                    case "cars" -> listCars();
                    case "available" -> showAvailableCars(args);
                    case "reserve" -> reserveCar(args);
                    case "reservations" -> listReservations();
                    case "exit", "quit" -> running = false;
                    default -> out.printf(
                            "Unknown command '%s'. Type 'help' to see available commands.%n",
                            args[0]
                    );
                }
            } catch (IllegalArgumentException e) {
                out.println("Invalid input: " + e.getMessage());
            } catch (CarUnavailableException e) {
                out.println("Could not complete reservation: " + e.getMessage());
            }
        }

        out.println("Goodbye!");
    }

    private void printWelcomeMessage() {
        out.println("================================");
        out.println("       CAR RENTAL SYSTEM");
        out.println("================================");
        out.println("Welcome! Type 'help' to see available commands.");
    }

    private void printHelp() {
        out.println("""

                Available commands:
                  help                                    Show this help message
                  cars                                    Show the number of cars in the fleet, by type
                  available <type> <date-time> <days>     Show how many cars of a type are free for a period
                  reserve <type> <date-time> <days>       Reserve a car of the given type
                  reservations                            List all reservations
                  exit                                    Quit the application

                Arguments:
                  <type>        SEDAN, SUV or VAN (case-insensitive)
                  <date-time>   Pick-up time, format yyyy-MM-ddTHH:mm
                  <days>        Rental length in whole days (1 or more)

                Example:
                  reserve suv 2026-12-10T10:00 3
                """);
    }

    private void listCars() {
        List<Car> cars = reservationService.getAllCars();

        out.println("Cars in the fleet:");
        for (CarType type : CarType.values()) {
            long count = cars.stream()
                    .filter(car -> car.type() == type)
                    .count();
            out.printf("  %-6s %d%n", type, count);
        }
    }

    private void showAvailableCars(String[] args) {
        requireArgumentCount(args, 4, USAGE_AVAILABLE);

        CarType type = parseCarType(args[1]);
        LocalDateTime start = parseDateTime(args[2]);
        int days = parseDays(args[3]);

        List<Car> cars = reservationService.getAvailableCars(type, start, days);

        out.printf(
                "%d %s car(s) available from %s for %d %s.%n",
                cars.size(), type, start, days, dayLabel(days)
        );
    }

    private void reserveCar(String[] args) {
        requireArgumentCount(args, 4, USAGE_RESERVE);

        CarType type = parseCarType(args[1]);
        LocalDateTime start = parseDateTime(args[2]);
        int days = parseDays(args[3]);

        Reservation reservation = reservationService.reserve(type, start, days);

        out.println("Reservation confirmed!");
        out.println("  Reservation ID: " + reservation.id());
        out.println("  Car ID:         " + reservation.carId());
        out.println("  Pick-up:        " + reservation.startDateTime());
        out.println("  Return by:      " + reservation.endDateTime());
    }

    private void listReservations() {
        List<Reservation> reservations = reservationService.getReservations();

        if (reservations.isEmpty()) {
            out.println("There are no reservations yet.");
            return;
        }

        out.println("Reservations (" + reservations.size() + "):");

        reservations.forEach(reservation -> out.printf(
                "  ID: %s | Car: %s | %s -> %s%n",
                reservation.id(),
                reservation.carId(),
                reservation.startDateTime(),
                reservation.endDateTime()
        ));
    }

    private void requireArgumentCount(String[] args, int expected, String usage) {
        if (args.length != expected) {
            throw new IllegalArgumentException(
                    "wrong number of arguments. Usage: " + usage
            );
        }
    }

    private CarType parseCarType(String value) {
        try {
            return CarType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "unknown car type '" + value + "'. Supported types: SEDAN, SUV, VAN."
            );
        }
    }

    private LocalDateTime parseDateTime(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "'" + value + "' is not a valid date-time. "
                            + "Expected format yyyy-MM-ddTHH:mm, e.g. 2026-12-10T10:00."
            );
        }
    }

    private int parseDays(String value) {
        int days;
        try {
            days = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "'" + value + "' is not a valid number of days. Use a whole number, e.g. 3."
            );
        }

        if (days <= 0) {
            throw new IllegalArgumentException(
                    "number of days must be at least 1."
            );
        }

        return days;
    }

    private String dayLabel(int days) {
        return days == 1 ? "day" : "days";
    }
}