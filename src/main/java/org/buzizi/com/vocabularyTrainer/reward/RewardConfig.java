package org.buzizi.com.vocabularyTrainer.reward;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses rewards.yml into typed reward objects.
 */
public final class RewardConfig {
    public enum Type { MONEY, COMMAND, EXP, PERMISSION }

    public record Reward(Type type, double amount, String command, String permission) {
        public static Reward money(double amount) {
            return new Reward(Type.MONEY, amount, null, null);
        }
        public static Reward exp(double amount) {
            return new Reward(Type.EXP, amount, null, null);
        }
        public static Reward command(String cmd) {
            return new Reward(Type.COMMAND, 0, cmd, null);
        }
        public static Reward permission(String perm) {
            return new Reward(Type.PERMISSION, 0, null, perm);
        }
    }

    private final boolean enabled;
    private final boolean accuracyMultiplier;
    private final boolean dailyFirstOnly;
    private final List<Reward> completion = new ArrayList<>();
    private final Map<Integer, List<Reward>> milestones = new LinkedHashMap<>();

    private RewardConfig(boolean enabled, boolean accuracyMultiplier, boolean dailyFirstOnly) {
        this.enabled = enabled;
        this.accuracyMultiplier = accuracyMultiplier;
        this.dailyFirstOnly = dailyFirstOnly;
    }

    public static RewardConfig load(VocabularyTrainer plugin) {
        File file = new File(plugin.getDataFolder(), "rewards.yml");
        if (!file.exists()) plugin.saveResource("rewards.yml", false);
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        RewardConfig result = new RewardConfig(
                cfg.getBoolean("enabled", true),
                cfg.getBoolean("completion.accuracy-multiplier", true),
                cfg.getBoolean("daily-first-only", true));

        result.completion.addAll(parseList(cfg.getConfigurationSection("completion.rewards")));

        ConfigurationSection section = cfg.getConfigurationSection("streak-milestones");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                try {
                    int streak = Integer.parseInt(key);
                    List<Reward> rewards = parseList(section.getConfigurationSection(key));
                    if (!rewards.isEmpty()) result.milestones.put(streak, rewards);
                } catch (NumberFormatException ignored) {}
            }
        }
        return result;
    }

    private static List<Reward> parseList(ConfigurationSection section) {
        List<Reward> out = new ArrayList<>();
        if (section == null) return out;
        for (String key : section.getKeys(false)) {
            ConfigurationSection item = section.getConfigurationSection(key);
            if (item == null) continue;
            String typeName = item.getString("type", "").toUpperCase();
            try {
                Type type = Type.valueOf(typeName);
                switch (type) {
                    case MONEY -> out.add(Reward.money(item.getDouble("amount", 0)));
                    case EXP -> out.add(Reward.exp(item.getDouble("amount", 0)));
                    case COMMAND -> {
                        String cmd = item.getString("command", "");
                        if (!cmd.isEmpty()) out.add(Reward.command(cmd));
                    }
                    case PERMISSION -> {
                        String perm = item.getString("permission", "");
                        if (!perm.isEmpty()) out.add(Reward.permission(perm));
                    }
                }
            } catch (IllegalArgumentException e) {
                // Unknown reward type - skip with no crash.
            }
        }
        return out;
    }

    public boolean enabled() { return enabled; }
    public boolean accuracyMultiplier() { return accuracyMultiplier; }
    public boolean dailyFirstOnly() { return dailyFirstOnly; }
    public List<Reward> completion() { return completion; }
    public Map<Integer, List<Reward>> milestones() { return milestones; }

    public List<Reward> milestone(int streak) { return milestones.getOrDefault(streak, List.of()); }
}
