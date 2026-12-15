package ru.testit.samples;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.service.local.AppiumDriverLocalService;
import io.appium.java_client.service.local.AppiumServiceBuilder;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.WebDriver;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Creates an Appium Chromium session (real Chrome via Appium Server).
 * If nothing listens on {@code APPIUM_URL}, starts {@link AppiumDriverLocalService}.
 * Requires: {@code appium} with {@code appium driver install chromium}.
 */
public final class DriverFactory {

    private static final String DEFAULT_APPIUM_URL = "http://127.0.0.1:4723";
    private static AppiumDriverLocalService localService;

    private DriverFactory() {
    }

    public static WebDriver create() {
        try {
            final URL appiumUrl = new URL(System.getenv().getOrDefault("APPIUM_URL", DEFAULT_APPIUM_URL));
            ensureServer(appiumUrl);
            final MutableCapabilities caps = new MutableCapabilities();
            caps.setCapability("platformName", detectPlatformName());
            caps.setCapability("browserName", "chrome");
            caps.setCapability("appium:automationName", "Chromium");
            caps.setCapability("goog:chromeOptions", chromeOptions());
            return new AppiumDriver(appiumUrl, caps);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Cannot start Appium Chromium session. Install Appium Server "
                            + "(`npm i -g appium && appium driver install chromium`) and Chrome. "
                            + "APPIUM_URL=" + System.getenv().getOrDefault("APPIUM_URL", DEFAULT_APPIUM_URL),
                    e);
        }
    }

    /**
     * Stops Appium server started by {@link #create()} (no-op if an external server was used).
     */
    public static synchronized void stopLocalService() {
        if (localService != null) {
            localService.stop();
            localService = null;
        }
    }

    static Map<String, Object> chromeOptions() {
        final List<String> args = new ArrayList<>();
        args.add("--proxy-auto-detect");
        final String proxy = firstNonBlank(System.getenv("HTTPS_PROXY"), System.getenv("HTTP_PROXY"));
        if (proxy != null) {
            args.add("--proxy-server=" + proxy);
        }
        final String extra = System.getenv("APPIUM_CHROME_ARGS");
        if (extra != null && !extra.isBlank()) {
            for (final String arg : extra.trim().split("\\s+")) {
                if (!arg.isEmpty()) {
                    args.add(arg);
                }
            }
        }
        final Map<String, Object> options = new HashMap<>();
        options.put("args", args);
        return options;
    }

    private static String firstNonBlank(final String first, final String second) {
        if (first != null && !first.isBlank()) {
            return first.trim();
        }
        if (second != null && !second.isBlank()) {
            return second.trim();
        }
        return null;
    }

    private static synchronized void ensureServer(URL appiumUrl) {
        if (isServerUp(appiumUrl)) {
            return;
        }
        if (localService != null && localService.isRunning()) {
            return;
        }
        final int port = appiumUrl.getPort() > 0
                ? appiumUrl.getPort()
                : AppiumServiceBuilder.DEFAULT_APPIUM_PORT;
        localService = new AppiumServiceBuilder()
                .withIPAddress(resolveBindAddress(appiumUrl))
                .usingPort(port)
                .withTimeout(Duration.ofSeconds(60))
                .build();
        localService.start();
    }

    private static String resolveBindAddress(URL appiumUrl) {
        final String host = appiumUrl.getHost();
        if (host == null || host.isEmpty() || "localhost".equalsIgnoreCase(host)) {
            return "127.0.0.1";
        }
        return host;
    }

    private static boolean isServerUp(URL appiumUrl) {
        HttpURLConnection connection = null;
        try {
            final URL statusUrl = new URL(appiumUrl, "/status");
            connection = (HttpURLConnection) statusUrl.openConnection();
            connection.setConnectTimeout(1500);
            connection.setReadTimeout(1500);
            connection.setRequestMethod("GET");
            final int code = connection.getResponseCode();
            return code >= 200 && code < 500;
        } catch (Exception ignored) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String detectPlatformName() {
        final String override = System.getenv("APPIUM_PLATFORM");
        if (override != null && !override.isEmpty()) {
            return override;
        }
        final String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return "windows";
        }
        if (os.contains("mac")) {
            return "mac";
        }
        return "linux";
    }
}
