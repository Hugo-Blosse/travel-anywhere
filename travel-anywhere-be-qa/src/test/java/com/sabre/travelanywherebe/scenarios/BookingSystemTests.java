package com.sabre.travelanywherebe.scenarios;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

public class BookingSystemTests {

    @Test
    public void testCreateBookingAndVerifyPersistedInGetBookings() {
        String email = BookingTestHelper.uniqueEmail();
        LocalDate startDate = LocalDate.now().plusDays(30);
        LocalDate endDate = LocalDate.now().plusDays(35);

        String requestBody = BookingTestHelper.buildBookingJson(
                "100126882",
                "Studio Krakow Lea by Renters",
                "Anna",
                "Nowak",
                "1992-03-14",
                email,
                startDate.toString(),
                endDate.toString(),
                3
        );

        Response createResponse = BookingTestHelper.postBooking(requestBody);
        assertEquals(createResponse.getStatusCode(), 200, "POST /booking should return 200 OK");

        String createdId = extractBookingId(createResponse);
        assertNotNull(createdId, "Created booking ID should be present in POST response");

        Response getResponse = RestAssured.get(BookingTestHelper.BASE_URL);
        assertEquals(getResponse.getStatusCode(), 200, "GET /booking should return 200 OK");

        List<Map<String, Object>> bookings = getResponse.jsonPath().getList("$");
        Map<String, Object> matched = bookings.stream()
                .filter(b -> createdId.equals(b.get("id")))
                .findFirst()
                .orElse(null);

        assertNotNull(matched, "Created booking should be returned by GET /booking");
        assertEquals(matched.get("hotelId"), "100126882", "Persisted hotelId should match");
        assertEquals(matched.get("firstName"), "Anna", "Persisted firstName should match");
        assertEquals(matched.get("lastName"), "Nowak", "Persisted lastName should match");
        assertEquals(matched.get("email"), email, "Persisted email should match");
        assertEquals(matched.get("startDate"), startDate.toString(), "Persisted startDate should match");
        assertEquals(matched.get("endDate"), endDate.toString(), "Persisted endDate should match");
        assertEquals(matched.get("numberOfGuests"), 3, "Persisted numberOfGuests should match");
    }

    @Test
    public void testOverlappingBookingSameEmailReturnsConflict() {
        String email = BookingTestHelper.uniqueEmail();
        LocalDate start1 = LocalDate.now().plusDays(40);
        LocalDate end1 = LocalDate.now().plusDays(45);

        assertEquals(BookingTestHelper.postBooking(
                BookingTestHelper.buildValidBookingJson(email, start1, end1, 2)
        ).getStatusCode(), 200, "Initial booking should succeed");

        Response overlapping = BookingTestHelper.postBooking(
                BookingTestHelper.buildValidBookingJson(email, start1.plusDays(2), end1.plusDays(2), 2)
        );
        assertEquals(overlapping.getStatusCode(), 409, "Overlapping booking for same email should return 409 Conflict");
    }

    @Test
    public void testDifferentEmailsSameDatesBothSucceed() {
        String email1 = BookingTestHelper.uniqueEmail();
        String email2 = BookingTestHelper.uniqueEmail();
        LocalDate start = LocalDate.now().plusDays(60);
        LocalDate end = LocalDate.now().plusDays(65);

        assertEquals(BookingTestHelper.postBooking(
                BookingTestHelper.buildValidBookingJson(email1, start, end, 2)
        ).getStatusCode(), 200, "First user booking should succeed");

        assertEquals(BookingTestHelper.postBooking(
                BookingTestHelper.buildValidBookingJson(email2, start, end, 2)
        ).getStatusCode(), 200, "Second user booking for the same hotel and dates should succeed");

        Response getResponse = RestAssured.get(BookingTestHelper.BASE_URL);
        assertEquals(getResponse.getStatusCode(), 200, "GET /booking should return 200 OK");
        List<Map<String, Object>> bookings = getResponse.jsonPath().getList("$");
        assertEquals(bookings.stream().filter(b -> email1.equals(b.get("email"))).count(), 1,
                "First user booking should be persisted");
        assertEquals(bookings.stream().filter(b -> email2.equals(b.get("email"))).count(), 1,
                "Second user booking should be persisted");
    }

    @Test
    public void testNonOverlappingBookingsSameEmailBothSucceed() {
        String email = BookingTestHelper.uniqueEmail();
        LocalDate start1 = LocalDate.now().plusDays(70);
        LocalDate end1 = LocalDate.now().plusDays(75);
        LocalDate start2 = end1.plusDays(1);
        LocalDate end2 = end1.plusDays(5);

        assertEquals(BookingTestHelper.postBooking(
                BookingTestHelper.buildValidBookingJson(email, start1, end1, 2)
        ).getStatusCode(), 200, "First booking should succeed");

        assertEquals(BookingTestHelper.postBooking(
                BookingTestHelper.buildValidBookingJson(email, start2, end2, 2)
        ).getStatusCode(), 200, "Non-overlapping second booking should succeed");

        Response getResponse = RestAssured.get(BookingTestHelper.BASE_URL);
        assertEquals(getResponse.getStatusCode(), 200, "GET /booking should return 200 OK");
        long countForEmail = getResponse.jsonPath().getList("$").stream()
                .filter(b -> email.equals(((Map<?, ?>) b).get("email")))
                .count();
        assertEquals(countForEmail, 2, "Both non-overlapping bookings should be persisted");
    }

    private static String extractBookingId(Response response) {
        String contentType = response.getContentType();
        if (contentType != null && contentType.contains("application/json")) {
            return response.jsonPath().getString("id");
        }
        String body = response.getBody().asString();
        return body.substring(body.lastIndexOf(":") + 1).trim();
    }
}
