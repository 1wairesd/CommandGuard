package com.wairesdindustries.commandguard.core.managers;

import com.wairesdindustries.commandguard.core.model.internal.UpdateCheckerResult;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateCheckerManager {

    private String version;
    private String latestVersion;

    public UpdateCheckerManager(String version){
        this.version = version;
    }

    public UpdateCheckerResult check(){
        try {
            HttpURLConnection con = (HttpURLConnection) new URL(
                    "https://api.modrinth.com/v2/project/commandguard/version").openConnection();
            int timed_out = 1250;
            con.setConnectTimeout(timed_out);
            con.setReadTimeout(timed_out);
            con.setRequestProperty("User-Agent", "CommandGuard-UpdateChecker");
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
            
            String json = response.toString();
            String marker = "\"version_number\": \"";
            int versionStart = json.indexOf(marker);
            if (versionStart == -1) {
                marker = "\"version_number\":\"";
                versionStart = json.indexOf(marker);
            }
            if (versionStart != -1) {
                versionStart += marker.length();
                int versionEnd = json.indexOf("\"", versionStart);
                if (versionEnd > versionStart) {
                    latestVersion = json.substring(versionStart, versionEnd).trim();
                    if (!version.trim().equals(latestVersion)) {
                        return UpdateCheckerResult.noErrors(latestVersion);
                    }
                }
            }
            return UpdateCheckerResult.noErrors(null);
        } catch (Exception ex) {
            return UpdateCheckerResult.error();
        }
    }

    public String getLatestVersion() {
        return latestVersion;
    }
}
