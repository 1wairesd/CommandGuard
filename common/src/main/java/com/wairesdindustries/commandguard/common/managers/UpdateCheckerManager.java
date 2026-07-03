package com.wairesdindustries.commandguard.common.managers;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Checks Modrinth for the latest CommandGuard version.
 */
public class UpdateCheckerManager {

    private static final String API_URL =
            "https://api.modrinth.com/v2/project/commandguard/version";
    private static final int TIMEOUT_MS = 1250;

    private final String currentVersion;
    private final Logger logger;
    private volatile String latestVersion;

    public UpdateCheckerManager(String currentVersion, Logger logger) {
        this.currentVersion = currentVersion;
        this.logger = logger;
    }

    /**
     * Performs the update check. Returns {@code true} if a newer version is available.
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
            // Parse first "version_number" field without a JSON library dependency
            for (String marker : new String[]{"\"version_number\": \"", "\"version_number\":\""}) {
                int start = json.indexOf(marker);
                if (start != -1) {
                    start += marker.length();
                    int end = json.indexOf("\"", start);
                    if (end > start) {
                        latestVersion = json.substring(start, end).trim();
                        return !currentVersion.trim().equals(latestVersion);
                    }
                }
            }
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
}
