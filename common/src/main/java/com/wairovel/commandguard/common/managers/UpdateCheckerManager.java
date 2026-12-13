package com.wairovel.commandguard.common.managers;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Checks Modrinth for the latest CommandGuard version.
 *
 * <p>Modrinth returns the version list ordered by publish date, not by version
 * number, and every release exists as one entry per loader/platform. Therefore
 * the checker picks the highest numeric release version out of all entries and
 * only reports an update when it is strictly newer than the running version —
 * a build that is ahead of Modrinth (or identical) must never be flagged.</p>
 */
public class UpdateCheckerManager {

    private static final String API_URL =
            "https://api.modrinth.com/v2/project/commandguard/version";
    private static final int TIMEOUT_MS = 1250;

    private final String currentVersion;
    private final Logger logger;
    private volatile String latestVersion;
    private volatile boolean updateAvailable;

    public UpdateCheckerManager(String currentVersion, Logger logger) {
        this.currentVersion = currentVersion;
        this.logger = logger;
    }

    /**
     * Performs the update check and caches the result. Returns {@code true} if a
     * newer version is available.
     *
     * @return {@code true} when an update is available
     */
    public boolean check() {
        try {
            HttpURLConnection con = (HttpURLConnection) new URL(API_URL).openConnection();
            con.setConnectTimeout(TIMEOUT_MS);
            con.setReadTimeout(TIMEOUT_MS);
            con.setRequestProperty("User-Agent", "CommandGuard-UpdateChecker");

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            String json = response.toString();
            String newest = null;
            // Parse "version_type" / "version_number" pairs without a JSON library.
            // version_type precedes version_number inside every entry object, so
            // remember the last seen type and pair each version_number with it.
            String lastType = null;
            int scan = 0;
            while (scan < json.length()) {
                int typeStart = json.indexOf("\"version_type\":", scan);
                int numStart = json.indexOf("\"version_number\":", scan);
                if (numStart == -1) break;
                if (typeStart != -1 && typeStart < numStart) {
                    lastType = readStringValue(json, typeStart + "\"version_type\":".length());
                    scan = typeStart + "\"version_type\"".length()
                            + (lastType == null ? 0 : lastType.length());
                    continue;
                }
                scan = numStart + "\"version_number\"".length();
                if (lastType == null || !lastType.equalsIgnoreCase("release")) continue;

                String version = readStringValue(json, numStart + "\"version_number\":".length());
                if (version == null) continue;
                // Keep the highest numeric release version across all loader entries
                if (newest == null || compareSemver(version, newest) > 0) {
                    newest = version;
                }
            }

            if (newest == null) return false;
            latestVersion = newest;
            // Only a strictly newer release counts as an update
            updateAvailable = compareSemver(newest, currentVersion) > 0;
            return updateAvailable;
        } catch (Exception e) {
            logger.log(Level.WARNING, "Update check failed", e);
        }
        return false;
    }

    /**
     * Returns the latest version string fetched by the last {@link #check()} call,
     * or {@code null} if not yet checked or check failed.
     *
     * @return latest version string, or {@code null}
     */
    public String getLatestVersion() {
        return latestVersion;
    }

    /**
     * Returns the cached result of the last {@link #check()} call without
     * performing any network I/O. Safe to call from the main thread.
     *
     * @return {@code true} when the last check found a newer version
     */
    public boolean isUpdateAvailable() {
        return updateAvailable;
    }

    // -------------------------------------------------------------------------
    // Minimal JSON string reader and semver comparison (same approach as GrimAC)
    // -------------------------------------------------------------------------

    /** Reads a quoted string value starting at {@code from}, skipping whitespace. */
    private static String readStringValue(String json, int from) {
        int i = from;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
        if (i >= json.length() || json.charAt(i) != '"') return null;
        int end = json.indexOf('"', i + 1);
        if (end == -1) return null;
        return json.substring(i + 1, end).trim();
    }

    /** Strips prerelease/build suffixes: {@code 1.2.3-beta+build} → {@code 1.2.3}. */
    private static String normalizeCoreVersion(String version) {
        String trimmed = version.trim();
        int dash = trimmed.indexOf('-');
        if (dash != -1) trimmed = trimmed.substring(0, dash);
        int plus = trimmed.indexOf('+');
        if (plus != -1) trimmed = trimmed.substring(0, plus);
        return trimmed;
    }

    /** Parses the major.minor.patch part of a version; returns {@code null} on failure. */
    private static int[] parseVersion(String version) {
        String core = normalizeCoreVersion(version);
        if (core.isEmpty()) return null;
        String[] parts = core.split("\\.");
        if (parts.length < 1) return null;
        try {
            int major = Integer.parseInt(parts[0]);
            int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            int patch = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
            if (major < 0 || minor < 0 || patch < 0) return null;
            return new int[]{major, minor, patch};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Compares two versions numerically. Returns 0 when either side is unparsable. */
    private static int compareSemver(String a, String b) {
        int[] pa = parseVersion(a);
        int[] pb = parseVersion(b);
        if (pa == null || pb == null) return 0;
        for (int i = 0; i < 3; i++) {
            if (pa[i] < pb[i]) return -1;
            if (pa[i] > pb[i]) return 1;
        }
        return 0;
    }
}