package ru.testit.samples;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import ru.testit.annotations.Step;
import ru.testit.annotations.Title;
import ru.testit.appium.AppiumListener;
import ru.testit.appium.LogType;

import java.time.Duration;
import java.util.logging.Level;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sample tests mirroring Selenide SampleTests: real Appium Chromium session on https://testit.software/.
 * Excluded from default {@code gradle test}; comment out the samples exclude in build.gradle.kts to run.
 */
@ExtendWith(SampleTests.AppiumFailureExtension.class)
public class SampleTests {

    private static final By PAGE_TITLE = By.xpath("//h1");
    private static final Duration WAIT_TIMEOUT = Duration.ofSeconds(20);

    static AppiumListener listener;
    static WebDriver driver;

    @BeforeEach
    public void setUp() {
        listener = new AppiumListener()
                .saveScreenshots(true)
                .savePageSource(true)
                .includeAppiumSteps(true)
                .saveLogs(LogType.DRIVER, Level.ALL);
        driver = DriverFactory.create();
        listener.setDriver(driver);
    }

    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    @AfterAll
    public static void stopAppium() {
        DriverFactory.stopLocalService();
    }

    @Test
    public void TestFailed() {
        openPage();

        WebElement searchField = getElementByXpath("//h1");

        // Intentional fail: wrong headline text
        assertTrue(searchField.getText().contains("System for test management"));
    }

    @Test
    public void TestSuccess() {
        openPage();

        WebElement searchField = getElementByXpath("//h1");

        assertTrue(searchField.getText().contains("платформа управления тестированием"));
    }

    @Step
    public void openPage() {
        driver.get("https://testit.software/");
        final WebElement title = new WebDriverWait(driver, WAIT_TIMEOUT)
                .until(ExpectedConditions.visibilityOfElementLocated(PAGE_TITLE));
        assertPageLoaded(driver, title);
    }

    private static void assertPageLoaded(WebDriver webDriver, WebElement title) {
        final String url = webDriver.getCurrentUrl();
        final String text = title.getText();
        if (url != null && url.startsWith("chrome-error://")
                || text != null && text.contains("Не удается получить доступ")) {
            throw new IllegalStateException(
                    "Appium Chrome could not open https://testit.software/ (chrome error page). "
                            + "Unlike Selenide samples (local ChromeDriver), Appium uses a clean Chromium profile. "
                            + "Set HTTPS_PROXY/HTTP_PROXY or APPIUM_CHROME_ARGS, then retry. "
                            + "url=" + url + ", h1=" + text);
        }
    }

    @Step
    @Title("Search element by xpath")
    public WebElement getElementByXpath(String xpath) {
        return new WebDriverWait(driver, WAIT_TIMEOUT)
                .until(ExpectedConditions.visibilityOfElementLocated(By.xpath(xpath)));
    }

    /**
     * Runs before {@code @AfterEach}, so screenshots / page source are taken while the session is alive.
     */
    public static class AppiumFailureExtension implements AfterTestExecutionCallback {
        @Override
        public void afterTestExecution(ExtensionContext context) {
            if (context.getExecutionException().isPresent() && listener != null) {
                listener.onFail();
            }
        }
    }
}
