package com.sabre.profilesui.qa.components.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.sabre.profilesui.qa.components.LocationList;

public class MainPage {
    public static final String BASE_URL = System.getProperty("baseUrl", "http://localhost:3000");
    private final Page page;
    LocationList locationList;

    public MainPage(Page page) {
        this.page = page;
        locationList = new LocationList(page);
    }

    public MainPage open() {
        page.navigate(BASE_URL + "/");
        return this;
    }

    public MainPage clickOnMap() {
        page.locator("div").filter(new Locator.FilterOptions().setHasText("+− Leaflet | © OpenStreetMap")).nth(3).click();
        return this;
    }

    public Locator locations() {
        return page.locator(".location");
    }

    public Locator errorAlert() {
        return page.locator(".alert-danger");
    }

    public Locator emptyResults() {
        return page.locator(".emptyResults");
    }

    public LocationList getLocationList() { return locationList; }
}