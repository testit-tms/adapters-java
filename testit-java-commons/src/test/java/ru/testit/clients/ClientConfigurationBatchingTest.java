package ru.testit.clients;

import org.junit.jupiter.api.Test;
import ru.testit.properties.AppProperties;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientConfigurationBatchingTest {

    @Test
    void allowDuplicateExternalIdsInSendTestResults_defaultsToFalse() {
        ClientConfiguration config = new ClientConfiguration(new Properties());

        assertFalse(config.shouldAllowDuplicateExternalIdsInSendTestResults());
    }

    @Test
    void allowDuplicateExternalIdsInSendTestResults_readsTrueFromProperties() {
        Properties properties = new Properties();
        properties.setProperty(AppProperties.ALLOW_DUPLICATE_EXTERNAL_IDS_IN_SEND_TEST_RESULTS, "true");
        ClientConfiguration config = new ClientConfiguration(properties);

        assertTrue(config.shouldAllowDuplicateExternalIdsInSendTestResults());
    }
}
