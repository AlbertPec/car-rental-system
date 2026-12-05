package org.example.service;

import org.example.exception.CarUnavailableException;
import org.example.model.Car;
import org.example.model.CarType;
import org.example.model.Reservation;
import org.example.repository.inmemory.InMemoryCarRepository;
import org.example.repository.inmemory.InMemoryReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 5, 9, 0);
    private static final LocalDateTime DEC_10 = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final Clock CLOCK = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");

    private ReservationService service;

    @BeforeEach
    void setUp() {
        service = createService(standardFleet());
    }

    @ParameterizedTest
    @EnumSource(CarType.class)
    void reservationUsesRequestedTypeAndIsPersisted(CarType type) {
        Reservation reservation = service.reserve(type, DEC_10, 3);

        assertEquals(DEC_10, reservation.startDateTime());
        assertEquals(DEC_10.plusDays(3), reservation.endDateTime());
        Car assignedCar = service.getAllCars().stream()
                .filter(car -> car.id().equals(reservation.carId()))
                .findFirst()
                .orElseThrow();
        assertEquals(type, assignedCar.type());
        assertTrue(service.getReservations().contains(reservation));
    }

    @ParameterizedTest(name = "{2}")
    @MethodSource("calendarBoundaryRentals")
    void multiDayRentalEndsAfterTheRequestedNumberOfCalendarDays(
            LocalDateTime start,
            int days,
            String boundary
    ) {
        ReservationService boundaryService = createService(
                    Clock.fixed(NOW.atZone(NEW_YORK).toInstant(), NEW_YORK),
                new Car(CarType.SUV)
        );

        Reservation reservation = boundaryService.reserve(CarType.SUV, start, days);

        assertEquals(start.plusDays(days), reservation.endDateTime(), boundary);
    }

    @Test
    void twoSedansCanBeReservedForTheSamePeriodButAThirdCannot() {
        Reservation first = service.reserve(CarType.SEDAN, DEC_10, 3);
        Reservation second = service.reserve(CarType.SEDAN, DEC_10, 3);

        assertFalse(first.carId().equals(second.carId()));
        assertEquals(2, service.getReservations().size());

        CarUnavailableException exception = assertThrows(
                CarUnavailableException.class,
                () -> service.reserve(CarType.SEDAN, DEC_10, 3)
        );

        assertTrue(exception.getMessage().contains("SEDAN"));
        assertEquals(2, service.getReservations().size());
    }

    @Test
    void exhaustingSuvsDoesNotPreventVanReservation() {
        service.reserve(CarType.SUV, DEC_10, 3);

        Reservation vanReservation = service.reserve(CarType.VAN, DEC_10, 3);

        Car assignedVan = service.getAllCars().stream()
                .filter(car -> car.id().equals(vanReservation.carId()))
                .findFirst()
                .orElseThrow();
        assertEquals(CarType.VAN, assignedVan.type());
    }

    @ParameterizedTest(name = "{2}")
    @MethodSource("overlappingReservations")
    void rejectsEveryOverlappingReservationShape(
            LocalDateTime candidateStart,
            int candidateDays,
            String overlapShape
    ) {
        ReservationService singleSuvService = createService(new Car(CarType.SUV));
        singleSuvService.reserve(CarType.SUV, DEC_10, 3);

        assertThrows(
                CarUnavailableException.class,
                () -> singleSuvService.reserve(CarType.SUV, candidateStart, candidateDays),
                overlapShape
        );
        assertEquals(1, singleSuvService.getReservations().size());
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("backToBackReservations")
    void acceptsBackToBackReservations(LocalDateTime nextStart, String boundary) {
        ReservationService singleSuvService = createService(new Car(CarType.SUV));
        Reservation existing = singleSuvService.reserve(CarType.SUV, DEC_10, 3);

        Reservation next = singleSuvService.reserve(CarType.SUV, nextStart, 1);

        assertEquals(existing.carId(), next.carId(), boundary);
    }

    @Test
    void acceptsNonOverlappingReservationFarInTheFuture() {
        ReservationService singleSuvService = createService(new Car(CarType.SUV));
        singleSuvService.reserve(CarType.SUV, DEC_10, 3);

        Reservation later = singleSuvService.reserve(
                CarType.SUV,
                LocalDateTime.of(2027, 1, 10, 10, 0),
                1
        );

        assertEquals(LocalDateTime.of(2027, 1, 10, 10, 0), later.startDateTime());
    }

    @Test
    void aRejectionForOnePeriodDoesNotPreventBookingLater() {
        ReservationService singleSuvService = createService(new Car(CarType.SUV));
        singleSuvService.reserve(CarType.SUV, DEC_10, 3);

        assertThrows(
                CarUnavailableException.class,
                () -> singleSuvService.reserve(CarType.SUV, DEC_10.plusDays(1), 1)
        );
        Reservation later = singleSuvService.reserve(
                CarType.SUV,
                DEC_10.plusDays(10),
                1
        );

        assertEquals(2, singleSuvService.getReservations().size());
        assertEquals(DEC_10.plusDays(10), later.startDateTime());
    }

    @Test
    void gapCanBeFilledOnTheSameCar() {
        ReservationService singleSuvService = createService(new Car(CarType.SUV));
        Reservation first = singleSuvService.reserve(CarType.SUV, DEC_10, 2);
        singleSuvService.reserve(CarType.SUV, DEC_10.plusDays(4), 2);

        Reservation gap = singleSuvService.reserve(CarType.SUV, DEC_10.plusDays(2), 2);

        assertEquals(first.carId(), gap.carId());
    }

    @Test
    void overlappingBookingFallsBackToASecondCar() {
        Reservation first = service.reserve(CarType.SEDAN, DEC_10, 3);

        Reservation second = service.reserve(CarType.SEDAN, DEC_10, 3);

        assertFalse(first.carId().equals(second.carId()));
    }

    @ParameterizedTest
    @MethodSource("invalidReservationRequests")
    void invalidReservationRequestsAreRejectedWithoutSaving(
            CarType type,
            LocalDateTime start,
            int days,
            Class<? extends Throwable> exceptionType
    ) {
        assertThrows(exceptionType, () -> service.reserve(type, start, days));

        assertTrue(service.getReservations().isEmpty());
    }

    @Test
    void reservationStartingExactlyNowIsAccepted() {
        Reservation reservation = service.reserve(CarType.SUV, NOW, 1);

        assertEquals(NOW, reservation.startDateTime());
        assertEquals(1, service.getReservations().size());
    }

    @Test
    void fixedClockIsUsedToDetermineWhetherAReservationIsInThePast() {
        LocalDateTime fixedNow = LocalDateTime.of(2099, 12, 5, 9, 0);
        ReservationService futureClockService = createService(
                Clock.fixed(fixedNow.toInstant(ZoneOffset.UTC), ZoneOffset.UTC),
                new Car(CarType.SUV)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> futureClockService.reserve(CarType.SUV, fixedNow.minusMinutes(1), 1)
        );
        assertTrue(futureClockService.getReservations().isEmpty());
    }

    @Test
    void getAvailableCarsReturnsAllCarsWhenThereAreNoReservations() {
        List<Car> available = service.getAvailableCars(CarType.SEDAN, DEC_10, 3);

        assertEquals(2, available.size());
        assertTrue(available.stream().allMatch(car -> car.type() == CarType.SEDAN));
    }

    @Test
    void overlappingReservationRemovesBookedCarFromAvailability() {
        Reservation reservation = service.reserve(CarType.SEDAN, DEC_10, 3);

        List<Car> available = service.getAvailableCars(CarType.SEDAN, DEC_10, 3);

        assertEquals(1, available.size());
        assertTrue(available.stream().noneMatch(car -> car.id().equals(reservation.carId())));
    }

    @Test
    void backToBackReservationDoesNotReduceAvailability() {
        service.reserve(CarType.SUV, DEC_10, 3);

        List<Car> available = service.getAvailableCars(
                CarType.SUV,
                DEC_10.plusDays(3),
                1
        );

        assertEquals(1, available.size());
    }

    @Test
    void reservationsDoNotAffectAvailabilityOfOtherTypes() {
        service.reserve(CarType.SUV, DEC_10, 3);

        assertEquals(2, service.getAvailableCars(CarType.SEDAN, DEC_10, 3).size());
        assertEquals(1, service.getAvailableCars(CarType.VAN, DEC_10, 3).size());
    }

    @ParameterizedTest
    @MethodSource("invalidReservationRequests")
    void getAvailableCarsAppliesReservationValidation(
            CarType type,
            LocalDateTime start,
            int days,
            Class<? extends Throwable> exceptionType
    ) {
        assertThrows(exceptionType, () -> service.getAvailableCars(type, start, days));

        assertTrue(service.getReservations().isEmpty());
    }

    @Test
    void getAvailableCarsDoesNotModifyState() {
        Set<Car> firstResult = Set.copyOf(service.getAvailableCars(CarType.SEDAN, DEC_10, 3));
        Set<Car> secondResult = Set.copyOf(service.getAvailableCars(CarType.SEDAN, DEC_10, 3));

        assertEquals(firstResult, secondResult);
        assertTrue(service.getReservations().isEmpty());
    }

    @Test
    void reserveFailsWhenAvailabilityIsEmpty() {
        service.reserve(CarType.SUV, DEC_10, 3);

        assertTrue(service.getAvailableCars(CarType.SUV, DEC_10, 3).isEmpty());
        assertThrows(
                CarUnavailableException.class,
                () -> service.reserve(CarType.SUV, DEC_10, 3)
        );
        assertEquals(1, service.getReservations().size());
    }

    @Test
    void getAllCarsReturnsTheEntireFleet() {
        List<Car> cars = service.getAllCars();

        assertEquals(4, cars.size());
        assertEquals(2, cars.stream().filter(car -> car.type() == CarType.SEDAN).count());
        assertEquals(1, cars.stream().filter(car -> car.type() == CarType.SUV).count());
        assertEquals(1, cars.stream().filter(car -> car.type() == CarType.VAN).count());
    }

    @Test
    void getReservationsReturnsAllBookings() {
        assertTrue(service.getReservations().isEmpty());

        Reservation sedan = service.reserve(CarType.SEDAN, DEC_10, 1);
        Reservation suv = service.reserve(CarType.SUV, DEC_10, 2);
        Reservation van = service.reserve(CarType.VAN, DEC_10, 3);

        assertEquals(Set.of(sedan, suv, van), Set.copyOf(service.getReservations()));
    }

    @Test
    void constructorRejectsNullCarRepository() {
        assertThrows(
                NullPointerException.class,
                () -> new ReservationService(
                        null,
                        new InMemoryReservationRepository(),
                        CLOCK
                )
        );
    }

    @Test
    void constructorRejectsNullReservationRepository() {
        assertThrows(
                NullPointerException.class,
                () -> new ReservationService(
                        new InMemoryCarRepository(),
                        null,
                        CLOCK
                )
        );
    }

    @Test
    void constructorRejectsNullClock() {
        assertThrows(
                NullPointerException.class,
                () -> new ReservationService(
                        new InMemoryCarRepository(),
                        new InMemoryReservationRepository(),
                        null
                )
        );
    }

    private static Stream<Arguments> calendarBoundaryRentals() {
        return Stream.of(
                Arguments.of(
                        LocalDateTime.of(2027, 1, 30, 10, 0),
                        3,
                        "month boundary"
                ),
                Arguments.of(
                        LocalDateTime.of(2026, 12, 31, 10, 0),
                        2,
                        "year boundary"
                ),
                Arguments.of(
                        LocalDateTime.of(2027, 3, 13, 12, 0),
                        2,
                        "daylight-saving transition (local calendar days)"
                )
        );
    }

    private static Stream<Arguments> overlappingReservations() {
        return Stream.of(
                Arguments.of(DEC_10, 3, "same period"),
                Arguments.of(DEC_10.plusDays(1), 3, "starts inside and ends after"),
                Arguments.of(DEC_10.minusDays(1), 2, "ends inside"),
                Arguments.of(DEC_10.minusDays(1), 5, "fully contains booked period"),
                Arguments.of(DEC_10.plusDays(1), 1, "fully inside booked period"),
                Arguments.of(
                        LocalDateTime.of(2026, 12, 13, 9, 59),
                        1,
                        "starts one minute before booked period ends"
                )
        );
    }

    private static Stream<Arguments> backToBackReservations() {
        return Stream.of(
                Arguments.of(DEC_10.plusDays(3), "starts at the existing end"),
                Arguments.of(DEC_10.minusDays(1), "ends at the existing start")
        );
    }

    private static Stream<Arguments> invalidReservationRequests() {
        return Stream.of(
                Arguments.of(null, DEC_10, 1, NullPointerException.class),
                Arguments.of(CarType.SUV, null, 1, NullPointerException.class),
                Arguments.of(CarType.SUV, DEC_10, 0, IllegalArgumentException.class),
                Arguments.of(CarType.SUV, DEC_10, -1, IllegalArgumentException.class),
                Arguments.of(
                        CarType.SUV,
                        NOW.minusMinutes(1),
                        1,
                        IllegalArgumentException.class
                )
        );
    }

    private static Car[] standardFleet() {
        return new Car[]{
                new Car(CarType.SEDAN),
                new Car(CarType.SEDAN),
                new Car(CarType.SUV),
                new Car(CarType.VAN)
        };
    }

    private static ReservationService createService(Car... cars) {
        return createService(CLOCK, cars);
    }

    private static ReservationService createService(Clock clock, Car... cars) {
        InMemoryCarRepository carRepository = new InMemoryCarRepository();
        for (Car car : cars) {
            carRepository.save(car);
        }

        return new ReservationService(
                carRepository,
                new InMemoryReservationRepository(),
                clock
        );
    }
}
