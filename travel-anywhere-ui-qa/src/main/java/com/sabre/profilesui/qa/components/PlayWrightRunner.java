package com.sabre.profilesui.qa.components;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;
import com.sabre.profilesui.qa.components.pages.MainPage;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public abstract class PlayWrightRunner {
    static protected String atkToken = System.getProperty("atkToken");
    protected Playwright playwright;
    protected Browser browser;
    protected BrowserContext context;
    protected Page page;
    protected MainPage mainPage;

    protected boolean shouldAutoLogin() {
        return true;
    }

    @BeforeClass(alwaysRun = true)
    @Parameters({"browserName"})
    public void initializePlayWright(@Optional("chromium") String browserName) {
        playwright = Playwright.create();

        BrowserType browserType = switch (browserName) {
            case "chromium" -> playwright.chromium();
            case "webkit" -> playwright.webkit();
            case "firefox" -> playwright.firefox();
            default -> throw new RuntimeException("Invalid browser name: " + browserName);
        };

        // domyślnie okno widoczne; headless (np. CI): -Dheadless=true
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "false"));
        browser = browserType.launch(new BrowserType.LaunchOptions().setHeadless(headless));
        context = browser.newContext();
        page = context.newPage();   // ten sam kontekst, który potem czyścimy i zamykamy
        mainPage = new MainPage(page);
    }

    @BeforeClass(alwaysRun = true, dependsOnMethods = "initializePlayWright")
    public void login() {
        if (!shouldAutoLogin() || atkToken == null || atkToken.isBlank()) {
            return;
        }
        mainPage.open();
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Login")).click();
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("ATK Token")).click();
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("ATK Token")).fill(atkToken);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login")).click();

        assertThat(page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Sign out"))).isVisible();
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        if (page != null) page.close();
        if (context != null) context.close();
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }
}