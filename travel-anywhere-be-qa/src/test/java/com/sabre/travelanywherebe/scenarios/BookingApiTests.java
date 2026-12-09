package com.sabre.travelanywherebe.scenarios;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.time.LocalDate;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

public class BookingApiTests {

//    @Test
    public void testCreateBookingHappyPath() {
        String requestBody = "{\n" +
                             "  \"hotelId\": \"100126882\",\n" +
                             "  \"hotelName\": \"Studio Krakow Lea by Renters\",\n" +
                             "  \"firstName\": \"Sabre\",\n" +
                             "  \"lastName\": \"Academy\",\n" +
                             "  \"birthDate\": \"2025-06-10\",\n" +
                             "  \"email\": \"academy@sabre.com\",\n" +
                             "  \"startDate\": \"2026-12-16\",\n" +
                             "  \"endDate\": \"2026-12-26\",\n" +
                             "  \"numberOfGuests\": 2\n" +
                             "}";
        Response response = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .post("http://localhost:8080/booking");
        assertEquals(200, response.getStatusCode());
        assertTrue(response.getBody().asString().contains("Booking created successfully"));
    }

//    @Test
    public void testGetBookings() {
        Response response = RestAssured.get("http://localhost:8080/booking");
        assertEquals(200, response.getStatusCode());
    }

    @Test
    public void testCreateBookingWithPastStartDateReturnsBadRequest() {
        String requestBody = BookingTestHelper.buildValidBookingJson(
                BookingTestHelper.uniqueEmail(),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(3),
                2
        );

        Response response = BookingTestHelper.postBooking(requestBody);
        assertEquals(response.getStatusCode(), 400, "Past startDate should be rejected with 400 Bad Request");
    }

//    Zwraca błąd BUG-BE-01
    @Test
    public void testCreateBookingWithFutureBirthDateShouldBeRejected() {
        String requestBody = BookingTestHelper.buildBookingJson(
                "100126882",
                "Studio Krakow Lea by Renters",
                "Sabre",
                "Academy",
                LocalDate.now().plusYears(1).toString(),
                BookingTestHelper.uniqueEmail(),
                LocalDate.now().plusDays(3).toString(),
                LocalDate.now().plusDays(5).toString(),
                2
        );

        Response response = BookingTestHelper.postBooking(requestBody);
        assertEquals(response.getStatusCode(), 400, "Future birthDate should be rejected with 400 Bad Request");
    }

    @Test
    public void testCreateBookingWithEndDateBeforeStartDateReturnsBadRequest() {
        String requestBody = BookingTestHelper.buildValidBookingJson(
                BookingTestHelper.uniqueEmail(),
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(5),
                2
        );

        Response response = BookingTestHelper.postBooking(requestBody);
        assertEquals(response.getStatusCode(), 400, "endDate before startDate should be rejected with 400 Bad Request");
    }

    @Test
    public void testCreateBookingWithExcessiveGuestsReturnsBadRequest() {
        String requestBody = BookingTestHelper.buildValidBookingJson(
                BookingTestHelper.uniqueEmail(),
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8),
                11
        );

        Response response = BookingTestHelper.postBooking(requestBody);
        assertEquals(response.getStatusCode(), 400, "numberOfGuests > 10 should be rejected with 400 Bad Request");
    }
}
