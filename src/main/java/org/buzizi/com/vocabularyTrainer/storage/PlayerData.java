package org.buzizi.com.vocabularyTrainer.storage;

import java.util.UUID;

/**
 * Persistent per-player check-in state.
 */
public final class PlayerData {
    private final UUID uuid;
    private String name;
    private String bookId;
    private String lastCheckinDate;
    private int streak;
    private int totalCheckins;
    private int totalSessions;
    private int correctAnswers;
    private int totalAnswers;
    private int wordCount;

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
        this.name = "";
        this.bookId = "";
        this.lastCheckinDate = "";
    }

    public UUID uuid() { return uuid; }
    public String name() { return name; }
    public String bookId() { return bookId; }
    public String lastCheckinDate() { return lastCheckinDate; }
    public int streak() { return streak; }
    public int totalCheckins() { return totalCheckins; }
    public int totalSessions() { return totalSessions; }
    public int correctAnswers() { return correctAnswers; }
    public int totalAnswers() { return totalAnswers; }
    /** Last chosen daily word count; 0 means "not chosen yet, use the config default". */
    public int wordCount() { return wordCount; }

    public void name(String v) { this.name = v == null ? "" : v; }
    public void bookId(String v) { this.bookId = v == null ? "" : v; }
    public void lastCheckinDate(String v) { this.lastCheckinDate = v == null ? "" : v; }
    public void streak(int v) { this.streak = Math.max(0, v); }
    public void totalCheckins(int v) { this.totalCheckins = Math.max(0, v); }
    public void totalSessions(int v) { this.totalSessions = Math.max(0, v); }
    public void correctAnswers(int v) { this.correctAnswers = Math.max(0, v); }
    public void totalAnswers(int v) { this.totalAnswers = Math.max(0, v); }
    public void wordCount(int v) { this.wordCount = Math.max(0, v); }
}
