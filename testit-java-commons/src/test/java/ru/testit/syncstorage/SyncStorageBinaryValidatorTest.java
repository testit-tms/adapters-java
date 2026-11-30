package ru.testit.syncstorage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyncStorageBinaryValidatorTest {

    @TempDir
    Path tempDir;

    @Test
    void acceptsMatchingLinuxAmd64() {
        Path path = tempDir.resolve("syncstorage-v0.4.3-tms-6.0-linux_amd64");
        assertDoesNotThrow(() ->
                SyncStorageBinaryValidator.validate(path, "linux", "amd64")
        );
    }

    @Test
    void acceptsMatchingWindowsExe() {
        Path path = tempDir.resolve("syncstorage-v0.4.2-windows_amd64.exe");
        assertDoesNotThrow(() ->
                SyncStorageBinaryValidator.validate(path, "windows", "amd64")
        );
    }

    @Test
    void rejectsWindowsBinaryOnLinux() {
        Path path = tempDir.resolve("syncstorage-v0.4.3-windows_amd64.exe");
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> SyncStorageBinaryValidator.validate(path, "linux", "amd64")
        );
        assertTrue(ex.getMessage().contains("binary=windows_amd64"));
        assertTrue(ex.getMessage().contains("required=linux_amd64"));
    }

    @Test
    void rejectsDarwinBinaryOnLinux() {
        Path path = tempDir.resolve("syncstorage-v0.4.3-darwin_arm64");
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> SyncStorageBinaryValidator.validate(path, "linux", "amd64")
        );
        assertTrue(ex.getMessage().contains("binary=darwin_arm64"));
    }

    @Test
    void rejectsArchMismatch() {
        Path path = tempDir.resolve("syncstorage-v0.4.3-linux_arm64");
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> SyncStorageBinaryValidator.validate(path, "linux", "amd64")
        );
        assertTrue(ex.getMessage().contains("required=linux_amd64"));
    }

    @Test
    void skipsCustomNamesWithoutReleasePostfix() {
        Path path = tempDir.resolve("my-syncstorage");
        assertDoesNotThrow(() ->
                SyncStorageBinaryValidator.validate(path, "linux", "amd64")
        );
    }
}
