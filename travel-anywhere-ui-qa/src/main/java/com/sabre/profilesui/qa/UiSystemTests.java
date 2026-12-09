package com.sabre.profilesui.qa;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.options.AriaRole;
import com.sabre.profilesui.qa.components.PlayWrightRunner;
import com.sabre.profilesui.qa.components.pages.BookingsPage;
import com.sabre.profilesui.qa.components.pages.LoginPage;
import com.sabre.profilesui.qa.components.pages.MainPage;
import com.sabre.profilesui.qa.components.pages.ReservationPage;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;


import java.time.LocalDate;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;

public class UiSystemTests extends PlayWrightRunner {

    private static final String HOTEL_ID = "100010539";
    private LoginPage loginPage;
    private ReservationPage reservationPage;
    private BookingsPage bookingsPage;

    @Override
    protected boolean shouldAutoLogin() {
        return false;
    }

    @BeforeMethod(alwaysRun = true)
    public void setUpPages() {
        context.clearCookies();
        loginPage = new LoginPage(page);
        reservationPage = new ReservationPage(page);
        bookingsPage = new BookingsPage(page);
    }
    @AfterMethod(alwaysRun = true)
    public void clearRoutes() {
        page.unrouteAll();
    }

    @Test()
    public void shouldShowErrorAlertOnInvalidCredentialsLogin() {
        loginPage.open()
                .loginWithCredentials("invalid_user", "wrong_password");

        assertThat(loginPage.errorAlert()).isVisible();
        assertThat(loginPage.errorAlert()).containsText("Error! log in failed!");
        assertThat(page).hasURL(MainPage.BASE_URL + "/login");
    }

    @Test()
    public void shouldLoginWithAtkAndSignOutSuccessfully() {
        if (atkToken == null || atkToken.isBlank()) {
            throw new SkipException("System property 'atkToken' not provided - cannot test a real ATK login");
        }

        loginPage.open()
                .loginWithAtk(atkToken);

        assertThat(page).hasURL(MainPage.BASE_URL + "/");
        Locator signOutLink = page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Sign out"));
        assertThat(signOutLink).isVisible();

        signOutLink.click();
        assertThat(page).hasURL(MainPage.BASE_URL + "/login");
        assertThat(page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Login"))).isVisible();
    }

    @Test()
    public void shouldCreateBookingAndDisplayItOnBookingsPageE2E() {
        if (atkToken == null || atkToken.isBlank()) {
            throw new SkipException("System property 'atkToken' not provided");
        }
        loginPage.open().loginWithAtk(atkToken);
        assertThat(page.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Sign out"))).isVisible();
        String uniqueEmail = "e2e." + System.currentTimeMillis() + "@example.com";
        LocalDate startDate = LocalDate.now().plusDays(30);
        LocalDate endDate = startDate.plusDays(6);

        page.route("**/v4.0.0/get/hoteldescriptiveinfo", route -> route.fulfill(new Route.FulfillOptions()
                .setStatus(200)
                .setContentType("application/json")
                .setBody("""
                        {"GetHotelDescriptiveInfoRS":{"HotelDescriptiveInfos":{"HotelDescriptiveInfo":{
                          "HotelInfo":{"HotelName":"E2E Test Hotel"},
                          "LocationInfo":{"Address":{"CityName":{"value":"Krakow"},"AddressLine1":"Testowa 1"}}
                        }}}}""")));

        reservationPage.open(HOTEL_ID);
        assertThat(reservationPage.hotelName()).hasText("E2E Test Hotel");

        reservationPage.fillValidForm(
                "Anna",
                "Nowak",
                "1998-03-10",
                uniqueEmail,
                startDate.toString(),
                endDate.toString(),
                "2"
        ).submit();

        assertThat(page).hasURL(MainPage.BASE_URL + "/bookings");
        assertThat(bookingsPage.bookingItems().filter(new Locator.FilterOptions().setHasText(uniqueEmail))).hasCount(1);
    }

    //zwraca błąd przy niezalogowanym użytkowniku
    @Test()
    public void shouldPreventBookingWhenUserIsNotLoggedIn() {
        String uniqueEmail = "anon." + System.currentTimeMillis() + "@example.com";
        LocalDate startDate = LocalDate.now().plusDays(25);
        LocalDate endDate = startDate.plusDays(2);

        mainPage.open();
        assertThat(page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Login"))).isVisible();
        assertThat(page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Sign out"))).hasCount(0);

        page.route("**/v4.0.0/get/hoteldescriptiveinfo", route -> route.fulfill(new Route.FulfillOptions()
                .setStatus(200)
                .setContentType("application/json")
                .setBody("""
                        {"GetHotelDescriptiveInfoRS":{"HotelDescriptiveInfos":{"HotelDescriptiveInfo":{
                          "HotelInfo":{"HotelName":"E2E Test Hotel"},
                          "LocationInfo":{"Address":{"CityName":{"value":"Krakow"},"AddressLine1":"Testowa 1"}}
                        }}}}""")));

        reservationPage.open(HOTEL_ID);
        assertThat(reservationPage.hotelName()).hasText("E2E Test Hotel");

        Response bookingResponse = page.waitForResponse(
                response -> response.url().contains("/booking")
                        && response.request().method().equalsIgnoreCase("POST"),
                () -> reservationPage.fillValidForm(
                        "Anna",
                        "Nowak",
                        "1998-03-10",
                        uniqueEmail,
                        startDate.toString(),
                        endDate.toString(),
                        "2"
                ).submit()
        );

        assertEquals(
                bookingResponse.status(),
                401,
                "Anonymous booking request should return HTTP 401"
        );

        assertThat(page.getByRole(
                AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Login")
        )).isVisible();

        assertThat(page.getByRole(
                AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Sign out")
        )).hasCount(0);
    }

}
