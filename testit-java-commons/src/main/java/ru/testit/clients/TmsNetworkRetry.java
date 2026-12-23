package ru.testit.clients;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.testit.adaptersapi.invoker.ApiException;

import java.io.IOException;
import java.util.concurrent.Callable;

final class TmsNetworkRetry {
    private static final Logger LOGGER = LoggerFactory.getLogger(TmsNetworkRetry.class);
    private static final int MAX_ATTEMPTS = 15;
    private static final long[] BACKOFF_MS = {
            1000L, 2000L, 4000L, 4000L, 4000L, 4000L, 4000L,
            4000L, 4000L, 4000L, 4000L, 4000L, 4000L, 4000L
    };

    private TmsNetworkRetry() {
    }

    static <T> T call(String operation, Callable<T> action) throws ApiException {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.call();
            } catch (ApiException e) {
                throw e;
            } catch (Exception e) {
                if (!isTransient(e) || attempt >= MAX_ATTEMPTS) {
                    if (e instanceof RuntimeException) {
                        throw (RuntimeException) e;
                    }
                    throw new ApiException(e);
                }
                long delayMs = BACKOFF_MS[attempt - 1];
                LOGGER.warn("TMS {} failed (attempt {}/{}): {}: {}; retry in {}ms",
                        operation, attempt, MAX_ATTEMPTS, e.getClass().getSimpleName(), e.getMessage(), delayMs);
                sleep(delayMs);
            }
        }
    }

    static boolean isTransient(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof IOException) {
                return true;
            }
        }
        return false;
    }

    private static void sleep(long delayMs) throws ApiException {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(e);
        }
    }
}
