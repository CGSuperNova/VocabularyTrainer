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
 *
 * A global configuration is always present; individual word books may override
 * the completion rewards and/or the streak milestones via a "books" section.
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

    /** Per-book overrides; empty lists/maps mean "fall back to global". */
    private record BookOverrides(List<Reward> completion, Map<Integer, List<Reward>> milestones) {
        boolean hasCompletion() { return completion != null && !completion.isEmpty(); }
        boolean hasMilestones() { return milestones != null && !milestones.isEmpty(); }
    }

    private final boolean enabled;
    private final boolean accuracyMultiplier;
    private final boolean dailyFirstOnly;
    private final boolean countScaling;
    private final int baseCount;
    private final List<Reward> completion = new ArrayList<>();
    private final Map<Integer, List<Reward>> milestones = new LinkedHashMap<>();
    private final Map<String, BookOverrides> books = new LinkedHashMap<>();

    private RewardConfig(boolean enabled, boolean accuracyMultiplier, boolean dailyFirstOnly,
                         boolean countScaling, int baseCount) {
        this.enabled = enabled;
        this.accuracyMultiplier = accuracyMultiplier;
        this.dailyFirstOnly = dailyFirstOnly;
        this.countScaling = countScaling;
        this.baseCount = Math.max(1, baseCount);
    }

    public static RewardConfig load(VocabularyTrainer plugin) {
        File file = new File(plugin.getDataFolder(), "rewards.yml");
        if (!file.exists()) plugin.saveResource("rewards.yml", false);
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        int defaultBase = plugin.getConfig().getInt("books.questions-per-session", 10);
        if (defaultBase <= 0) defaultBase = 10;
        RewardConfig result = new RewardConfig(
                cfg.getBoolean("enabled", true),
                cfg.getBoolean("completion.accuracy-multiplier", true),
                cfg.getBoolean("daily-first-only", true),
                cfg.getBoolean("completion.count-scaling", true),
                cfg.getInt("completion.base-count", defaultBase));

        result.completion.addAll(parseList(cfg.getConfigurationSection("completion.rewards")));
        result.milestones.putAll(parseMilestones(cfg.getConfigurationSection("streak-milestones")));

        ConfigurationSection booksSection = cfg.getConfigurationSection("books");
        if (booksSection != null) {
            for (String bookId : booksSection.getKeys(false)) {
                ConfigurationSection book = booksSection.getConfigurationSection(bookId);
                if (book == null) continue;
                List<Reward> bookCompletion = parseList(book.getConfigurationSection("completion.rewards"));
                Map<Integer, List<Reward>> bookMilestones =
                        parseMilestones(book.getConfigurationSection("streak-milestones"));
                result.books.put(bookId, new BookOverrides(bookCompletion, bookMilestones));
            }
        }
        return result;
    }

    private static Map<Integer, List<Reward>> parseMilestones(ConfigurationSection section) {
        Map<Integer, List<Reward>> out = new LinkedHashMap<>();
        if (section == null) return out;
        for (String key : section.getKeys(false)) {
            try {
                int streak = Integer.parseInt(key);
                List<Reward> rewards = parseList(section.getConfigurationSection(key));
                if (!rewards.isEmpty()) out.put(streak, rewards);
            } catch (NumberFormatException ignored) {}
        }
        return out;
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
    /** Whether MONEY/EXP completion rewards scale with the actual word count. */
    public boolean countScaling() { return countScaling; }
    /** Reference word count the configured reward amounts correspond to. */
    public int baseCount() { return baseCount; }

    /**
     * Completion rewards for a book. Falls back to the global list when the
     * book has no non-empty override.
     */
    public List<Reward> completionFor(String bookId) {
        BookOverrides override = books.get(bookId);
        return override != null && override.hasCompletion() ? override.completion() : completion;
    }

    /**
     * Milestone rewards for a book. If the book defines any milestones, that
     * set is used exclusively; otherwise the global milestones apply.
     */
    public List<Reward> milestoneFor(String bookId, int streak) {
        BookOverrides override = books.get(bookId);
        if (override != null && override.hasMilestones()) {
            return override.milestones().getOrDefault(streak, List.of());
        }
        return milestones.getOrDefault(streak, List.of());
    }

    /** Book ids that define reward overrides. */
    public List<String> configuredBooks() { return new ArrayList<>(books.keySet()); }
}
