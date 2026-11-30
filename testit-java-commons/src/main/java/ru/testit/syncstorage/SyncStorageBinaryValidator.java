package ru.testit.syncstorage;

import jakarta.annotation.Nonnull;

import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates sync-storage binary path against release naming:
 * {@code syncstorage-…-{os}_{arch}[.exe]} (see sync-storage-public releases).
 * Fails fast when {@code syncStoragePath} points at another platform's asset.
 */
final class SyncStorageBinaryValidator {

    // e.g. syncstorage-v0.4.3-tms-6.0-linux_amd64, syncstorage-v0.4.2-windows_amd64.exe
    private static final Pattern RELEASE_POSTFIX = Pattern.compile(
            "(?i)(?:^|-)(windows|linux|darwin)_(amd64|arm64)(?:\\.exe)?$"
    );

    private SyncStorageBinaryValidator() {
    }

    static void validateForCurrentPlatform(@Nonnull Path path) {
        validate(path, hostOs(), hostArch());
    }

    static void validate(@Nonnull Path path, @Nonnull String hostOs, @Nonnull String hostArch) {
        String fileName = path.getFileName().toString();
        Matcher matcher = RELEASE_POSTFIX.matcher(fileName);
        if (!matcher.find()) {
            // Custom / renamed binary — cannot infer platform from release postfix.
            return;
        }
        String binaryOs = matcher.group(1).toLowerCase(Locale.ROOT);
        String binaryArch = matcher.group(2).toLowerCase(Locale.ROOT);
        if (binaryOs.equals(hostOs) && binaryArch.equals(hostArch)) {
            return;
        }
        throw new IllegalArgumentException(
                "Sync Storage binary is not compatible with this host: path=" +
                        path.toAbsolutePath() +
                        ", binary=" + binaryOs + "_" + binaryArch +
                        ", required=" + hostOs + "_" + hostArch +
                        ". Use the matching asset from sync-storage-public releases " +
                        "(syncstorage-…-" + hostOs + "_" + hostArch +
                        (hostOs.equals("windows") ? ".exe" : "") +
                        "), or leave syncStoragePath empty to auto-download."
        );
    }

    static String hostOs() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return "windows";
        }
        if (os.contains("mac") || os.contains("darwin")) {
            return "darwin";
        }
        if (os.contains("linux")) {
            return "linux";
        }
        throw new IllegalStateException("Unsupported host OS for Sync Storage: " + os);
    }

    static String hostArch() {
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (arch.contains("amd64") || arch.contains("x86_64")) {
            return "amd64";
        }
        if (arch.contains("aarch64") || arch.contains("arm64")) {
            return "arm64";
        }
        throw new IllegalStateException("Unsupported host arch for Sync Storage: " + arch);
    }
}
