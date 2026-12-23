package ru.testit.clients;

import jakarta.ws.rs.ProcessingException;
import org.junit.jupiter.api.Test;
import ru.testit.adaptersapi.invoker.ApiException;

import java.io.IOException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TmsNetworkRetryTest {

    @Test
    void retriesListedNetworkErrorsThenSucceeds() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        String result = TmsNetworkRetry.call("probe", () -> {
            int n = calls.incrementAndGet();
            if (n < 15) {
                if (n % 3 == 1) {
                    throw new ProcessingException(new SocketException("Connection reset"));
                }
                if (n % 3 == 2) {
                    throw new ProcessingException(new SocketTimeoutException("Read timed out"));
                }
                throw new ProcessingException(new IOException("Error writing to server"));
            }
            return "ok";
        });

        assertEquals("ok", result);
        assertEquals(15, calls.get());
    }

    @Test
    void doesNotRetryApiException() {
        AtomicInteger calls = new AtomicInteger();
        assertThrows(ApiException.class, () -> TmsNetworkRetry.call("probe", () -> {
            calls.incrementAndGet();
            throw new ApiException(400, "bad request");
        }));
        assertEquals(1, calls.get());
    }

    @Test
    void detectsTransientCauseChain() {
        assertTrue(TmsNetworkRetry.isTransient(new ProcessingException(new SocketException("Connection reset"))));
        assertTrue(TmsNetworkRetry.isTransient(new SocketTimeoutException("Read timed out")));
        assertTrue(TmsNetworkRetry.isTransient(new IOException("Error writing to server")));
        assertFalse(TmsNetworkRetry.isTransient(new ApiException(500, "server")));
    }
}
