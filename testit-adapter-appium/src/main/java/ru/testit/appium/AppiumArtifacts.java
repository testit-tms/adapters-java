package ru.testit.appium;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.logging.LogEntries;
import org.openqa.selenium.logging.LogEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.logging.Level;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Pure helpers for capturing Appium / WebDriver artifacts (testable without TMS).
 */
public final class AppiumArtifacts {
    private static final Logger LOGGER = LoggerFactory.getLogger(AppiumArtifacts.class);

    private AppiumArtifacts() {
    }

    public static Optional<byte[]> getScreenshotBytes(final WebDriver driver) {
        if (driver == null) {
            return Optional.empty();
        }
        try {
            if (!(driver instanceof TakesScreenshot)) {
                return Optional.empty();
            }
            return Optional.of(((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        } catch (WebDriverException e) {
            LOGGER.warn("Can not save screenshot", e);
            return Optional.empty();
        }
    }

    public static Optional<byte[]> getPageSourceBytes(final WebDriver driver) {
        if (driver == null) {
            return Optional.empty();
        }
        try {
            final String source = driver.getPageSource();
            if (source == null) {
                return Optional.empty();
            }
            return Optional.of(source.getBytes(UTF_8));
        } catch (WebDriverException e) {
            LOGGER.warn("Can not save page source", e);
            return Optional.empty();
        }
    }

    public static Optional<byte[]> getLogsBytes(final WebDriver driver, final LogType logType, final Level level) {
        if (driver == null || logType == null) {
            return Optional.empty();
        }
        try {
            final LogEntries entries = driver.manage().logs().get(logType.toString());
            final String content = StreamSupport.stream(entries.spliterator(), false)
                    .filter(entry -> entry.getLevel().intValue() >= level.intValue())
                    .map(LogEntry::toString)
                    .collect(Collectors.joining("\n\n"));
            if (content.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(content.getBytes(UTF_8));
        } catch (Exception e) {
            LOGGER.warn("Can not save logs for type {}", logType, e);
            return Optional.empty();
        }
    }
}
