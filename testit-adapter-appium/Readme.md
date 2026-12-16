# Test IT TMS adapter for Appium

![Test IT](https://raw.githubusercontent.com/testit-tms/adapters-python/master/images/banner.png)

Companion adapter for Appium / WebDriver sessions. Use it **together** with a framework adapter
and `testit-java-commons`. Lifecycle, adapter modes, sync-storage and metadata stay in the
framework adapter; this package attaches session artifacts and optional UI steps.

Cross-language contract: [docs/appium-companion-contract.md](../docs/appium-companion-contract.md).

## Supported runners

Works with **any** Java Test IT framework adapter: use `AppiumListener` and call `onFail()` from your failure hook.
Lifecycle, adapter modes, sync-storage, annotations and TMS upload stay in the framework adapter; this package only attaches session artifacts (and optional UI steps).

## Getting Started

### Installation

For **TMS 6.0+** use [JitPack](https://jitpack.io/#testit-tms/adapters-java).  
Coordinates: `com.github.testit-tms.adapters-java:testit-adapter-appium:<tag>` (e.g. `4.2.2-TMS-6.0`, or `[0,)` for latest).

#### Maven users

Add the JitPack repository and dependency to your project POM:

```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>

<dependency>
    <groupId>com.github.testit-tms.adapters-java</groupId>
    <artifactId>testit-adapter-appium</artifactId>
    <version>4.2.2-TMS-6.0</version>
    <scope>compile</scope>
</dependency>
```

#### Gradle users

Add the JitPack repository and dependency to your project build file:

```groovy
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
}

implementation "com.github.testit-tms.adapters-java:testit-adapter-appium:4.2.2-TMS-6.0"
```

Also add `testit-java-commons`, your framework adapter (`testit-adapter-<framework>`), and your Appium Java client.

## Usage

#### Maven users

1. Add dependencies to your project POM:

```xml
<properties>
    <adapter.version>4.2.2-TMS-6.0</adapter.version>
    <aspectj.version>1.9.22</aspectj.version>
</properties>
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>
<dependencies>
    <dependency>
        <groupId>com.github.testit-tms.adapters-java</groupId>
        <artifactId>testit-java-commons</artifactId>
        <version>${adapter.version}</version>
    </dependency>
    <dependency>
        <groupId>com.github.testit-tms.adapters-java</groupId>
        <artifactId>testit-adapter-framework</artifactId><!-- replace with your FW adapter -->
        <version>${adapter.version}</version>
    </dependency>
    <dependency>
        <groupId>com.github.testit-tms.adapters-java</groupId>
        <artifactId>testit-adapter-appium</artifactId>
        <version>${adapter.version}</version>
    </dependency>
    <!-- Framework runner, AspectJ (if required), Appium Java client — as in your project -->
</dependencies>
```

Configure AspectJ (if your framework adapter needs it) the same way as in that adapter’s README under [adapters-java](https://github.com/testit-tms/adapters-java).

#### Gradle users

```groovy
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
}

def adapterVersion = "4.2.2-TMS-6.0"

dependencies {
    testImplementation "com.github.testit-tms.adapters-java:testit-java-commons:$adapterVersion"
    // replace testit-adapter-framework with your FW adapter artifact
    testImplementation "com.github.testit-tms.adapters-java:testit-adapter-framework:$adapterVersion"
    testImplementation "com.github.testit-tms.adapters-java:testit-adapter-appium:$adapterVersion"
}
```

### Configuration

Settings are applied through the framework adapter / `testit-java-commons` (same `testit.properties` as for other Java adapters).

| Description                                                                                                                                                                                                                                                                                                                                                                                                                      | File property                     | Environment variable                       | System property                      |
|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------|--------------------------------------------|--------------------------------------|
| Location of the TMS instance                                                                                                                                                                                                                                                                                                                                                                                                     | url                               | TMS_URL                                    | tmsUrl                               |
| API secret key [How to getting API secret key?](https://github.com/testit-tms/.github/tree/main/configuration#privatetoken)                                                                                                                                                                                                                                                                                                      | privateToken                      | TMS_PRIVATE_TOKEN                          | tmsPrivateToken                      |
| ID of project in TMS instance [How to getting project ID?](https://github.com/testit-tms/.github/tree/main/configuration#projectid)                                                                                                                                                                                                                                                                                              | projectId                         | TMS_PROJECT_ID                             | tmsProjectId                         |
| ID of configuration in TMS instance [How to getting configuration ID?](https://github.com/testit-tms/.github/tree/main/configuration#configurationid)                                                                                                                                                                                                                                                                            | configurationId                   | TMS_CONFIGURATION_ID                       | tmsConfigurationId                   |
| ID of the created test run in TMS instance.<br/>It's necessary for **adapterMode** 0 or 1                                                                                                                                                                                                                                                                                                                                        | testRunId                         | TMS_TEST_RUN_ID                            | tmsTestRunId                         |
| Parameter for specifying the name of test run in TMS instance (**It's optional**). If it is not provided, it is created automatically                                                                                                                                                                                                                                                                                            | testRunName                       | TMS_TEST_RUN_NAME                          | tmsTestRunName                       |
| Tags for the test run (**It's optional**). Comma-separated or JSON array | testRunTags | TMS_TEST_RUN_TAGS | tmsTestRunTags |
| Links for the test run (**It's optional**). JSON array (`url` required; optional `title`, `description`, `type`). Applied on create / early merge at startup.<br/>**Link `type` values:** `Related` (default), `BlockedBy`, `Defect`, `Issue`, `Requirement`, `Repository` | testRunLinks | TMS_TEST_RUN_LINKS | tmsTestRunLinks |
| Adapter mode. Default value - 0. The adapter supports following modes:<br/>0 - in this mode, the adapter filters tests by test run ID and configuration ID, and sends the results to the test run<br/>1 - in this mode, the adapter sends all results to the test run without filtering or [with filtering CLI](#run-with-filter)<br/>2 - in this mode, the adapter creates a new test run and sends results to the new test run | adapterMode                       | TMS_ADAPTER_MODE                           | tmsAdapterMode                       |
| It enables/disables certificate validation (**It's optional**). Default value - true                                                                                                                                                                                                                                                                                                                                             | certValidation                    | TMS_CERT_VALIDATION                        | tmsCertValidation                    |
| It enables/disables TMS integration (**It's optional**). Default value - true                                                                                                                                                                                                                                                                                                                                                    | testIt                            | TMS_TEST_IT                                | tmsTestIt                            |
| Mode of automatic creation test cases (**It's optional**). Default value - false. The adapter supports following modes:<br/>true - in this mode, the adapter will create a test case linked to the created autotest (not to the updated autotest)<br/>false - in this mode, the adapter will not create a test case                                                                                                              | automaticCreationTestCases        | TMS_AUTOMATIC_CREATION_TEST_CASES          | tmsAutomaticCreationTestCases        |
| Mode of automatic updation links to test cases (**It's optional**). Default value - false. The adapter supports following modes:<br/>true - in this mode, the adapter will update links to test cases<br/>false - in this mode, the adapter will not update link to test cases                                                                                                                                                   | automaticUpdationLinksToTestCases | TMS_AUTOMATIC_UPDATION_LINKS_TO_TEST_CASES | tmsAutomaticUpdationLinksToTestCases |
| Mode of import type selection when launching autotests (**It's optional**). Default value - false. The adapter supports following modes:<br/>true - in this mode, the adapter will create/update each autotest in real time<br/>false - in this mode, the adapter will create/update multiple autotests                                                                                                                           | importRealtime                    | TMS_IMPORT_REALTIME                        | tmsImportRealtime                    |
| Name of the configuration file If it is not provided, it is used default file name (**It's optional**)                                                                                                                                                                                                                                                                                                                           | -                                 | TMS_CONFIG_FILE                            | tmsConfigFile                        |
| Selected sync-storage port, 49152 by default (**It's optional**)                                                                                                                                                                                                                                                                                                                           | syncStoragePort                                 | SYNC_STORAGE_PORT                            | syncStoragePort                        |

#### File

Create **testit.properties** file in the resource directory of the project:
``` 
url=URL
privateToken=USER_PRIVATE_TOKEN
projectId=PROJECT_ID
configurationId=CONFIGURATION_ID
testRunId=TEST_RUN_ID
testRunName=TEST_RUN_NAME
adapterMode=ADAPTER_MODE
automaticCreationTestCases=AUTOMATIC_CREATION_TEST_CASES
automaticUpdationLinksToTestCases=AUTOMATIC_UPDATION_LINKS_TO_TEST_CASES
certValidation=CERT_VALIDATION
importRealtime=IMPORT_REALTIME
testIt=TEST_IT
```

#### Examples

##### Gradle
```
gradle test -DtmsUrl=http://localhost:8080 -DtmsPrivateToken=Token -DtmsProjectId=f5da5bab-380a-4382-b36f-600083fdd795 -DtmsConfigurationId=3a14fa45-b54e-4859-9998-cc502d4cc8c6
-DtmsAdapterMode=0 -DtmsTestRunId=a17269da-bc65-4671-90dd-d3e3da92af80 -DtmsTestRunName=Regress -DtmsAutomaticCreationTestCases=true -DtmsAutomaticUpdationLinksToTestCases=true 
-DtmsCertValidation=true -DtmsImportRealtime=true -DtmsTestIt=true
```

##### Maven
```
maven test -DtmsUrl=http://localhost:8080 -DtmsPrivateToken=Token -DtmsProjectId=f5da5bab-380a-4382-b36f-600083fdd795 -DtmsConfigurationId=3a14fa45-b54e-4859-9998-cc502d4cc8c6
-DtmsAdapterMode=0 -DtmsTestRunId=a17269da-bc65-4671-90dd-d3e3da92af80 -DtmsTestRunName=Regress -DtmsAutomaticCreationTestCases=true -DtmsAutomaticUpdationLinksToTestCases=true 
-DtmsCertValidation=true -DtmsImportRealtime=true -DtmsTestIt=true
```

If you want to enable debug mode then
see [How to enable debug logging?](https://github.com/testit-tms/adapters-java/tree/main/testit-java-commons)

If you want to add attachment for a failed test then
see [How to add an attachment for a failed test?](https://github.com/testit-tms/adapters-java/tree/main/testit-java-commons)

#### Run with filter
To create filter by autotests you can use the Test IT CLI (use adapterMode 1 for run with filter).
Set `--framework` to the CLI id for your runner (see Test IT CLI docs).

##### Gradle
```
$ export TMS_TOKEN=<YOUR_TOKEN>
$ testit autotests_filter 
  --url https://tms.testit.software \
  --configuration-id 5236eb3f-7c05-46f9-a609-dc0278896464 \
  --testrun-id 6d4ac4b7-dd67-4805-b879-18da0b89d4a8 \
  --framework <your-cli-framework-id> \
  --output tmp/filter.txt

$ gradle test -DtmsTestRunId=6d4ac4b7-dd67-4805-b879-18da0b89d4a8 -DtmsAdapterMode=1 $(cat tmp/filter.txt)
```

##### Maven
```
$ export TMS_TOKEN=<YOUR_TOKEN>
$ testit autotests_filter 
  --url https://tms.testit.software \
  --configuration-id 5236eb3f-7c05-46f9-a609-dc0278896464 \
  --testrun-id 6d4ac4b7-dd67-4805-b879-18da0b89d4a8 \
  --framework <your-cli-framework-id> \
  --output tmp/filter.txt

$ maven test -DtmsTestRunId=6d4ac4b7-dd67-4805-b879-18da0b89d4a8 -DtmsAdapterMode=1 $(cat tmp/filter.txt)
```

### AppiumListener

```java
import ru.testit.appium.AppiumListener;
import ru.testit.appium.LogType;

AppiumListener listener = new AppiumListener()
        .saveScreenshots(true)
        .savePageSource(true)
        .includeAppiumSteps(false)
        .saveLogs(LogType.DRIVER, Level.ALL);

listener.setDriver(driver);

try {
    listener.beforeCommand("tap login");
    try {
        // driver interaction
        listener.afterCommand(true, null);
    } catch (RuntimeException error) {
        listener.afterCommand(false, error);
        throw error;
    }
} catch (RuntimeException error) {
    listener.onFail();
    throw error;
}
```

| Method | Description |
|--------|-------------|
| `saveScreenshots(true)` | Attach PNG screenshot on `onFail()` |
| `savePageSource(true)` | Attach page / XML source on `onFail()` |
| `saveLogs(LogType, Level)` | Attach driver logs on `onFail()` when supported |
| `includeAppiumSteps(true)` | Enable `beforeCommand` / `afterCommand` UI steps |
| `setDriver(driver)` | Bind session (also stored in `AppiumDriverHolder`) |
| `onFail()` | Attach configured artifacts |

### Appium UI steps

`includeAppiumSteps(true)` only **allows** UI steps. There is no automatic interception of
driver commands: call `beforeCommand(title)` / `afterCommand(passed, error)` around an interaction.

### Framework steps (runner adapter)

You can also create steps via the framework adapter (for example `@Step`). This companion
does not replace them — both can be used together (framework step wrapping Appium `beforeCommand`).

See your framework adapter and [testit-java-commons](https://github.com/testit-tms/adapters-java/tree/main/testit-java-commons) for step APIs.

### Annotations

Use annotations from the framework adapter / commons (`ExternalId`, `WorkItemIds`, `Step`, …).

See [adapters-java](https://github.com/testit-tms/adapters-java) and [testit-java-commons](https://github.com/testit-tms/adapters-java/tree/main/testit-java-commons).

### Examples

#### Simple test

Lifecycle annotations come from the framework adapter; the companion only wraps the session:

```java
@ExternalId("appium_example")
void example() {
    listener.beforeCommand("open page");
    try {
        driver.get("https://testit.software/");
        listener.afterCommand(true, null);
    } catch (RuntimeException error) {
        listener.afterCommand(false, error);
        listener.onFail();
        throw error;
    }
}
```

Sample tests in this module: [`SampleTests`](src/test/java/ru/testit/samples/SampleTests.java)
(excluded from default `gradle test`; requires Appium Server + Chromium driver; CI sample uses one of the framework adapters).

# Contributing

You can help to develop the project. Any contributions are **greatly appreciated**.

* If you have suggestions for adding or removing projects, feel free
  to [open an issue](https://github.com/testit-tms/adapters-java/issues/new) to discuss it, or create a direct pull
  request after you edit the *README.md* file with necessary changes.
* Make sure to check your spelling and grammar.
* Create individual PR for each suggestion.
* Read the [Code Of Conduct](https://github.com/testit-tms/adapters-java/blob/main/CODE_OF_CONDUCT.md) before posting
  your first idea as well.

# License

Distributed under the Apache-2.0 License.
See [LICENSE](https://github.com/testit-tms/adapters-java/blob/main/LICENSE.md) for more information.
