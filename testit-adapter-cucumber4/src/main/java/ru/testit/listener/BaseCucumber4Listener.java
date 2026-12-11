package ru.testit.listener;

import cucumber.api.*;
import cucumber.api.event.*;
import gherkin.ast.*;
import gherkin.pickles.PickleTag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.testit.models.*;
import ru.testit.services.Adapter;
import ru.testit.services.AdapterManager;
import ru.testit.services.Utils;

import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class BaseCucumber4Listener implements ConcurrentEventListener {
    private static final Logger log = LoggerFactory.getLogger(BaseCucumber4Listener.class);
    /** Main container UUIDs to finalize once per Cucumber run (bulk import); supports parallel threads. */
    private static final Set<String> MAIN_UUIDS_PENDING_FINALIZE = ConcurrentHashMap.newKeySet();
    /** Class container UUIDs to stop once per run (avoid O(n^2) writeClass on every scenario when importRealtime=true). */
    private static final Set<String> CLASS_UUIDS_PENDING_FINALIZE = ConcurrentHashMap.newKeySet();
    private final AdapterManager adapterManager;

    private final ThreadLocal<String> launcherUUID = ThreadLocal.withInitial(() -> UUID.randomUUID().toString());
    private final ThreadLocal<String> classUUID = ThreadLocal.withInitial(() -> UUID.randomUUID().toString());

    private final ConcurrentHashMap<String, String> scenarioUuids = new ConcurrentHashMap<>();
    private final ScenarioParser scenarioParser = new ScenarioParser();

    private final ThreadLocal<Feature> currentFeature = new InheritableThreadLocal<>();
    private final ThreadLocal<String> currentFeatureFile = new InheritableThreadLocal<>();
    private final ThreadLocal<TestCase> currentTestCase = new InheritableThreadLocal<>();
    private final ThreadLocal<Boolean> forbidTestCaseStatusChange = new InheritableThreadLocal<>();

    private final EventHandler<TestRunStarted> testRunStartedEventHandler = this::handleTestRunStartedHandler;
    private final EventHandler<TestRunFinished> testRunFinishedEventHandler = this::handleTestRunFinishedHandler;
    private final EventHandler<TestSourceRead> featureStartedEventHandler = this::handleFeatureStartedHandler;
    private final EventHandler<TestCaseStarted> caseStartedEventHandler = this::testStarted;
    private final EventHandler<TestCaseFinished> caseFinishedEventHandler = this::testFinished;
    private final EventHandler<TestStepStarted> stepStartedEventHandler = this::stepStarted;
    private final EventHandler<TestStepFinished> stepFinishedEventHandler = this::stepFinished;
    private final EventHandler<WriteEvent> writeEventHandler = this::handleWriteEvent;
    private final EventHandler<EmbedEvent> embedEventHandler = this::handleEmbedEvent;

    private static final String CUCUMBER_WORKING_DIR = Paths.get("").toUri().toString();

    @SuppressWarnings("unused")
    public BaseCucumber4Listener() {
        this(Adapter.getAdapterManager());
    }

    public BaseCucumber4Listener(AdapterManager adapterManager) {
        this.adapterManager = adapterManager;
    }

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestSourceRead.class, featureStartedEventHandler);
        publisher.registerHandlerFor(TestRunStarted.class, testRunStartedEventHandler);
        publisher.registerHandlerFor(TestRunFinished.class, testRunFinishedEventHandler);

        publisher.registerHandlerFor(TestCaseStarted.class, caseStartedEventHandler);
        publisher.registerHandlerFor(TestCaseFinished.class, caseFinishedEventHandler);

        publisher.registerHandlerFor(TestStepStarted.class, stepStartedEventHandler);
        publisher.registerHandlerFor(TestStepFinished.class, stepFinishedEventHandler);

        publisher.registerHandlerFor(WriteEvent.class, writeEventHandler);
        publisher.registerHandlerFor(EmbedEvent.class, embedEventHandler);
    }

    public void handleTestRunStartedHandler(TestRunStarted event) {
        MAIN_UUIDS_PENDING_FINALIZE.clear();
        CLASS_UUIDS_PENDING_FINALIZE.clear();
        adapterManager.startTests();
    }

    public void handleTestRunFinishedHandler(TestRunFinished event) {
        for (String uuid : new ArrayList<>(CLASS_UUIDS_PENDING_FINALIZE)) {
            adapterManager.stopClassContainer(uuid);
        }
        CLASS_UUIDS_PENDING_FINALIZE.clear();
        for (String uuid : new ArrayList<>(MAIN_UUIDS_PENDING_FINALIZE)) {
            adapterManager.stopMainContainer(uuid);
        }
        MAIN_UUIDS_PENDING_FINALIZE.clear();
    }

    public void handleFeatureStartedHandler(TestSourceRead event) {
        scenarioParser.addScenarioEvent(event.uri, event);
    }

    public void testStarted(final TestCaseStarted event) {
        final MainContainer mainContainer = new MainContainer()
                .setUuid(launcherUUID.get());

        adapterManager.startMainContainer(mainContainer);
        MAIN_UUIDS_PENDING_FINALIZE.add(launcherUUID.get());

        final ClassContainer classContainer = new ClassContainer()
                .setUuid(classUUID.get());

        adapterManager.startClassContainer(launcherUUID.get(), classContainer);
        CLASS_UUIDS_PENDING_FINALIZE.add(classUUID.get());

        currentFeatureFile.set(event.testCase.getUri());
        currentFeature.set(scenarioParser.getFeature(currentFeatureFile.get()));
        currentTestCase.set(event.getTestCase());
        forbidTestCaseStatusChange.set(false);

        final ScenarioDefinition scenarioDefinition =
                scenarioParser.getScenarioDefinition(currentFeatureFile.get(), currentTestCase.get().getLine());

        Map<String, String> parameters = new HashMap<>();

        if (scenarioDefinition instanceof ScenarioOutline) {
            parameters =
                    getParameters((ScenarioOutline) scenarioDefinition, currentTestCase.get());
        }

        final Deque<PickleTag> tags = new LinkedList<>(currentTestCase.get().getTags());

        final Feature feature = currentFeature.get();
        final TagParser tagParser = new TagParser(feature, currentTestCase.get(), tags, parameters);

        final String featureName = feature.getName();
        final String uuid = getTestCaseUuid(currentTestCase.get());
        final String scenarioName = currentTestCase.get().getName();

        final TestResult result = new TestResult()
                .setUuid(uuid)
                .setMainContainerUuid(launcherUUID.get())
                .setExternalId(tagParser.getExternalIdValue())
                .setName(tagParser.getDisplayNameValue())
                .setTitle(tagParser.getTitleValue())
                .setDescription(tagParser.getDescriptionValue())
                .setWorkItemIds(tagParser.getWorkItemIdList())
                .setClassName(featureName)
                .setLabels(tagParser.getScenarioLabels())
                .setTags(tagParser.getScenarioTags())
                .setLayer(tagParser.getLayerValue())
                .setLinkItems(tagParser.getScenarioLinks())
                .setParameters(parameters)
                .setExternalKey(scenarioName);

        final String description = Stream.of(feature.getDescription(), scenarioDefinition.getDescription())
                .filter(Objects::nonNull)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining("\n"));

        if (!description.isEmpty()) {
            result.setDescription(description);
        }

        adapterManager.scheduleTestCase(result);
        adapterManager.startTestCase(getTestCaseUuid(currentTestCase.get()));
        adapterManager.updateClassContainer(classUUID.get(),
                container -> container.getChildren().add(uuid));
    }

    public Map<String, String> getParameters(
            final ScenarioOutline scenarioOutline, final TestCase localCurrentTestCase
    ) {
        final Optional<Examples> examplesBlock =
                scenarioOutline.getExamples().stream()
                        .filter(example -> example.getTableBody().stream()
                                .anyMatch(row -> row.getLocation().getLine() == localCurrentTestCase.getLine())
                        ).findFirst();

        if (examplesBlock.isPresent()) {

            final Optional<TableRow> rowO = examplesBlock.get().getTableBody().stream()
                    .filter(example -> example.getLocation().getLine() == localCurrentTestCase.getLine())
                    .findFirst();
            if (!rowO.isPresent()) {
                log.error("TableRow is not present");
                throw new AssertionError();
            }
            TableRow row = rowO.get();
            final Map<String, String> parameters = new HashMap<>();

            IntStream.range(0, examplesBlock.get().getTableHeader().getCells().size()).forEach(index -> {
                final String name = examplesBlock.get().getTableHeader().getCells().get(index).getValue();
                final String value = row.getCells().get(index).getValue();
                parameters.put(name, value);
            });
            return parameters;

        } else {
            return Collections.emptyMap();
        }
    }

    public void testFinished(final TestCaseFinished event) {
        final String uuid = getTestCaseUuid(event.getTestCase());
        Throwable throwable = event.result.getError();
        if (throwable != null) {
            adapterManager.updateTestCase(
                    uuid,
                    testResult -> testResult.setThrowable(throwable)
            );
        }
        adapterManager.stopTestCase(uuid);
    }

    public void stepStarted(final TestStepStarted event) {
        if (event.testStep instanceof PickleStepTestStep) {
            final PickleStepTestStep pickleStep = (PickleStepTestStep) event.testStep;
            final String stepKeyword = Optional.ofNullable(
                    scenarioParser.getAction(currentFeatureFile.get(), pickleStep.getStepLine())
            ).orElse("UNDEFINED");

            final StepResult stepResult = new StepResult()
                    .setTitle(String.format("%s %s", stepKeyword, pickleStep.getPickleStep().getText()))
                    .setStart(System.currentTimeMillis());

            adapterManager.startStep(getTestCaseUuid(currentTestCase.get()), getStepUuid(pickleStep), stepResult);
        } else if (event.testStep instanceof HookTestStep) {
            initHook((HookTestStep) event.testStep);
        }
    }

    public void stepFinished(final TestStepFinished event) {
        if (event.testStep instanceof HookTestStep) {
            handleHookStep(event);
        } else {
            handlePickleStep(event);
        }
    }

    public void handleHookStep(final TestStepFinished event) {
        final HookTestStep hookStep = (HookTestStep) event.testStep;
        final String uuid = getHookStepUuid(hookStep);
        final FixtureResult fixtureResult = new FixtureResult()
                .setItemStatus(convertStatus(event.result));

        if (!ItemStatus.PASSED.equals(fixtureResult.getItemStatus())) {
            final TestResult testResult = new TestResult().setItemStatus(convertStatus(event.result));
            Throwable throwable = event.result.getError();
            if (throwable != null) {
                testResult.setThrowable(throwable);
            }

            final String errorMessage = event.result.getError() == null ? hookStep.getHookType()
                    .name() + " is failed." : hookStep.getHookType()
                    .name() + " is failed: " + event.result.getError().getLocalizedMessage();

            Adapter.addMessage(errorMessage);

            if (hookStep.getHookType() == HookType.Before) {
                testResult.setItemStatus(ItemStatus.SKIPPED);
                updateTestCaseStatus(testResult.getItemStatus());
                forbidTestCaseStatusChange.set(true);
            }

            fixtureResult.setItemStatus(testResult.getItemStatus());
        }

        adapterManager.updateFixture(uuid, result -> result.setItemStatus(fixtureResult.getItemStatus()));
        adapterManager.stopFixture(uuid);
    }

    public void handlePickleStep(final TestStepFinished event) {
        final ItemStatus stepStatus = convertStatus(event.result);

        if (event.result.getStatus() == Result.Type.UNDEFINED) {
            updateTestCaseStatus(ItemStatus.PASSED);

            adapterManager.updateTestCase(getTestCaseUuid(currentTestCase.get()), scenarioResult ->
                    scenarioResult
                            .setThrowable(new IllegalStateException("Undefined Step. Please add step definition")));
        } else {
            updateTestCaseStatus(stepStatus);
        }

        if (!ItemStatus.PASSED.equals(stepStatus) && stepStatus != null) {
            forbidTestCaseStatusChange.set(true);
        }

        adapterManager.updateStep(getStepUuid((PickleStepTestStep) event.testStep),
                stepResult -> stepResult.setItemStatus(stepStatus));
        adapterManager.stopStep(getStepUuid((PickleStepTestStep) event.testStep));
    }

    public void handleEmbedEvent(final EmbedEvent event) {
        Adapter.addAttachments("Screenshot", new String(event.data));
    }

    public void initHook(final HookTestStep hook) {
        final FixtureResult hookResult = new FixtureResult()
                .setTitle(hook.getCodeLocation())
                .setStart(System.currentTimeMillis())
                .setParent(getTestCaseUuid(currentTestCase.get()));

        if (hook.getHookType() == HookType.Before) {
            adapterManager.startPrepareFixtureEachTest(getClassContainerUuid(), getHookStepUuid(hook), hookResult);
        } else {
            adapterManager.startTearDownFixtureEachTest(getClassContainerUuid(), getHookStepUuid(hook), hookResult);
        }
    }

    public void handleWriteEvent(final WriteEvent event) {
        Adapter.addAttachments(Objects.toString(event.text), "Output.txt");
    }

    public void updateTestCaseStatus(final ItemStatus status) {
        if (!Boolean.TRUE.equals(forbidTestCaseStatusChange.get())) {
            adapterManager.updateTestCase(getTestCaseUuid(currentTestCase.get()),
                    result -> result.setItemStatus(status));
        }
    }

    public String getTestCaseUuid(final TestCase testCase) {
        return scenarioUuids.computeIfAbsent(getId(testCase), it -> UUID.randomUUID().toString());
    }

    public String getTestCaseUri(final TestCase testCase) {
        final String testCaseUri = testCase.getUri();
        if (testCaseUri.startsWith(CUCUMBER_WORKING_DIR)) {
            return testCaseUri.substring(CUCUMBER_WORKING_DIR.length());
        }
        return testCaseUri;
    }

    public String getId(final TestCase testCase) {
        final String testCaseLocation = getTestCaseUri(testCase) + ":" + testCase.getLine();
        return Utils.getHash(testCaseLocation);
    }

    public String getClassContainerUuid() {
        return classUUID.get();
    }

    public String getStepUuid(final PickleStepTestStep step) {
        final String stepPath = currentFeature.get().getName() + currentTestCase.get().getName()
                + step.getPickleStep().getText() + step.getStepLine();
        return Utils.getHash(stepPath);
    }

    public String getHookStepUuid(final HookTestStep step) {
        final String stepPath = currentFeature.get().getName() + currentTestCase.get().getName()
                + step.getHookType().toString() + step.getCodeLocation();
        return Utils.getHash(stepPath);
    }

    public ItemStatus convertStatus(final Result testCaseResult) {
        switch (testCaseResult.getStatus()) {
            case FAILED:
                return ItemStatus.FAILED;
            case PASSED:
                return ItemStatus.PASSED;
            case SKIPPED:
            case PENDING:
                return ItemStatus.SKIPPED;
            case AMBIGUOUS:
            case UNDEFINED:
            default:
                return null;
        }
    }
}
