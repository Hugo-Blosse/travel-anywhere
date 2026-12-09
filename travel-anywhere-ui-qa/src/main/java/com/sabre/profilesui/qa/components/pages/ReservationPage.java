package com.sabre.profilesui.qa.components.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class ReservationPage {
    private final Page page;

    public ReservationPage(Page page) {
        this.page = page;
    }

    public ReservationPage open(String hotelId) {
        page.navigate(MainPage.BASE_URL + "/form/" + hotelId);
        return this;
    }

    public ReservationPage fillFirstName(String firstName) {
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("First name")).fill(firstName);
        return this;
    }

    public ReservationPage fillLastName(String lastName) {
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Last name")).fill(lastName);
        return this;
    }

    public ReservationPage fillBirthDate(String birthDate) {
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Birth Date")).fill(birthDate);
        return this;
    }

    public ReservationPage fillEmail(String email) {
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Email")).fill(email);
        return this;
    }

    public ReservationPage fillStartDate(String startDate) {
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Start Date")).fill(startDate);
        return this;
    }

    public ReservationPage fillEndDate(String endDate) {
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("End Date")).fill(endDate);
        return this;
    }

    public ReservationPage fillNumberOfGuests(String numberOfGuests) {
        page.getByRole(AriaRole.SPINBUTTON, new Page.GetByRoleOptions().setName("Number Of Guests")).fill(numberOfGuests);
        return this;
    }

    public ReservationPage fillValidForm(String firstName, String lastName, String birthDate,
                                         String email, String startDate, String endDate, String guests) {
        return fillFirstName(firstName)
                .fillLastName(lastName)
                .fillBirthDate(birthDate)
                .fillEmail(email)
                .fillStartDate(startDate)
                .fillEndDate(endDate)
                .fillNumberOfGuests(guests);
    }

    public void submit() {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Submit")).click();
    }

    public Locator validationFeedback(String groupClass) {
        return page.locator("." + groupClass + " .invalid-feedback");
    }

    public Locator formErrorAlert() {
        return page.locator("div > .alert-danger");
    }

    public Locator hotelName() {
        return page.locator(".hotelName");
    }
}
