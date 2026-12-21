package ru.testit.syncstorage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Resolves the newest Sync Storage release on the floor's major.minor line and channel.
 */
final class SyncStorageReleaseResolver {

    private static final Logger LOGGER = LoggerFactory.getLogger(SyncStorageReleaseResolver.class);

    static final String RELEASES_API_URL =
            "https://api.github.com/repos/testit-tms/sync-storage-public/releases?per_page=100";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private SyncStorageReleaseResolver() {
    }

    static String resolveLatest(String floorConstraint) {
        SyncStorageVersionConstraint floor = SyncStorageVersionConstraint.parse(floorConstraint);
        try {
            List<String> tags = fetchReleaseTags();
            String selected = selectLatest(floor, tags);
            if (selected != null) {
                LOGGER.info(
                        "Sync Storage: resolved {} → {} (channel={})",
                        floor.normalizedTag(),
                        selected,
                        floor.hasTmsChannel() ? "tms-" + floor.tmsChannel() : "numeric"
                );
                return selected;
            }
            LOGGER.warn("Sync Storage: no matching release for {}, using floor", floor.normalizedTag());
        } catch (Exception e) {
            LOGGER.warn(
                    "Sync Storage: failed to resolve latest release for {}, using floor: {}",
                    floor.normalizedTag(),
                    e.getMessage()
            );
        }
        return floor.normalizedTag();
    }

    static String selectLatest(SyncStorageVersionConstraint floor, List<String> tags) {
        SyncStorageVersionConstraint best = null;
        for (String tag : tags) {
            SyncStorageVersionConstraint candidate;
            try {
                candidate = SyncStorageVersionConstraint.parse(tag);
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            if (!floor.matchesChannel(candidate) || !floor.sameMinorLine(candidate) || !candidate.isAtLeastFloor(floor)) {
                continue;
            }
            if (best == null || SyncStorageVersionConstraint.compareSemver(candidate, best) > 0) {
                best = candidate;
            }
        }
        return best == null ? null : best.normalizedTag();
    }

    static List<String> fetchReleaseTags() throws IOException {
        URL url = new URL(RELEASES_API_URL);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(SyncStorageRunner.CONNECT_TIMEOUT);
        connection.setReadTimeout(SyncStorageRunner.CONNECT_TIMEOUT);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("User-Agent", "testit-java-adapter");
        String token = firstNonEmpty(System.getenv("GITHUB_TOKEN"), System.getenv("GH_TOKEN"));
        if (token != null) {
            connection.setRequestProperty("Authorization", "Bearer " + token);
        }
        try {
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("GitHub releases API HTTP " + code);
            }
            try (InputStream in = connection.getInputStream()) {
                JsonNode root = MAPPER.readTree(in);
                if (!root.isArray()) {
                    return Collections.emptyList();
                }
                List<String> tags = new ArrayList<String>();
                for (JsonNode node : root) {
                    if (node.path("draft").asBoolean(false) || node.path("prerelease").asBoolean(false)) {
                        continue;
                    }
                    String tag = node.path("tag_name").asText(null);
                    if (tag != null && !tag.isEmpty()) {
                        tags.add(tag);
                    }
                }
                return tags;
            }
        } finally {
            connection.disconnect();
        }
    }

    private static String firstNonEmpty(String a, String b) {
        if (a != null && !a.isEmpty()) {
            return a;
        }
        if (b != null && !b.isEmpty()) {
            return b;
        }
        return null;
    }
}
