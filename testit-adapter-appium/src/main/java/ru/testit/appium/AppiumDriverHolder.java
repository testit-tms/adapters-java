package ru.testit.appium;

import org.openqa.selenium.WebDriver;

/**
 * Thread-local holder for the active Appium / WebDriver session.
 * Framework tests set the driver after session start; {@link AppiumListener} reads it on fail.
 */
public final class AppiumDriverHolder {
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private AppiumDriverHolder() {
    }

    public static void setDriver(final WebDriver driver) {
        DRIVER.set(driver);
    }

    public static WebDriver getDriver() {
        return DRIVER.get();
    }

    public static void clear() {
        DRIVER.remove();
    }
}
