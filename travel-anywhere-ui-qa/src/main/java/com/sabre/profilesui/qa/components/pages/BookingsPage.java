package com.sabre.profilesui.qa.components.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class BookingsPage {
    private final Page page;

    public BookingsPage(Page page) {
        this.page = page;
    }

    public BookingsPage open() {
        page.navigate(MainPage.BASE_URL + "/bookings");
        return this;
    }

    public Locator bookingItems() {
        return page.locator(".list-group-item");
    }

    public Locator emptyAlert() {
        return page.locator(".alert-info");
    }

    public Locator errorAlert() {
        return page.locator(".alert-danger");
    }
}
