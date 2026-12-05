package org.example.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationTest {

    private static final UUID RESERVATION_ID = UUID.randomUUID();
    private static final UUID CAR_ID = UUID.randomUUID();
    private static final LocalDateTime START = LocalDateTime.parse("2026-12-10T10:00");
    private static final LocalDateTime END = LocalDateTime.parse("2026-12-10T12:00");

    @Test
    void canonicalConstructorPreservesAllValues() {
        Reservation reservation = new Reservation(RESERVATION_ID, CAR_ID, START, END);

        assertEquals(RESERVATION_ID, reservation.id());
        assertEquals(CAR_ID, reservation.carId());
        assertEquals(START, reservation.startDateTime());
        assertEquals(END, reservation.endDateTime());
    }

    @Test
    void convenienceConstructorGeneratesId() {
        Reservation reservation = new Reservation(CAR_ID, START, END);

        assertNotNull(reservation.id());
        assertEquals(CAR_ID, reservation.carId());
        assertEquals(START, reservation.startDateTime());
        assertEquals(END, reservation.endDateTime());
    }

    @Test
    void rejectsNullId() {
        assertThrows(
                NullPointerException.class,
                () -> new Reservation(null, CAR_ID, START, END)
        );
    }

    @Test
    void rejectsNullCarId() {
        assertThrows(
                NullPointerException.class,
                () -> new Reservation(RESERVATION_ID, null, START, END)
        );
    }

    @Test
    void rejectsNullStartDateTime() {
        assertThrows(
                NullPointerException.class,
                () -> new Reservation(RESERVATION_ID, CAR_ID, null, END)
        );
    }

    @Test
    void rejectsNullEndDateTime() {
        assertThrows(
                NullPointerException.class,
                () -> new Reservation(RESERVATION_ID, CAR_ID, START, null)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsEndDateTimeThatIsNotAfterStart(int durationMinutes) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Reservation(
                        RESERVATION_ID,
                        CAR_ID,
                        START,
                        START.plusMinutes(durationMinutes)
                )
        );
    }

    @ParameterizedTest
    @CsvSource({
            "2026-12-10T10:00, 2026-12-10T12:00, true",
            "2026-12-10T09:00, 2026-12-10T11:00, true",
            "2026-12-10T11:00, 2026-12-10T13:00, true",
            "2026-12-10T09:00, 2026-12-10T13:00, true",
            "2026-12-10T08:00, 2026-12-10T10:00, false",
            "2026-12-10T12:00, 2026-12-10T13:00, false",
            "2026-12-10T08:00, 2026-12-10T09:00, false",
            "2026-12-10T13:00, 2026-12-10T14:00, false"
    })
    void detectsOverlappingIntervals(
            String requestedStart,
            String requestedEnd,
            boolean expectedOverlap
    ) {
        Reservation reservation = new Reservation(RESERVATION_ID, CAR_ID, START, END);

        assertEquals(
                expectedOverlap,
                reservation.overlapsWith(
                        LocalDateTime.parse(requestedStart),
                        LocalDateTime.parse(requestedEnd)
                )
        );
    }
}
