package org.buzizi.com.vocabularyTrainer.checkin;

import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.storage.PlayerData;
import org.buzizi.com.vocabularyTrainer.storage.PlayerRepository;
import org.buzizi.com.vocabularyTrainer.util.WordCount;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Check-in state machine. Today is resolved dynamically by comparing calendar
 * dates at every trigger point; no midnight scheduler is used.
 */
public final class CheckInService {
    private final VocabularyTrainer plugin;
    private final PlayerRepository repo;
    private final ConcurrentHashMap<UUID, PlayerData> cache = new ConcurrentHashMap<>();
    private final boolean breakOnMissedDay;
    private final int graceDays;

    public CheckInService(VocabularyTrainer plugin, PlayerRepository repo) {
        this.plugin = plugin;
        this.repo = repo;
        this.breakOnMissedDay = plugin.getConfig().getBoolean("checkin.break-on-missed-day", true);
        this.graceDays = Math.max(0, plugin.getConfig().getInt("checkin.grace-days", 0));
    }

    public static String today() {
        return LocalDate.now().toString();
    }

    /**
     * Return the cached player data, loading from the database on first access.
     * Must be called off the main thread.
     */
    public PlayerData data(UUID uuid) {
        return cache.computeIfAbsent(uuid, id -> {
            try {
                return repo.get(id);
            } catch (SQLException e) {
                plugin.getLogger().warning("Failed to load player data for " + id + ": " + e.getMessage());
                return new PlayerData(id);
            }
        });
    }

    public void refresh(UUID uuid) {
        cache.remove(uuid);
    }

    public boolean completedToday(UUID uuid) {
        return today().equals(data(uuid).lastCheckinDate());
    }

    /**
     * Resolve the current streak without mutating it. Used when showing menus.
     */
    public int currentStreak(UUID uuid) {
        PlayerData d = data(uuid);
        if (d.lastCheckinDate().isEmpty()) return 0;
        try {
            LocalDate last = LocalDate.parse(d.lastCheckinDate());
            long days = ChronoUnit.DAYS.between(last, LocalDate.now());
            if (days <= 0) return d.streak();
            if (!breakOnMissedDay || days <= graceDays) return d.streak();
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Mark today as completed and advance the streak according to the rules.
     * Returns the new PlayerData after persistence.
     */
    public CheckInResult checkIn(UUID uuid, String playerName, String bookId) {
        PlayerData d = data(uuid);
        d.name(playerName);
        if (!bookId.isEmpty()) d.bookId(bookId);

        String today = today();
        boolean firstToday = !today.equals(d.lastCheckinDate());
        int newStreak = d.streak();

        if (firstToday) {
            if (d.lastCheckinDate().isEmpty()) {
                newStreak = 1;
            } else {
                try {
                    LocalDate last = LocalDate.parse(d.lastCheckinDate());
                    long days = ChronoUnit.DAYS.between(last, LocalDate.now());
                    if (days == 1) {
                        newStreak = d.streak() + 1;
                    } else if (days <= 0) {
                        newStreak = Math.max(1, d.streak());
                    } else {
                        newStreak = (!breakOnMissedDay && days <= graceDays)
                                ? d.streak() + 1 : 1;
                    }
                } catch (Exception e) {
                    newStreak = 1;
                }
            }
            d.streak(newStreak);
            d.lastCheckinDate(today);
            d.totalCheckins(d.totalCheckins() + 1);
        }

        d.totalSessions(d.totalSessions() + 1);
        try {
            repo.save(d);
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to save check-in for " + uuid + ": " + e.getMessage());
        }
        return new CheckInResult(firstToday, d.streak(), d.totalCheckins());
    }

    public record CheckInResult(boolean firstToday, int streak, int totalCheckins) {}

    public void recordAnswers(UUID uuid, int correct, int total) {
        PlayerData d = data(uuid);
        d.correctAnswers(d.correctAnswers() + correct);
        d.totalAnswers(d.totalAnswers() + total);
        try {
            repo.save(d);
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to save answer stats for " + uuid + ": " + e.getMessage());
        }
    }

    public void setBook(UUID uuid, String bookId) {
        PlayerData d = data(uuid);
        d.bookId(bookId);
        try {
            repo.save(d);
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to save book selection for " + uuid + ": " + e.getMessage());
        }
    }

    /**
     * The player's preferred daily word count, clamped to the selectable
     * 5–200 / step 5 grid. Falls back to {@code books.questions-per-session}
     * when the player has not chosen one yet.
     */
    public int preferredWordCount(UUID uuid) {
        int stored = data(uuid).wordCount();
        if (stored > 0) return WordCount.normalize(stored);
        int configured = plugin.getConfig().getInt("books.questions-per-session", WordCount.DEFAULT);
        return WordCount.normalizeDefault(configured);
    }

    public void setPreferredWordCount(UUID uuid, int count) {
        PlayerData d = data(uuid);
        d.wordCount(WordCount.normalize(count));
        try {
            repo.save(d);
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to save word count preference for " + uuid + ": " + e.getMessage());
        }
    }
}
