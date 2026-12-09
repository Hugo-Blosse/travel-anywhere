package com.sabre.profilesui.qa;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.assertions.PageAssertions;
import com.microsoft.playwright.options.AriaRole;
import com.sabre.profilesui.qa.components.PlayWrightRunner;
import com.sabre.profilesui.qa.components.pages.MainPage;
import com.sabre.profilesui.qa.components.pages.ReservationPage;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class UiIntegrationTests extends PlayWrightRunner {

    private static final String GEO_SEARCH_URL = "**/v4/geo/search";
    private static final String HOTEL_INFO_URL = "**/v4.0.0/get/hoteldescriptiveinfo";
    private static final String BOOKING_URL = "**/booking";

    private static final String GEO_ERROR_MESSAGE = "Failed to fetch locations. You may not be logged in.";
    private static final String BOOKING_ERROR_MESSAGE = "Error during booking creation.";
    private static final int GEO_CATEGORIES_COUNT = 4;

    private static final String FIRST_NAME = "Jan";
    private static final String LAST_NAME = "Kowalski";
    private static final String BIRTH_DATE = "1995-05-15";
    private static final String EMAIL = "jan.kowalski@example.com";
    private static final String GUESTS = "7";

    private ReservationPage reservationPage;

    @Override
    protected boolean shouldAutoLogin() {
        return false;
    }

    @BeforeMethod(alwaysRun = true)
    public void setUpPages() {
        context.clearCookies();
        reservationPage = new ReservationPage(page);
    }

    @AfterMethod(alwaysRun = true)
    public void clearRoutes() {
        page.unrouteAll();
    }


    @Test()
    public void shouldDisplayAllCategoriesAndOrderButtonOnlyForHotelsWhenGeoSearchSucceeds() {
        Set<String> requestedCategories = ConcurrentHashMap.newKeySet();

        page.route(GEO_SEARCH_URL, route -> {
            String category = UiMockData.categoryFrom(route.request().postData());
            requestedCategories.add(category);

            if (UiMockData.UNKNOWN_CATEGORY.equals(category)) {
                route.fulfill(jsonResponse(400, "{\"error\":\"Unexpected geo search payload\"}"));
                return;
            }
            route.fulfill(jsonResponse(200, UiMockData.geoBodyFor(category)));
        });

        mainPage.open();
        mainPage.clickOnMap();


        assertThat(orderButtonFor("Grand Hotel")).isVisible();
        assertThat(orderButtonFor("Krakow Airport")).hasCount(0);
        assertThat(orderButtonFor("Krakow Glowny")).hasCount(0);
        assertThat(orderButtonFor("Fast Car Rental")).hasCount(0);

        assertEquals(requestedCategories, Set.of("HOTEL", "AIR", "RAIL", "CAR"),
                "UI should send one geo search per category and nothing unexpected");

        stubHotelDescriptiveInfo();
        orderButtonFor("Grand Hotel").click();
        assertThat(page).hasURL(MainPage.BASE_URL + "/form/H1",
                new PageAssertions.HasURLOptions().setTimeout(15_000));
    }


    @Test()
    public void shouldDisplayNoLocationsAndNoErrorWhenGeoSearchReturnsEmptyList() {
        AtomicInteger answeredRequests = new AtomicInteger();

        page.route(GEO_SEARCH_URL, route -> {
            route.fulfill(jsonResponse(200, UiMockData.EMPTY_GEO_BODY));
            answeredRequests.incrementAndGet();
        });

        mainPage.open();
        mainPage.clickOnMap();

        waitUntil(() -> answeredRequests.get() >= GEO_CATEGORIES_COUNT, 5_000,
                "UI should still query every category even if results are empty");

        assertThat(mainPage.locations()).hasCount(0);
        assertThat(mainPage.errorAlert()).hasCount(0);
        assertThat(mainPage.emptyResults()).isVisible();
    }


    @Test()
    public void shouldDisplayErrorAlertAndNoLocationsWhenGeoSearchFailsWithUnauthorized() {
        page.route(GEO_SEARCH_URL, route ->
                route.fulfill(jsonResponse(401, UiMockData.UNAUTHORIZED_BODY)));

        mainPage.open();
        mainPage.clickOnMap();

        assertThat(mainPage.errorAlert().first()).isVisible();
        assertThat(mainPage.errorAlert().first()).containsText(GEO_ERROR_MESSAGE);
        assertThat(mainPage.locations()).hasCount(0);
    }

    @Test()
    public void shouldDisplayErrorAlertAndSendFormDataWhenBookingCreationFails() {
        LocalDate startDate = LocalDate.now().plusDays(1);
        LocalDate endDate = startDate.plusDays(4);
        List<String> postBodies = new CopyOnWriteArrayList<>();

        stubHotelDescriptiveInfo();
        page.route(BOOKING_URL, route -> {
            if ("POST".equalsIgnoreCase(route.request().method())) {
                postBodies.add(route.request().postData());
                route.fulfill(jsonResponse(500, UiMockData.INTERNAL_ERROR_BODY));
            } else {
                route.fallback();
            }
        });

        reservationPage.open("H1");
        assertThat(reservationPage.hotelName()).hasText("Mocked Hotel");

        reservationPage.fillValidForm(
                FIRST_NAME, LAST_NAME, BIRTH_DATE, EMAIL,
                startDate.toString(), endDate.toString(), GUESTS
        ).submit();

        assertThat(reservationPage.formErrorAlert()).isVisible();
        assertThat(reservationPage.formErrorAlert()).containsText(BOOKING_ERROR_MESSAGE);
        assertThat(page).hasURL(MainPage.BASE_URL + "/form/H1");

        assertEquals(postBodies.size(), 1, "Exactly one booking request should be sent");

        List<String> values = UiMockData.primitiveValues(postBodies.get(0));
        assertFalse(values.isEmpty(), "Booking request should be a non-empty JSON body");
        for (String expected : List.of(FIRST_NAME, LAST_NAME, EMAIL, BIRTH_DATE, GUESTS)) {
            assertTrue(values.contains(expected),
                    "Booking JSON should contain a field with value '" + expected + "' but values were: " + values);
        }
        for (LocalDate date : List.of(startDate, endDate)) {
            assertTrue(values.stream().anyMatch(v -> v.startsWith(date.toString())),
                    "Booking JSON should contain date " + date + " but values were: " + values);
        }
    }


    private Locator orderButtonFor(String locationName) {
        return mainPage.locations()
                .filter(new Locator.FilterOptions().setHasText(locationName))
                .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Order"));
    }

    private void stubHotelDescriptiveInfo() {
        page.route(HOTEL_INFO_URL, route ->
                route.fulfill(jsonResponse(200, UiMockData.HOTEL_DESCRIPTIVE_INFO)));
    }

    private void waitUntil(BooleanSupplier condition, long timeoutMs, String failMessage) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError(failMessage + " (timeout " + timeoutMs + " ms)");
            }
            page.waitForTimeout(50);
        }
    }

    private static Route.FulfillOptions jsonResponse(int status, String body) {
        return new Route.FulfillOptions()
                .setStatus(status)
                .setContentType("application/json")
                .setBody(body);
    }
}
