package com.sabre.profilesui.qa.components.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class LoginPage {
    private final Page page;

    public LoginPage(Page page) {
        this.page = page;
    }

    public LoginPage open() {
        page.navigate(MainPage.BASE_URL + "/login");
        return this;
    }

    public LoginPage setUseAtk(boolean useAtk) {
        Locator toggle = page.locator("#loginType");
        if (toggle.isChecked() != useAtk) {
            toggle.click();
        }
        return this;
    }

    public LoginPage loginWithAtk(String token) {
        setUseAtk(true);
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("ATK Token")).fill(token);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login")).click();
        return this;
    }

    public LoginPage loginWithCredentials(String username, String password) {
        setUseAtk(false);
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Username")).fill(username);
        page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Password")).fill(password);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login")).click();
        return this;
    }

    public Locator errorAlert() {
        return page.locator(".alert-danger");
    }
}
