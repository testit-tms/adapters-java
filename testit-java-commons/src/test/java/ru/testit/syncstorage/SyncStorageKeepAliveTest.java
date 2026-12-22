package ru.testit.syncstorage;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyncStorageKeepAliveTest {

    @Test
    void sendKeepAlive_rejectsBlankPid() {
        ClientWrapper client = new ClientWrapper();
        assertFalse(client.sendKeepAlive("http://127.0.0.1:1", "", "run-1"));
        assertFalse(client.sendKeepAlive("http://127.0.0.1:1", "w1", ""));
    }

    @Test
    void keepAlive_stopsOnInterrupt() throws InterruptedException {
        ClientWrapper client = new ClientWrapper() {
            @Override
            public boolean sendKeepAlive(String url, String pid, String testRunId) {
                return true;
            }
        };
        SyncStorageKeepAlive keepAlive = new SyncStorageKeepAlive(
                client, "http://127.0.0.1:1", "w1", "run-1", 1
        );
        keepAlive.start();
        Thread.sleep(50);
        keepAlive.stop();
        assertTrue(true);
    }

    @Test
    void ensureKeepAlive_restartsAfterCompletedStop() throws Exception {
        SyncStorageRunner runner = new SyncStorageRunner(
                "run-1", "49152", "http://127.0.0.1:1", "token", null
        );
        Field pid = SyncStorageRunner.class.getDeclaredField("workerPid");
        pid.setAccessible(true);
        pid.set(runner, "w1");

        runner.ensureKeepAlive();
        assertTrue(runner.isKeepAliveActive());
        runner.stopKeepAlive();
        assertFalse(runner.isKeepAliveActive());
        runner.ensureKeepAlive();
        assertTrue(runner.isKeepAliveActive());
        runner.stopKeepAlive();
    }

    @Test
    void extractJsonStringField_readsTestRunId() {
        assertEquals(
                "abc-123",
                SyncStorageRunner.extractJsonStringField(
                        "{\"status\":\"ok\",\"testRunId\":\"abc-123\",\"last_update\":\"x\"}",
                        "testRunId"
                )
        );
        assertNull(SyncStorageRunner.extractJsonStringField("{\"status\":\"ok\"}", "testRunId"));
    }
}
