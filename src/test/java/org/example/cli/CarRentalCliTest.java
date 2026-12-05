package org.example.cli;

import org.example.model.Car;
import org.example.model.CarType;
import org.example.repository.inmemory.InMemoryCarRepository;
import org.example.repository.inmemory.InMemoryReservationRepository;
import org.example.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarRentalCliTest {

    private static final LocalDateTime FUTURE_START =
            LocalDateTime.parse("2026-12-10T10:00");

    private ByteArrayOutputStream output;
    private InMemoryCarRepository carRepository;
    private ReservationService service;

    @BeforeEach
    void setUp() {
        carRepository = new InMemoryCarRepository();
        carRepository.save(new Car(CarType.SEDAN));
        carRepository.save(new Car(CarType.SEDAN));
        carRepository.save(new Car(CarType.SUV));
        carRepository.save(new Car(CarType.VAN));

        service = new ReservationService(
                carRepository,
                new InMemoryReservationRepository(),
                Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC)
        );
        output = new ByteArrayOutputStream();
    }

    @Test
    void showsWelcomeMessageOnStart() {
        runCli("");

        assertTrue(consoleOutput().contains("CAR RENTAL SYSTEM"));
        assertTrue(consoleOutput().contains("Welcome! Type 'help' to see available commands."));
    }

    @ParameterizedTest
    @CsvSource({"exit", "quit"})
    void exitCommandsEndTheSession(String command) {
        runCli(command + "\n");

        assertTrue(consoleOutput().contains("Goodbye!"));
    }

    @Test
    void endOfInputTerminatesCleanly() {
        assertDoesNotThrow(() -> runCli("help\n"));

        assertTrue(consoleOutput().contains("Available commands:"));
        assertTrue(consoleOutput().contains("Goodbye!"));
    }

    @Test
    void blankLinesAreIgnored() {
        runCli("\n   \nexit\n");

        assertFalse(consoleOutput().contains("Unknown command"));
        assertTrue(consoleOutput().contains("Goodbye!"));
    }

    @Test
    void commandsAreCaseInsensitive() {
        runCli("RESERVE SUV 2026-12-10T10:00 1\nHelp\nexit\n");

        assertTrue(consoleOutput().contains("Reservation confirmed!"));
        assertTrue(consoleOutput().contains("Available commands:"));
        assertEquals(1, service.getReservations().size());
    }

    @Test
    void helpListsAllCommands() {
        runCli("help\nexit\n");
        String text = consoleOutput();

        assertTrue(text.contains("help"));
        assertTrue(text.contains("cars"));
        assertTrue(text.contains("available <type> <date-time> <days>"));
        assertTrue(text.contains("reserve <type> <date-time> <days>"));
        assertTrue(text.contains("reservations"));
        assertTrue(text.contains("exit"));
    }

    @Test
    void unknownCommandEchoesInputAndPointsToHelp() {
        runCli("nonsense\nexit\n");

        assertTrue(consoleOutput().contains(
                "Unknown command 'nonsense'. Type 'help' to see available commands."
        ));
    }

    @Test
    void carsShowsTheCountForEachType() {
        runCli("cars\nexit\n");
        String text = consoleOutput();

        assertTrue(text.contains(String.format("  %-6s %d", "SEDAN", 2)));
        assertTrue(text.contains(String.format("  %-6s %d", "SUV", 1)));
        assertTrue(text.contains(String.format("  %-6s %d", "VAN", 1)));
    }

    @Test
    void reserveConfirmsBookingAndPersistsReservation() {
        runCli("reserve sedan 2026-12-10T10:00 2\nexit\n");
        String text = consoleOutput();

        assertTrue(text.contains("Reservation confirmed!"));
        assertTrue(text.contains("Car ID:"));
        assertTrue(text.contains("Pick-up:        2026-12-10T10:00"));
        assertTrue(text.contains("Return by:      2026-12-12T10:00"));
        assertEquals(1, service.getReservations().size());
        assertEquals(FUTURE_START, service.getReservations().get(0).startDateTime());
    }

    @Test
    void unavailableCarsDoNotCreateAnotherReservation() {
        reserveSedansAt(FUTURE_START, 2, 2);

        runCli("reserve SEDAN 2026-12-10T10:00 2\nexit\n");

        assertTrue(consoleOutput().contains("Could not complete reservation"));
        assertEquals(2, service.getReservations().size());
    }

    @Test
    void commandLoopContinuesAfterReservationFailure() {
        reserveSedansAt(FUTURE_START, 2, 2);

        runCli("reserve SEDAN 2026-12-10T10:00 2\ncars\nexit\n");
        String text = consoleOutput();

        assertTrue(text.contains("Could not complete reservation"));
        assertTrue(text.contains(String.format("  %-6s %d", "SEDAN", 2)));
        assertEquals(2, service.getReservations().size());
    }

    @Test
    void availableShowsCountForTypeAndPeriod() {
        runCli("available SEDAN 2026-12-10T10:00 2\nexit\n");

        assertTrue(consoleOutput().contains(
                "2 SEDAN car(s) available from 2026-12-10T10:00 for 2 days."
        ));
    }

    @Test
    void availableCountDropsAfterReservationInSameSession() {
        runCli("""
                available SEDAN 2026-12-10T10:00 2
                reserve SEDAN 2026-12-10T10:00 2
                available SEDAN 2026-12-10T10:00 2
                exit
                """);
        String text = consoleOutput();

        assertTrue(text.contains(
                "2 SEDAN car(s) available from 2026-12-10T10:00 for 2 days."
        ));
        assertTrue(text.contains(
                "1 SEDAN car(s) available from 2026-12-10T10:00 for 2 days."
        ));
    }

    @Test
    void availableUsesSingularAndPluralDayWording() {
        runCli("""
                available SUV 2026-12-10T10:00 1
                available SUV 2026-12-10T10:00 2
                exit
                """);
        String text = consoleOutput();

        assertTrue(text.contains("for 1 day."));
        assertTrue(text.contains("for 2 days."));
    }

    @Test
    void reservationsListsBookingsAfterReservation() {
        runCli("""
                reserve SUV 2026-12-10T10:00 1
                reservations
                exit
                """);
        String text = consoleOutput();

        assertTrue(text.contains("Reservations (1):"));
        assertTrue(text.contains("ID:"));
        assertEquals(1, service.getReservations().size());
    }

    @Test
    void reservationsShowsEmptyMessageWhenNoneExist() {
        runCli("reservations\nexit\n");

        assertTrue(consoleOutput().contains("There are no reservations yet."));
    }

    @ParameterizedTest
    @CsvSource({
            "'reserve SUV', 'Usage: reserve <type> <date-time> <days>'",
            "'reserve TESLA 2026-12-10T10:00 1', 'TESLA'",
            "'reserve SUV 2026-13-01T10:00 1', 'is not a valid date-time'",
            "'reserve SUV tomorrow 1', 'is not a valid date-time'",
            "'reserve SUV 2026-12-10T10:00 abc', 'is not a valid number of days'",
            "'reserve SUV 2026-12-10T10:00 1.5', 'is not a valid number of days'",
            "'reserve SUV 2026-12-10T10:00 0', 'number of days must be at least 1'",
            "'reserve SUV 2026-12-10T10:00 -2', 'number of days must be at least 1'",
            "'reserve SUV 2026-11-30T10:00 1', 'Invalid input: Reservation cannot start in the past'"
    })
    void invalidReservationInputShowsErrorAndCreatesNoReservation(
            String command,
            String expectedMessage
    ) {
        runCli(command + "\nexit\n");

        assertTrue(consoleOutput().contains(expectedMessage));
        assertEquals(0, service.getReservations().size());
    }

    private void runCli(String input) {
        CarRentalCli cli = new CarRentalCli(
                service,
                new Scanner(input),
                new PrintStream(output, true, StandardCharsets.UTF_8)
        );

        cli.run();
    }

    private void reserveSedansAt(LocalDateTime start, int days, int count) {
        for (int i = 0; i < count; i++) {
            service.reserve(CarType.SEDAN, start, days);
        }
    }

    private String consoleOutput() {
        return output.toString(StandardCharsets.UTF_8);
    }
}
