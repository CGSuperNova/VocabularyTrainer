package org.buzizi.com.vocabularyTrainer.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import org.buzizi.com.vocabularyTrainer.util.SchedulerBridge;

/**
 * Checks for plugin updates asynchronously: GitHub Releases first, falling
 * back to Modrinth when GitHub is unreachable. Admins are notified in game
 * and on the console when a newer version is found.
 */
public final class UpdateChecker {
    private static final String GITHUB_API =
            "https://api.github.com/repos/CGSuperNova/VocabularyTrainer/releases/latest";
    private static final String GITHUB_RELEASES =
            "https://github.com/CGSuperNova/VocabularyTrainer/releases";
    private static final String MODRINTH_API =
            "https://api.modrinth.com/v2/project/vocabularytrainer/version";

    private final VocabularyTrainer plugin;
    private final HttpClient http;
    private volatile String pendingNotice;
    private volatile boolean checked;

    public UpdateChecker(VocabularyTrainer plugin) {
        this.plugin = plugin;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /** Kick off a single asynchronous check (unless disabled in config). */
    public void check() {
        if (checked) return;
        checked = true;
        if (!plugin.getConfig().getBoolean("check-update", true)) return;
        CompletableFuture.runAsync(this::checkAsync);
    }

    private void checkAsync() {
        String latest = null;
        String url = GITHUB_RELEASES;
        try {
            Result r = checkGithub();
            if (r != null) {
                latest = r.version();
                url = r.url();
            }
        } catch (Exception e) {
            plugin.getLogger().fine("GitHub update check failed: " + e.getMessage());
        }
        if (latest == null) {
            try {
                Result r = checkModrinth();
                if (r != null) {
                    latest = r.version();
                    url = r.url();
                }
            } catch (Exception e) {
                plugin.getLogger().fine("Modrinth update check failed: " + e.getMessage());
            }
        }
        if (latest == null) {
            plugin.getLogger().fine("Update check produced no version; skipping.");
            return;
        }
        String current = plugin.getPluginMeta().getVersion();
        final String foundVersion = latest;
        final String foundUrl = url;
        if (compare(foundVersion, current) > 0) {
            String message = plugin.lang().raw("update.available",
                    LanguageManager.map("version", foundVersion, "current", current, "url", foundUrl));
            pendingNotice = message;
            SchedulerBridge.runSync(plugin, () -> {
                plugin.getLogger().warning(plugin.lang().raw("update.console-available",
                        LanguageManager.map("version", foundVersion, "current", current, "url", foundUrl)));
                for (Player online : new ArrayList<>(Bukkit.getOnlinePlayers())) {
                    if (online.hasPermission("vocab.admin")) {
                        online.sendMessage(Messages.of(message));
                    }
                }
            });
        }
    }

    /** Notify an admin who just logged in about a pending update. */
    public void notifyAdmin(Player player) {
        if (pendingNotice != null && player.hasPermission("vocab.admin")) {
            player.sendMessage(Messages.of(pendingNotice));
        }
    }

    private Result checkGithub() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(GITHUB_API))
                .timeout(Duration.ofSeconds(6))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VocabularyTrainer/" + plugin.getPluginMeta().getVersion())
                .GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) return null;
        JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
        if (!root.has("tag_name") || root.get("tag_name").isJsonNull()) return null;
        String version = root.get("tag_name").getAsString();
        String url = root.has("html_url") && !root.get("html_url").isJsonNull()
                ? root.get("html_url").getAsString() : GITHUB_RELEASES;
        return new Result(version, url);
    }

    private Result checkModrinth() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(MODRINTH_API))
                .timeout(Duration.ofSeconds(6))
                .header("User-Agent", "VocabularyTrainer/" + plugin.getPluginMeta().getVersion())
                .GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) return null;
        JsonArray arr = JsonParser.parseString(resp.body()).getAsJsonArray();
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject obj = el.getAsJsonObject();
            String type = obj.has("version_type") ? obj.get("version_type").getAsString() : "release";
            if (!"release".equalsIgnoreCase(type)) continue;
            if (obj.has("version_number") && !obj.get("version_number").isJsonNull()) {
                return new Result(obj.get("version_number").getAsString(),
                        "https://modrinth.com/plugin/vocabularytrainer/version");
            }
        }
        return null;
    }

    private record Result(String version, String url) {}

    /**
     * Compare two semantic-ish version strings, ignoring a leading "v" and any
     * suffix after "-". Returns >0 when a > b.
     */
    public static int compare(String a, String b) {
        int[] pa = parse(a);
        int[] pb = parse(b);
        for (int i = 0; i < 3; i++) {
            if (pa[i] != pb[i]) return Integer.compare(pa[i], pb[i]);
        }
        return 0;
    }

    private static int[] parse(String version) {
        int[] out = new int[3];
        if (version == null) return out;
        String s = version.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("v")) s = s.substring(1);
        int dash = s.indexOf('-');
        if (dash >= 0) s = s.substring(0, dash);
        String[] parts = s.split("\\.");
        for (int i = 0; i < 3 && i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i].replaceAll("[^0-9]", ""));
            } catch (NumberFormatException ignored) {
                out[i] = 0;
            }
        }
        return out;
    }
}
