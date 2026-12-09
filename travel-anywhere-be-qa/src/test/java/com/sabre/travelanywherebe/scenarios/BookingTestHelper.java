package com.sabre.travelanywherebe.scenarios;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.time.LocalDate;
import java.util.UUID;

final class BookingTestHelper {

    static final String BASE_URL = "http://localhost:8080/booking";

    private BookingTestHelper() {
    }

    static String uniqueEmail() {
        return "qa-" + UUID.randomUUID() + "@test.com";
    }

    static String buildBookingJson(
            String hotelId,
            String hotelName,
            String firstName,
            String lastName,
            String birthDate,
            String email,
            String startDate,
            String endDate,
            Integer numberOfGuests
    ) {
        return String.format(
                "{\n" +
                "  \"hotelId\": %s,\n" +
                "  \"hotelName\": %s,\n" +
                "  \"firstName\": %s,\n" +
                "  \"lastName\": %s,\n" +
                "  \"birthDate\": %s,\n" +
                "  \"email\": %s,\n" +
                "  \"startDate\": %s,\n" +
                "  \"endDate\": %s,\n" +
                "  \"numberOfGuests\": %s\n" +
                "}",
                jsonString(hotelId),
                jsonString(hotelName),
                jsonString(firstName),
                jsonString(lastName),
                jsonString(birthDate),
                jsonString(email),
                jsonString(startDate),
                jsonString(endDate),
                numberOfGuests == null ? "null" : numberOfGuests.toString()
        );
    }

    static String buildValidBookingJson(String email, LocalDate startDate, LocalDate endDate, int guests) {
        return buildBookingJson(
                "100126882",
                "Studio Krakow Lea by Renters",
                "Sabre",
                "Academy",
                "1995-06-10",
                email,
                startDate.toString(),
                endDate.toString(),
                guests
        );
    }

    static Response postBooking(String requestBody) {
        return RestAssured.given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .post(BASE_URL);
    }

    private static String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
