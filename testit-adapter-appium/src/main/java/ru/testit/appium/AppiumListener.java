package ru.testit.appium;

import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.testit.models.ItemStatus;
import ru.testit.models.StepResult;
import ru.testit.services.Adapter;
import ru.testit.services.AdapterManager;

import java.io.ByteArrayInputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Companion listener for Appium sessions. Lifecycle stays in the framework adapter;
 * this class attaches screenshots / page source / logs and optional UI steps.
 */
public class AppiumListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(AppiumListener.class);

    private final AdapterManager adapterManager;
    private WebDriver driver;
    private boolean saveScreenshots;
    private boolean savePageSource;
    private boolean includeAppiumSteps;
    private final Map<LogType, Level> logTypesToSave = new EnumMap<>(LogType.class);

    public AppiumListener() {
        this(Adapter.getAdapterManager());
    }

    AppiumListener(final AdapterManager adapterManager) {
        this.adapterManager = adapterManager;
    }

    public AppiumListener setDriver(final WebDriver driver) {
        this.driver = driver;
        AppiumDriverHolder.setDriver(driver);
        return this;
    }

    public AppiumListener saveScreenshots(final boolean saveScreenshots) {
        this.saveScreenshots = saveScreenshots;
        return this;
    }

    public AppiumListener savePageSource(final boolean savePageSource) {
        this.savePageSource = savePageSource;
        return this;
    }

    public AppiumListener includeAppiumSteps(final boolean includeAppiumSteps) {
        this.includeAppiumSteps = includeAppiumSteps;
        return this;
    }

    public AppiumListener saveLogs(final LogType logType, final Level logLevel) {
        logTypesToSave.put(logType, logLevel);
        return this;
    }

    /**
     * Capture configured artifacts for the current test case / step (call from a failure hook).
     */
    public void onFail() {
        adapterManager.getCurrentTestCaseOrStep().ifPresent(parentUuid -> {
            final WebDriver activeDriver = resolveDriver();
            if (activeDriver == null) {
                LOGGER.warn("Appium driver is not set; skip failure artifacts");
                return;
            }
            if (saveScreenshots) {
                AppiumArtifacts.getScreenshotBytes(activeDriver)
                        .ifPresent(bytes -> Adapter.addAttachments(
                                "Screenshot-" + parentUuid + ".png",
                                new ByteArrayInputStream(bytes)));
            }
            if (savePageSource) {
                AppiumArtifacts.getPageSourceBytes(activeDriver)
                        .ifPresent(bytes -> Adapter.addAttachments(
                                "PageSource-" + parentUuid + ".xml",
                                new ByteArrayInputStream(bytes)));
            }
            if (!logTypesToSave.isEmpty()) {
                logTypesToSave.forEach((logType, level) ->
                        AppiumArtifacts.getLogsBytes(activeDriver, logType, level)
                                .ifPresent(bytes -> Adapter.addAttachments(
                                        "Logs-" + logType + ".txt",
                                        new ByteArrayInputStream(bytes))));
            }
        });
    }

    /**
     * Start an optional UI step for an Appium command.
     */
    public void beforeCommand(final String title) {
        if (!includeAppiumSteps) {
            return;
        }
        adapterManager.getCurrentTestCaseOrStep().ifPresent(parentUuid -> {
            final String uuid = UUID.randomUUID().toString();
            adapterManager.startStep(parentUuid, uuid, new StepResult().setTitle(title));
        });
    }

    /**
     * Finish an optional UI step for an Appium command.
     */
    public void afterCommand(final boolean passed, final Throwable error) {
        if (!includeAppiumSteps) {
            return;
        }
        adapterManager.getCurrentTestCaseOrStep().ifPresent(parentUuid -> {
            if (passed) {
                adapterManager.updateStep(step -> step.setItemStatus(ItemStatus.PASSED));
            } else {
                adapterManager.updateStep(step -> step.setItemStatus(ItemStatus.FAILED));
                if (error != null) {
                    adapterManager.updateTestCase(parentUuid, testResult -> testResult.setThrowable(error));
                }
            }
            adapterManager.stopStep();
        });
    }

    boolean isSaveScreenshots() {
        return saveScreenshots;
    }

    boolean isSavePageSource() {
        return savePageSource;
    }

    boolean isIncludeAppiumSteps() {
        return includeAppiumSteps;
    }

    Map<LogType, Level> getLogTypesToSave() {
        return logTypesToSave;
    }

    private WebDriver resolveDriver() {
        return driver != null ? driver : AppiumDriverHolder.getDriver();
    }
}
