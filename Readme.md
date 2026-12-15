# TestIT Java Integrations
The repository contains new versions of adaptors for JVM-based test frameworks.

## Compatibility

| Test IT | Cucumber      | Cucumber8     | JBehave       | JUnit         | JUnit6        | TestNG        |
|---------|---------------|---------------|---------------|---------------|---------------|---------------|
| 3.5     | 1.1           | -             | 1.1           | 1.1           | -             | 1.1           |
| 4.0     | 1.2           | -             | 1.2           | 1.2           | -             | 1.2           |
| 4.5     | 1.5           | -             | 1.5           | 1.5           | -             | 1.5           |
| 4.6     | 1.6           | -             | 1.6           | 1.6           | -             | 1.6           |
| 5.0     | 2.3           | -             | 2.3           | 2.3           | -             | 2.3           |
| 5.2     | 2.4           | -             | 2.4           | 2.4           | -             | 2.4           |
| 5.2.2   | 2.5           | -             | 2.5           | 2.5           | -             | 2.5           |
| 5.3     | 2.6.2-TMS-5.3 | -             | 2.6.2-TMS-5.3 | 2.6.2-TMS-5.3 | -             | 2.6.2-TMS-5.3 |
| 5.4     | 2.7.3-TMS-5.4 | -             | 2.7.3-TMS-5.4 | 2.7.3-TMS-5.4 | -             | 2.7.3-TMS-5.4 |
| 5.5     | 2.8.1-TMS-5.5 | -             | 2.8.1-TMS-5.5 | 2.8.1-TMS-5.5 | -             | 2.8.1-TMS-5.5 |
| 5.6     | 2.9.1-TMS-5.6 | -             | 2.9.1-TMS-5.6 | 2.9.1-TMS-5.6 | -             | 2.9.1-TMS-5.6 |
| 5.7     | 3.0.0-TMS-5.7 | -             | 3.0.0-TMS-5.7 | 3.0.0-TMS-5.7 | -             | 3.0.0-TMS-5.7 |
| 5.8     | 3.2.0-TMS-5.8 | -             | 3.2.0-TMS-5.8 | 3.2.0-TMS-5.8 | 4.1.9-TMS-5.8 | 3.2.0-TMS-5.8 |
| 6.0     | 4.2.0-TMS-6.0 | 4.2.0-TMS-6.0 | 4.2.0-TMS-6.0 | 4.2.0-TMS-6.0 | 4.2.0-TMS-6.0 | 4.2.0-TMS-6.0 |
| Cloud   | 3.0.0  +      | 4.2.4  +      | 3.0.0  +      | 3.0.0  +      | 4.2.2  +      | 3.0.0  +      |

1. For current versions, see the releases tab. 
2. Starting with 5.2, we have added a TMS postscript, which means that the utility is compatible with a specific enterprise version. 
3. If you are in doubt about which version to use, check with the support staff: support@testit.software or https://help.testit.software/help

## Install (TMS 6.0+)

For **TMS 6.0+** adapter versions use [JitPack](https://jitpack.io/#testit-tms/adapters-java).  
Coordinates: `com.github.testit-tms.adapters-java:<module>:<tag>`  
(replace `<module>` / `<tag>`, e.g. `testit-adapter-junit5` / `4.2.2-TMS-6.0`).

### Gradle (Kotlin DSL)

```kotlin
repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
}

dependencies {
    implementation("com.github.testit-tms.adapters-java:testit-adapter-junit5:4.2.2-TMS-6.0")
}
```

### Gradle (Groovy)

```groovy
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
}

dependencies {
    implementation 'com.github.testit-tms.adapters-java:testit-adapter-junit5:4.2.2-TMS-6.0'
}
```

### Maven

```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>

<dependencies>
  <dependency>
    <groupId>com.github.testit-tms.adapters-java</groupId>
    <artifactId>testit-adapter-junit5</artifactId>
    <version>4.2.2-TMS-6.0</version>
  </dependency>
</dependencies>
```

Supported test frameworks :
 1. [TestNG](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-testng)
 2. [Junit4](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-junit4)
 3. [Junit5](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-junit5)
 4. [Junit6](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-junit6)
 5. [Cucumber4](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-cucumber4)
 6. [Cucumber5](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-cucumber5)
 7. [Cucumber6](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-cucumber6)
 8. [Cucumber7](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-cucumber7)
 9. [Cucumber8](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-cucumber8)
 10. [JBehave](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-jbehave)
 11. [Selenide](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-selenide)
 12. [Appium](https://github.com/testit-tms/adapters-java/tree/main/testit-adapter-appium)


## What's new in 3.0.0?

- New logic with a fix for test results loading
- Added sync-storage subprocess usage for worker synchronization on port **49152** by defailt.
- importRealtime=false is a default mode (previously true)

### How to run 3.0+ locally?

You can change nothing, it's full compatible with previous versions of adapters for local run on all OS.

### How to run in an isolated environment?

The adapter tries to download the correct sync-storage version from GitHub. If that is not possible, prepare the sync-storage binary yourself:

1. Find the sync-storage version for your adapter release: check out the release tag and look for the `SYNC_STORAGE_VERSION` value. You can use our [script](https://github.com/testit-tms/adapters-java/blob/main/scripts/get_version.sh).

2. Download the correct binary for your OS and version from our [release page](https://github.com/testit-tms/sync-storage-public/releases).

3. Place the downloaded binary at `./build/.caches/syncstorage-v0.3.3-windows_amd64.exe` in your test project (the version in the filename is an example).

4. Run your tests as usual; the adapter will pick up and run the version specified in `SYNC_STORAGE_VERSION`.

### How to run 3.0+ with CI/CD?

For CI/CD pipelines, we recommend starting the sync-storage instance before the adapter and waiting for its completion within the same job.

(Java adapters right now is not adapted for running with `adapterMode: 2` in CI/CD environments) 

There is a guide how to do everything with `adapterMode` `1` or `0`:

You can see how we implement this [here.](https://github.com/testit-tms/adapters-js/tree/main/.github/workflows/test.yml#143) 

- to get the latest version of sync-storage, please use our [script](https://github.com/testit-tms/adapters-js/tree/main/scripts/curl_last_version.sh)

- To download a specific version of sync-storage, use our [script](https://github.com/testit-tms/adapters-js/tree/main/scripts/get_sync_storage.sh) and pass the desired version number as the first parameter. Sync-storage will be downloaded as `.caches/syncstorage-linux-amd64`

1. Create an empty test run using `testit-cli` or use an existing one, and save the `testRunId`.
1.1 (alternative) You can use `curl + jq` to create empty test run, there is an example for github actions:

```bash
mkdir -p "$(dirname "${{ env.TEMP_FILE }}")"
BASE_URL="${{ env.TMS_URL }}"
BASE_URL="${BASE_URL%/}"
BODY=$(jq -nc \
    --arg projectId "${{ env.TMS_PROJECT_ID }}" \
    --arg name "${{ env.TMS_TEST_RUN_NAME }}" \
    '{projectId: $projectId, name: $name}')

curl -sS -f -X POST "${BASE_URL}/api/v2/testRuns" \
    -H "accept: application/json" \
    -H "Content-Type: application/json" \
    -H "Authorization: PrivateToken ${{ env.TMS_PRIVATE_TOKEN }}" \
    -d "$BODY" \
    | jq -er '.id' > "${{ env.TEMP_FILE }}"

echo "TMS_TEST_RUN_ID=$(<${{ env.TEMP_FILE }})" >> $GITHUB_ENV
echo "TMS_TEST_RUN_ID=$(<${{ env.TEMP_FILE }})" >> .env
export TMS_TEST_RUN_ID=$(<${{ env.TEMP_FILE }})
```

2. Start **sync-storage** with the correct parameters as a background process (alternatives to nohup can be used). Stream the log output to the `service.log` file:
```bash
nohup .caches/syncstorage-linux-amd64 --testRunId ${{ env.TMS_TEST_RUN_ID }} --port 49152 \
    --baseURL ${{ env.TMS_URL }} --privateToken ${{ env.TMS_PRIVATE_TOKEN }}  > service.log 2>&1 & 
```
3. Start the adapter using adapterMode=1 or adapterMode=0 for the selected testRunId.
4. Wait for sync-storage to complete background jobs. If the process already exited after Work X, `/health` fails and that is OK — do not treat `Connection refused` as a job failure:
```bash
if curl -sf --connect-timeout 2 --max-time 3 http://127.0.0.1:49152/health >/dev/null; then
  curl -sf --max-time 100 \
    "http://127.0.0.1:49152/wait-completion?testRunId=${{ env.TMS_TEST_RUN_ID }}" \
    && echo "wait-completion: ok" \
    || echo "wait-completion: sync-storage closed during wait (OK if Work X already finished)"
else
  echo "sync-storage already stopped — skip wait-completion"
fi
```
5. You can read the sync-storage logs from the service.log file.


# 🚀 Warning
Since 2.2.0 version:
- If value from @WorkItemId annotation not found in TMS then test result will NOT be uploaded.
