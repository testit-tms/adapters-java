package ru.testit.appium;

/**
 * Selenium / Appium log type names used when collecting driver logs on failure.
 */
public enum LogType {
    BROWSER(org.openqa.selenium.logging.LogType.BROWSER),
    CLIENT(org.openqa.selenium.logging.LogType.CLIENT),
    DRIVER(org.openqa.selenium.logging.LogType.DRIVER),
    PERFORMANCE(org.openqa.selenium.logging.LogType.PERFORMANCE),
    PROFILER(org.openqa.selenium.logging.LogType.PROFILER),
    SERVER(org.openqa.selenium.logging.LogType.SERVER);

    private final String logTypeValue;

    LogType(final String logTypeValue) {
        this.logTypeValue = logTypeValue;
    }

    @Override
    public String toString() {
        return logTypeValue;
    }
}
