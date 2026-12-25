package ru.testit.syncstorage;

import jakarta.annotation.Nonnull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.testit.services.AdapterManager;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;


public class SyncStorageRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(
            SyncStorageRunner.class
    );
    public static final int CONNECT_TIMEOUT = 30000;
    static final int DEFAULT_PORT_MAX_BUMP = 10;
    static final int WAIT_COMPLETION_TIMEOUT_MS = 120_000;

    enum PortAction {
        START_NEW,
        ATTACH,
        TRY_NEXT
    }

    private Process syncStorageProcess;

    private final String testRunId;

    /** Preferred port from config; {@link #port} may bump on foreign testRunId. */
    private final int preferredPort;

    /** Effective port used for HTTP and --port. */
    private String port;

    private final String baseURL;

    private final String privateToken;

    private final String executablePath;

    private String workerPid;

    private boolean isMaster = false;
    private boolean isAlreadyInProgress = false;
    // running in process
    private boolean isRunning = false;
    // running outside of this process
    private boolean isExternal = false;
    private volatile boolean workXAwaited = false;
    private volatile Runnable workXFallback;


    /**
     * Floor + channel for Sync Storage auto-resolve.
     * {@code v0.4.5} → newest numeric {@code v0.4.*}; {@code v0.4.3-tms-6.0} → newest {@code v0.4.*-tms-6.0}.
     * CI may grep this constant as the minimum; runtime downloads the latest matching release.
     */
    private static final String SYNC_STORAGE_VERSION = "v0.4.3";

    private static final String SYNC_STORAGE_REPO_URL ="https://github.com/testit-tms/sync-storage-public/releases/download/";
    private static final String AMD64 = "amd64";
    private static final String ARM64 = "arm64";
    private final ClientWrapper clientWrapper = new ClientWrapper();
    private SyncStorageKeepAlive keepAlive;
    private volatile String resolvedSyncStorageVersion;

    public SyncStorageRunner(
            String testRunId,
            String port,
            String baseURL,
            String privateToken,
            String executablePath
    ) {
        this.testRunId = testRunId;
        this.preferredPort = parsePort(port, 49152);
        this.port = String.valueOf(this.preferredPort);
        this.baseURL = baseURL;
        this.privateToken = privateToken;
        this.executablePath = executablePath;
    }

    /**
     * Prepare executable file: checks build/.caches, if not - download from GitHub Releases
     *
     * @param originalExecutablePath file name
     * @return path to correct file
     * @throws IOException FS / Network errors
     */
    private String prepareBundledExecutableFile(String originalExecutablePath)
            throws IOException {
        String currentDir = System.getProperty("user.dir");
        Path cachesDir = Paths.get(currentDir, "build/.caches");

        if (!Files.exists(cachesDir)) {
            Files.createDirectories(cachesDir);
        }

        Path originalPath = Paths.get(originalExecutablePath);
        String fileName = originalPath.getFileName().toString();
        Path targetPath = cachesDir.resolve(fileName);

        if (Files.exists(targetPath)) {
            LOGGER.debug(
                    "Using existing file: " +
                            targetPath.toString()
            );
            SyncStorageBinaryValidator.validateForCurrentPlatform(targetPath);

            // Make file executable for Unix-based systems
            if (
                    !System.getProperty("os.name").toLowerCase().contains("windows")
            ) {
                targetPath.toFile().setExecutable(true);
            }

            return targetPath.toString();
        }

        LOGGER.debug(
                "File not present, downloading from GitHub Releases"
        );
        downloadExecutableFromGitHub(targetPath);
        SyncStorageBinaryValidator.validateForCurrentPlatform(targetPath);

        return targetPath.toString();
    }

    /**
     * Download file from GitHub Releases
     *
     * @param targetPath path for saving file
     * @throws IOException Network or OS errors
     */
    private void downloadExecutableFromGitHub(Path targetPath)
            throws IOException {
        // Determine OS and arch
        String downloadUrl = getDownloadUrlForCurrentPlatform();

        LOGGER.debug("Downloading file from: " + downloadUrl);
        LOGGER.debug("Saving in: " + targetPath.toString());

        URL url = new URL(downloadUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(CONNECT_TIMEOUT);
        connection.setReadTimeout(CONNECT_TIMEOUT);

        try {
            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new IOException(
                        "Error while downloading file, error code: " + responseCode
                );
            }

            // Скачиваем файл
            try (
                    InputStream inputStream = connection.getInputStream();
                    FileOutputStream outputStream = new FileOutputStream(
                            targetPath.toFile()
                    )
            ) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
            }

            LOGGER.debug("File downloaded successfully: " + targetPath.toString());

            // Делаем файл исполняемым (для Unix-систем)
            if (
                    !System.getProperty("os.name").toLowerCase().contains("windows")
            ) {
                targetPath.toFile().setExecutable(true);
            }
        } finally {
            connection.disconnect();
        }
    }

    private String getFileNameByArchAndOS() {
        String osName = System.getProperty("os.name").toLowerCase();
        String osArch = System.getProperty("os.arch").toLowerCase();

        // Определяем ОС
        String osPart;
        if (osName.contains("win")) {
            osPart = "windows";
        } else if (osName.contains("mac") || osName.contains("darwin")) {
            osPart = "darwin";
        } else if (osName.contains("linux")) {
            osPart = "linux";
        } else {
            throw new RuntimeException(
                    "Unsupported OS, please contact dev team: " + osName
            );
        }

        return makeFileName(osArch, osPart);
    }

    private boolean isMacOs(String osName) {
        return osName.contains("mac") || osName.contains("darwin");
    }

    private boolean isLinux(String osName) {
        return osName.contains("linux");
    }

    /**
     * Возвращает URL для скачивания файла в зависимости от текущей платформы
     *
     * @return URL для скачивания
     */
    private String getDownloadUrlForCurrentPlatform() {
        String fileName = getFileNameByArchAndOS();
        return SYNC_STORAGE_REPO_URL + resolvedVersion() + "/" + fileName;
    }

    /** Newest release on the floor's major.minor line and channel. */
    String resolvedVersion() {
        String cached = resolvedSyncStorageVersion;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (resolvedSyncStorageVersion == null) {
                resolvedSyncStorageVersion = SyncStorageReleaseResolver.resolveLatest(SYNC_STORAGE_VERSION);
            }
            return resolvedSyncStorageVersion;
        }
    }

    private String makeFileName(String osArch, String osPart) {
        String archPart;
        if (osArch.contains(AMD64) || osArch.contains("x86_64")) {
            archPart = AMD64;
        } else if (osArch.contains(ARM64) || osArch.contains("aarch64")) {
            archPart = ARM64;
        } else {
            throw new RuntimeException(
                    "Unsupported architecture: " + osArch
            );
        }

        String fileName = "syncstorage-" + resolvedVersion() + "-" + osPart + "_" + archPart;
        if (osPart.equals("windows")) {
            fileName += ".exe";
        }
        return fileName;
    }

    /**
     * Start SyncStorage process or connect to existing one.
     * Foreign testRunId / bind-register race → try port+1 .. +maxBump (never silent no-SS).
     */
    public void start() throws IOException, InterruptedException {
        if (isRunning) {
            LOGGER.debug("SyncStorage already running");
            return;
        }

        int maxBump = resolvePortMaxBump();
        String preparedExecutablePath = null;

        for (int offset = 0; offset <= maxBump; offset++) {
            int candidate = preferredPort + offset;
            port = String.valueOf(candidate);
            boolean healthOk = isSyncStorageAlreadyRunning();
            String runningId = healthOk ? fetchHealthTestRunId() : null;
            PortAction action = resolvePortAction(healthOk, runningId, testRunId);

            if (action == PortAction.TRY_NEXT) {
                LOGGER.info(
                        "Port {} busy with testRunId={}; trying {}",
                        candidate,
                        runningId,
                        candidate + 1
                );
                continue;
            }

            if (candidate != preferredPort) {
                LOGGER.info("syncStoragePort effective={} (preferred={})", port, preferredPort);
            }

            if (action == PortAction.ATTACH) {
                if (runningId == null || runningId.isEmpty()) {
                    LOGGER.warn(
                            "Existing sync-storage on port {} does not report testRunId in /health; " +
                                    "compatibility cannot be verified. Prefer a sync-storage build that exposes testRunId. " +
                                    "Current testRunId: {}",
                            port,
                            testRunId
                    );
                }
                LOGGER.debug(
                        "SyncStorage already started on port {}. Connecting to existing one...",
                        port
                );
                isRunning = true;
                isExternal = true;
                if (registerWorkerWithRetry()) {
                    return;
                }
                isRunning = false;
                isExternal = false;
                LOGGER.info(
                        "Attach/register failed on port {} (race or incompatible); trying next",
                        candidate
                );
                continue;
            }

            if (preparedExecutablePath == null) {
                String binaryPath = executablePath;
                if (binaryPath == null || binaryPath.isEmpty()) {
                    binaryPath = getFileNameByArchAndOS();
                }
                preparedExecutablePath = prepareExecutablePath(binaryPath);
            }

            if (tryStartOwnedProcess(preparedExecutablePath)) {
                return;
            }
            cleanupFailedSpawn();
            LOGGER.info("Could not claim port {} for testRunId={}; trying next", candidate, testRunId);
        }

        throw new IllegalStateException(
                "No free sync-storage port in " + preferredPort + ".." +
                        (preferredPort + maxBump) + " for testRunId " + testRunId +
                        ". Stop occupying processes or raise SYNC_STORAGE_PORT_MAX_BUMP."
        );
    }

    private boolean tryStartOwnedProcess(String preparedExecutablePath)
            throws IOException, InterruptedException {
        List<String> command = getCommand(preparedExecutablePath);
        command.set(0, preparedExecutablePath);

        LOGGER.debug("Starting SyncStorage with command: " + String.join(" ", command));

        File workingDirectory = new File(new File(preparedExecutablePath).getParent());
        if (isLinux(System.getProperty("os.name").toLowerCase())) {
            startDetachedProcess(command, workingDirectory);
            isExternal = true;
            syncStorageProcess = null;
        } else {
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.directory(workingDirectory);
            processBuilder.redirectErrorStream(true);
            syncStorageProcess = processBuilder.start();
            startOutputReader();
            isExternal = false;
        }

        if (!waitForServerStartup(30)) {
            LOGGER.warn("SyncStorage did not become healthy on port {}", port);
            return false;
        }

        String runningId = fetchHealthTestRunId();
        if (runningId != null && !runningId.isEmpty() && !runningId.equals(testRunId)) {
            LOGGER.info(
                    "Port {} became sync-storage for other testRunId={} after start race",
                    port,
                    runningId
            );
            return false;
        }

        isRunning = true;
        LOGGER.debug("SyncStorage started successfully on port {}", port);
        Thread.sleep(2000);
        if (!registerWorkerWithRetry()) {
            LOGGER.warn("Failed to register sync-storage worker on port {}", port);
            return false;
        }
        if (!isExternal) {
            registerShutdownHook();
        }
        return true;
    }

    private void cleanupFailedSpawn() {
        stopKeepAlive();
        workerPid = null;
        isMaster = false;
        isRunning = false;
        if (syncStorageProcess != null) {
            if (syncStorageProcess.isAlive()) {
                syncStorageProcess.destroy();
                try {
                    syncStorageProcess.waitFor(3, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            syncStorageProcess = null;
        }
        isExternal = false;
    }

    @Nonnull
    private List<String> getCommand(String executablePath) {
        List<String> command = new ArrayList<>();
        command.add(executablePath);

        if (testRunId != null && !testRunId.isEmpty()) {
            command.add("--testRunId");
            command.add(testRunId);
        }

        if (port != null && !port.isEmpty()) {
            command.add("--port");
            command.add(port);
        }

        // Add baseURL if defined
        if (baseURL != null && !baseURL.isEmpty()) {
            command.add("--baseURL");

            command.add(baseURL);
        }

        // Add privateToken if defined
        if (privateToken != null && !privateToken.isEmpty()) {
            command.add("--privateToken");
            command.add(privateToken);
        }
        return command;
    }

    private String prepareExecutableFileFromPath(String executablePath)
            throws IOException {
        Path path = Paths.get(executablePath);
        if (!Files.exists(path)) {
            throw new FileNotFoundException(
                    "SyncStorage executable not found: " + executablePath
            );
        }

        SyncStorageBinaryValidator.validateForCurrentPlatform(path);

        if (!System.getProperty("os.name").toLowerCase().contains("windows")) {
            path.toFile().setExecutable(true);
        }

        return path.toAbsolutePath().toString();
    }

    private String prepareExecutablePath(String executablePath)
            throws IOException {
        Path path = Paths.get(executablePath);
        if (path.isAbsolute() || Files.exists(path)) {
            return prepareExecutableFileFromPath(executablePath);
        }
        return prepareBundledExecutableFile(path.toString());
    }

    private boolean registerWorkerWithRetry() {
        for (int i = 0; i < 5; i++) {
            if (registerWorker()) {
                return true;
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    static PortAction resolvePortAction(boolean healthOk, String runningTestRunId, String myTestRunId) {
        if (!healthOk) {
            return PortAction.START_NEW;
        }
        if (runningTestRunId == null || runningTestRunId.isEmpty()) {
            return PortAction.ATTACH;
        }
        if (runningTestRunId.equals(myTestRunId)) {
            return PortAction.ATTACH;
        }
        return PortAction.TRY_NEXT;
    }

    static int parsePort(String value, int defaultPort) {
        if (value == null || value.isEmpty() || "null".equals(value)) {
            return defaultPort;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultPort;
        }
    }

    static int resolvePortMaxBump() {
        String raw = System.getProperty("SYNC_STORAGE_PORT_MAX_BUMP");
        if (raw == null || raw.isEmpty()) {
            raw = System.getenv("SYNC_STORAGE_PORT_MAX_BUMP");
        }
        if (raw == null || raw.isEmpty()) {
            return DEFAULT_PORT_MAX_BUMP;
        }
        try {
            return Math.max(0, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            return DEFAULT_PORT_MAX_BUMP;
        }
    }

    private String fetchHealthTestRunId() {
        try {
            URL url = new URL("http://localhost:" + port + "/health");
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(1000);
            connection.setReadTimeout(1000);
            if (connection.getResponseCode() != 200) {
                return null;
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream())
            )) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
                return extractJsonStringField(body.toString(), "testRunId");
            }
        } catch (Exception e) {
            return null;
        }
    }

    static String extractJsonStringField(String json, String field) {
        if (json == null || field == null) {
            return null;
        }
        String key = "\"" + field + "\"";
        int keyIdx = json.indexOf(key);
        if (keyIdx < 0) {
            return null;
        }
        int colon = json.indexOf(':', keyIdx + key.length());
        if (colon < 0) {
            return null;
        }
        int startQuote = json.indexOf('"', colon + 1);
        if (startQuote < 0) {
            return null;
        }
        int endQuote = json.indexOf('"', startQuote + 1);
        if (endQuote < 0) {
            return null;
        }
        return json.substring(startQuote + 1, endQuote);
    }

    static Boolean extractJsonBooleanField(String json, String field) {
        if (json == null || field == null) {
            return null;
        }
        String key = "\"" + field + "\"";
        int keyIdx = json.indexOf(key);
        if (keyIdx < 0) {
            return null;
        }
        int colon = json.indexOf(':', keyIdx + key.length());
        if (colon < 0) {
            return null;
        }
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        if (json.startsWith("true", i)) {
            return Boolean.TRUE;
        }
        if (json.startsWith("false", i)) {
            return Boolean.FALSE;
        }
        return null;
    }

    /**
     * Owned child only: block until Work X finishes so TMS does not keep InProgress.
     */
    public void awaitWorkXIfOwned() {
        if (isExternal || syncStorageProcess == null || workXAwaited) {
            return;
        }
        workXAwaited = true;
        boolean ok = clientWrapper.waitCompletion(getUrl(), testRunId, WAIT_COMPLETION_TIMEOUT_MS);
        if (!ok) {
            LOGGER.error(
                    "wait-completion did not confirm Work X for testRunId={} on port {}",
                    testRunId,
                    port
            );
            // SS can die on the Work X map race; the deferred cut is still InProgress in TMS.
            if (workXFallback != null && syncStorageProcess != null && !syncStorageProcess.isAlive()) {
                LOGGER.warn("SyncStorage exited before Work X; finalizing deferred cuts via sendTestResults");
                workXFallback.run();
            }
        }
    }

    void setWorkXFallback(Runnable fallback) {
        this.workXFallback = fallback;
    }

    private void registerShutdownHook() {
        if (syncStorageProcess == null) {
            return;
        }
        final Process process = syncStorageProcess;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                awaitWorkXIfOwned();
            } finally {
                if (process.isAlive()) {
                    process.destroy();
                }
            }
        }, "sync-storage-shutdown"));
    }

    private void startDetachedProcess(List<String> command, File workingDirectory)
            throws IOException {
        File logFile = new File(workingDirectory, "syncstorage.log");
        StringBuilder shellCommand = new StringBuilder("setsid ");

        for (String arg : command) {
            shellCommand.append(escapeShellArgument(arg)).append(" ");
        }

        shellCommand
                .append("</dev/null >>")
                .append(escapeShellArgument(logFile.getAbsolutePath()))
                .append(" 2>&1 &");

        ProcessBuilder processBuilder = new ProcessBuilder(
                "sh",
                "-c",
                shellCommand.toString()
        );
        processBuilder.directory(workingDirectory);
        processBuilder.start();
    }

    private String escapeShellArgument(String value) {
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }

    /**
     * Run output reading thread
     */
    private void startOutputReader() {
        Thread readerThread = new Thread(() -> {
            try (
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(syncStorageProcess.getInputStream())
                    )
            ) {
                String line;
                while (
                        (line = reader.readLine()) != null &&
                                !Thread.currentThread().isInterrupted()
                ) {
                    LOGGER.debug("[SyncStorage] {}", line);
                }
            } catch (IOException e) {
                if (!Thread.currentThread().isInterrupted()) {
                    LOGGER.debug(
                            "Failed to read SyncStorage output: {}",
                            e.getMessage()
                    );
                }
            }
        });
        readerThread.setDaemon(true);
        readerThread.start();
    }

    private boolean waitForServerStartup(int timeoutSeconds) {
        long startTime = System.currentTimeMillis();
        long timeoutMillis = timeoutSeconds * 1000L;

        while (System.currentTimeMillis() - startTime < timeoutMillis) {
            if (isSyncStorageAlreadyRunning()) {
                return true;
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    /**
     * Check if SyncStorage running on port
     */
    private boolean isSyncStorageAlreadyRunning() {
        try {
            URL url = new URL("http://localhost:" + port + "/health");
            HttpURLConnection connection =
                    (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(1000);
            connection.setReadTimeout(1000);

            int responseCode = connection.getResponseCode();
            return responseCode == 200;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Register current process as worker SyncStorage
     * API CALL
     */
    private boolean registerWorker() {
        ClientWrapper.RegistrationResult registrationResult =
                clientWrapper.registerWorker(this.getUrl(), testRunId);

        if (registrationResult == null) {
            return false;
        }

        workerPid = registrationResult.getWorkerPid();
        isMaster = registrationResult.isMaster();

        if (isMaster) {
            LOGGER.debug("Master worker registered, PID: {}", workerPid);
        } else {
            LOGGER.debug("Worker registered successfully, PID: {}", workerPid);
        }

        startKeepAlive();
        return true;
    }

    private synchronized void startKeepAlive() {
        if (workerPid == null || workerPid.isEmpty()) {
            return;
        }
        if (keepAlive != null) {
            keepAlive.stop();
        }
        keepAlive = new SyncStorageKeepAlive(clientWrapper, getUrl(), workerPid, testRunId);
        keepAlive.start();
    }

    /** Resume heartbeats after an intermediate {@code completed} in the same JVM. */
    synchronized void ensureKeepAlive() {
        if (keepAlive == null) {
            startKeepAlive();
        }
    }

    synchronized void stopKeepAlive() {
        if (keepAlive != null) {
            keepAlive.stop();
            keepAlive = null;
        }
    }

    synchronized boolean isKeepAliveActive() {
        return keepAlive != null;
    }

    /**
     * Get worker PID
     */
    public String getWorkerPid() {
        return workerPid;
    }

    public String getTestRunId() {
        return testRunId;
    }

    /**
     * Check is current process master
     */
    public boolean isMaster() {
        return isMaster;
    }

    public boolean isAlreadyInProgress() {
        return isAlreadyInProgress;
    }

    public void setIsAlreadyInProgress(boolean value) {
        this.isAlreadyInProgress = value;
    }

    /**
     * Check is SyncStorage running
     */
    public boolean isNotRunning() {
        return (!isRunning);
    }

    public boolean isRunningAsProcess() {
        LOGGER.debug("isRunning{}", isRunning);
        LOGGER.debug("processNotNull{}", syncStorageProcess != null);

        return (
                isRunning &&
                        syncStorageProcess != null &&
                        syncStorageProcess.isAlive()
        );
    }

    /**
     * Get SyncStorage URL
     */
    public String getUrl() {
        return "http://localhost:" + port;
    }
}
