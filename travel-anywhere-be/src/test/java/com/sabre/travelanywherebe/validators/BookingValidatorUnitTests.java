package com.sabre.travelanywherebe.validators;

import com.sabre.academy.booking.model.Booking;
import com.sabre.academy.booking.model.CreateBookingRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for backend booking validators (4 tests, one behavior per test).
 */
class BookingValidatorUnitTests {

    @Test
    void futureDateValidatorAcceptsOnlyStrictlyFutureDates() {
        FutureDateValidator validator = new FutureDateValidator();

        assertTrue(validator.isValid(LocalDate.now().plusDays(1).toString()), "Future date should be valid");
        assertFalse(validator.isValid(LocalDate.now().toString()), "Today should be rejected");
        assertFalse(validator.isValid(LocalDate.now().minusDays(1).toString()), "Past date should be rejected");
        assertFalse(validator.isValid("not-a-date"), "Malformed date should be rejected");
    }

    @Test
    void endDateAfterStartDateValidatorRequiresEndDateStrictlyAfterStartDate() {
        EndDateAfterStartDateValidator validator = new EndDateAfterStartDateValidator();
        LocalDate start = LocalDate.now().plusDays(5);

        assertTrue(validator.isValid(start.toString(), start.plusDays(1).toString()), "End date after start date should be valid");
        assertFalse(validator.isValid(start.toString(), start.toString()), "End date equal to start date should be rejected");
        assertFalse(validator.isValid(start.toString(), start.minusDays(1).toString()), "End date before start date should be rejected");
    }

    @Test
    void bookingValidatorThrowsConflictWhenDatesOverlapForSameEmail() {
        LocalDate start = LocalDate.now().plusDays(10);
        LocalDate end = LocalDate.now().plusDays(15);

        Booking existing = buildBooking("existing-1", "unit@test.com", start, end);
        CreateBookingRequest overlappingRequest = buildRequest("unit@test.com", start.plusDays(2), end.plusDays(2));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> BookingValidator.validateCreateBookingRequest(overlappingRequest, List.of(existing)),
                "Overlapping booking for the same email should throw ResponseStatusException");
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode(), "Expected 409 Conflict status");
    }


//    Zwraca błąd BUG-BE-02
    @Test
    void bookingValidatorThrowsConflictForCaseInsensitiveEmail() {
        LocalDate start = LocalDate.now().plusDays(20);
        LocalDate end = LocalDate.now().plusDays(25);

        Booking existing = buildBooking("existing-2", "unit@test.com", start, end);
        CreateBookingRequest upperEmailRequest = buildRequest("UNIT@TEST.COM", start, end);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> BookingValidator.validateCreateBookingRequest(upperEmailRequest, List.of(existing)),
                "Overlapping booking with different email casing should throw 409 Conflict");
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode(), "Expected 409 Conflict status");
    }

    private static Booking buildBooking(String id, String email, LocalDate start, LocalDate end) {
        return new Booking()
                .id(id)
                .hotelId("100126882")
                .hotelName("Studio Krakow Lea by Renters")
                .firstName("Sabre")
                .lastName("Academy")
                .birthDate(LocalDate.of(1995, 6, 10))
                .email(email)
                .startDate(start)
                .endDate(end)
                .numberOfGuests(2);
    }

    private static CreateBookingRequest buildRequest(String email, LocalDate start, LocalDate end) {
        return new CreateBookingRequest(
                "100126882",
                "Studio Krakow Lea by Renters",
                "Sabre",
                "Academy",
                LocalDate.of(1995, 6, 10),
                email,
                start,
                end,
                2
        );
    }
}
