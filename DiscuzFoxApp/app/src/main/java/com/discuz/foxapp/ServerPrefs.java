package com.discuz.foxapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Manages saved server addresses using SharedPreferences.
 * Provides methods to save, load, delete, and get recent servers.
 */
public class ServerPrefs {

    private static final String PREF_SERVERS = "saved_servers";
    private static final String PREF_LAST_SERVER = "last_server";
    private static final String PREF_CUSTOM_SERVERS = "custom_server_list";

    private final SharedPreferences prefs;

    public ServerPrefs(Context context) {
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
    }

    /**
     * Save a server address to history
     */
    public void saveServer(String serverUrl) {
        // Normalize URL
        String url = normalizeUrl(serverUrl);
        if (url.isEmpty()) return;

        // Get existing servers
        List<String> servers = getServerList();

        // Remove if already exists (to move to top)
        servers.remove(url);

        // Add to front
        servers.add(0, url);

        // Keep max 20 entries
        while (servers.size() > 20) {
            servers.remove(servers.size() - 1);
        }

        // Save
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < servers.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(servers.get(i));
        }
        prefs.edit().putString(PREF_CUSTOM_SERVERS, sb.toString()).apply();

        // Also save as last used
        prefs.edit().putString(PREF_LAST_SERVER, url).apply();
    }

    /**
     * Get list of saved server addresses (most recent first)
     */
    public List<String> getServerList() {
        List<String> servers = new ArrayList<>();
        String raw = prefs.getString(PREF_CUSTOM_SERVERS, "");
        if (!raw.isEmpty()) {
            String[] parts = raw.split("\n");
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    servers.add(trimmed);
                }
            }
        }
        return servers;
    }

    /**
     * Get the last used server address
     */
    public String getLastServer() {
        return prefs.getString(PREF_LAST_SERVER, "http://192.168.1.66");
    }

    /**
     * Delete a server from history
     */
    public void deleteServer(String serverUrl) {
        List<String> servers = getServerList();
        servers.remove(normalizeUrl(serverUrl));

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < servers.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(servers.get(i));
        }
        prefs.edit().putString(PREF_CUSTOM_SERVERS, sb.toString()).apply();
    }

    /**
     * Clear all saved servers
     */
    public void clearAll() {
        prefs.edit().remove(PREF_CUSTOM_SERVERS).remove(PREF_LAST_SERVER).apply();
    }

    /**
     * Normalize a server URL
     */
    private String normalizeUrl(String url) {
        if (url == null) return "";
        url = url.trim();
        if (url.isEmpty()) return "";
        // Add http:// prefix if missing
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
        }
        // Remove trailing slash
        if (url.endsWith("/") && url.length() > 1) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }
}
