package org.buzizi.com.vocabularyTrainer.util;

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
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.buzizi.com.vocabularyTrainer.util.SchedulerBridge;

/**
 * Detects the server's egress IP region via public geolocation APIs and
 * suggests an appropriate language to administrators if it differs from the
 * configured one. Purely advisory - never changes the language automatically.
 */
public final class LanguageDetector {
    private static final String IPAPI_CO = "https://ipapi.co/json/";
    private static final String IP_API = "http://ip-api.com/json/?fields=status,countryCode";
    private static final Set<String> CHINESE_REGIONS = Set.of("CN", "HK", "MO", "TW");

    private final VocabularyTrainer plugin;
    private final HttpClient http;
    private volatile String pendingNotice;
    private volatile boolean checked;

    public LanguageDetector(VocabularyTrainer plugin) {
        this.plugin = plugin;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public void detect() {
        if (checked) return;
        checked = true;
        if (!plugin.getConfig().getBoolean("auto-detect-language", true)) return;
        CompletableFuture.runAsync(this::detectAsync);
    }

    private void detectAsync() {
        String country = null;
        try {
            country = queryCountry(IPAPI_CO, "country_code");
        } catch (Exception ignored) {
            // Fall through to the second provider.
        }
        if (country == null) {
            try {
                country = queryCountry(IP_API, "countryCode");
            } catch (Exception ignored) {
                // No geolocation available; stay silent.
            }
        }
        if (country == null || country.isBlank()) return;

        String suggested = CHINESE_REGIONS.contains(country.toUpperCase(Locale.ROOT)) ? "zh_CN" : "en_US";
        String current = plugin.lang().current();
        if (suggested.equals(current)) return;

        String message = plugin.lang().raw("language.suggest",
                LanguageManager.map("lang", suggested, "code", suggested));
        pendingNotice = message;
        SchedulerBridge.runSync(plugin, () -> {
            plugin.getLogger().info(plugin.lang().raw("language.console-suggest",
                    LanguageManager.map("lang", suggested, "code", suggested)));
            for (Player online : new ArrayList<>(Bukkit.getOnlinePlayers())) {
                if (online.hasPermission("vocab.admin")) {
                    online.sendMessage(Messages.of(message));
                }
            }
        });
    }

    public void notifyAdmin(Player player) {
        if (pendingNotice != null && player.hasPermission("vocab.admin")) {
            player.sendMessage(Messages.of(pendingNotice));
        }
    }

    private String queryCountry(String url, String field) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(5))
                .header("User-Agent", "VocabularyTrainer/" + plugin.getPluginMeta().getVersion())
                .GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) return null;
        JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
        if (root.has(field) && !root.get(field).isJsonNull()) {
            return root.get(field).getAsString();
        }
        return null;
    }
}
