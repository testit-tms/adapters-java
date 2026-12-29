package ru.testit.writers.helpers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.testit.adaptersapi.model.AutoTestResultsForTestRunModel;
import ru.testit.clients.ClientConfiguration;
import ru.testit.clients.ITmsApiClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BulkAutotestHelperBatchingTest {

    private static final String RUN_ID = "5819479d-e38b-40d0-9e35-c5b2dab50158";

    private ITmsApiClient apiClient;
    private ClientConfiguration config;
    private BulkAutotestHelper helper;

    @BeforeEach
    void setUp() throws Exception {
        apiClient = mock(ITmsApiClient.class);
        config = mock(ClientConfiguration.class);
        when(config.getTestRunId()).thenReturn(RUN_ID);
        when(apiClient.sendTestResults(anyString(), anyList())).thenReturn(Collections.emptyList());
        helper = new BulkAutotestHelper(apiClient, config);
    }

    @Test
    void addTestRunResultOnly_whenDuplicateExternalIdsAllowed_sendsChunksOfParameterizedResults() throws Exception {
        when(config.shouldAllowDuplicateExternalIdsInSendTestResults()).thenReturn(true);
        List<List<AutoTestResultsForTestRunModel>> sentBatches = new ArrayList<>();
        when(apiClient.sendTestResults(anyString(), anyList())).thenAnswer(invocation -> {
            sentBatches.add(new ArrayList<>(invocation.getArgument(1)));
            return Collections.emptyList();
        });

        for (int i = 0; i < 250; i++) {
            Map<String, String> parameters = new HashMap<>();
            parameters.put("case", String.valueOf(i));
            helper.addTestRunResultOnly(result("parameterized-test", parameters));
        }
        helper.teardown();

        assertEquals(3, sentBatches.size());
        assertEquals(100, sentBatches.get(0).size());
        assertEquals(100, sentBatches.get(1).size());
        assertEquals(50, sentBatches.get(2).size());
        for (int i = 0; i < 250; i++) {
            AutoTestResultsForTestRunModel sent = sentBatches.get(i / 100).get(i % 100);
            assertEquals("parameterized-test", sent.getAutoTestExternalId());
            assertEquals(String.valueOf(i), sent.getParameters().get("case"));
        }
    }

    @Test
    void addTestRunResultOnly_whenDuplicateExternalIdsNotAllowed_keepsOneResultPerRequest() throws Exception {
        helper.addTestRunResultOnly(result("same-test", null));
        helper.addTestRunResultOnly(result("same-test", null));
        helper.addTestRunResultOnly(result("same-test", null));
        helper.teardown();

        verify(apiClient, times(3)).sendTestResults(anyString(), anyList());
    }

    private static AutoTestResultsForTestRunModel result(String externalId, Map<String, String> parameters) {
        AutoTestResultsForTestRunModel model = new AutoTestResultsForTestRunModel();
        model.setAutoTestExternalId(externalId);
        model.setConfigurationId(UUID.randomUUID());
        model.setParameters(parameters);
        return model;
    }
}
