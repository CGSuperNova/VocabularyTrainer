package org.buzizi.com.vocabularyTrainer.util;

import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads language files from the plugin's {@code language/} directory and
 * resolves MiniMessage strings with {@code {placeholder}} substitution.
 *
 * Bundled defaults (zh_CN.yml, en_US.yml) are extracted on first run without
 * overwriting existing files, so server owners may customise them freely.
 */
public final class LanguageManager {
    public static final String DEFAULT_LANGUAGE = "zh_CN";
    public static final List<String> SUPPORTED = List.of("zh_CN", "en_US");

    private final VocabularyTrainer plugin;
    private YamlConfiguration lang = new YamlConfiguration();
    private String current = DEFAULT_LANGUAGE;

    public LanguageManager(VocabularyTrainer plugin) {
        this.plugin = plugin;
    }

    /** Load the language configured in config.yml. */
    public void reload() {
        String configured = plugin.getConfig().getString("language", DEFAULT_LANGUAGE);
        current = normalize(configured);
        loadCurrent();
    }

    /** Switch language at runtime and persist the choice in config.yml. */
    public boolean setLanguage(String code) {
        String normalized = normalizeOrNull(code);
        if (normalized == null) return false;
        current = normalized;
        plugin.getConfig().set("language", current);
        plugin.saveConfig();
        loadCurrent();
        return true;
    }

    private void loadCurrent() {
        String resource = "language/" + current + ".yml";
        // Extract the bundled default without overwriting an existing file.
        File target = new File(plugin.getDataFolder(), resource);
        if (!target.exists()) {
            plugin.saveResource(resource, false);
        }
        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(target);
        // Merge with bundled defaults so missing keys never render blank.
        YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                plugin.getResource(resource) == null ? null : new java.io.InputStreamReader(plugin.getResource(resource), java.nio.charset.StandardCharsets.UTF_8));
        if (defaults != null) {
            for (String key : defaults.getKeys(true)) {
                if (!loaded.contains(key)) loaded.set(key, defaults.get(key));
            }
        }
        this.lang = loaded;
    }

    public String current() { return current; }

    public static String normalize(String code) {
        String n = normalizeOrNull(code);
        return n == null ? DEFAULT_LANGUAGE : n;
    }

    public static String normalizeOrNull(String code) {
        if (code == null) return null;
        String c = code.trim().replace('-', '_');
        if (c.equalsIgnoreCase("zh_CN") || c.equalsIgnoreCase("zh") || c.equalsIgnoreCase("zh_CN")) return "zh_CN";
        if (c.equalsIgnoreCase("en_US") || c.equalsIgnoreCase("en")) return "en_US";
        for (String supported : SUPPORTED) {
            if (supported.equalsIgnoreCase(c)) return supported;
        }
        return null;
    }

    /** Resolve a raw MiniMessage string, with optional {placeholder} replacements. */
    public String raw(String key, Map<String, String> placeholders) {
        String text = lang.getString(key, "");
        if (text == null || text.isEmpty()) return "";
        if (placeholders != null && !placeholders.isEmpty()) {
            for (Map.Entry<String, String> e : placeholders.entrySet()) {
                text = text.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
            }
        }
        return text;
    }

    public String raw(String key) {
        return raw(key, Map.of());
    }

    /** Resolve a key as an Adventure Component. */
    public Component component(String key, Map<String, String> placeholders) {
        return Messages.of(raw(key, placeholders));
    }

    public Component component(String key, String... kv) {
        return component(key, map(kv));
    }

    public Component component(String key) {
        return component(key, Map.of());
    }

    public static Map<String, String> map(String... kv) {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            out.put(kv[i], kv[i + 1]);
        }
        return out;
    }
}
