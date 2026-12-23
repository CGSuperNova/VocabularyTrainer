package org.buzizi.com.vocabularyTrainer.storage;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Tracks which words a player has already seen today in a given word book, so
 * successive sessions on the same day never repeat a word.
 *
 * All methods are synchronous - callers must run them off the main thread.
 */
public final class SeenWordRepository {
    private final DatabaseManager db;
    private final String table;

    public SeenWordRepository(DatabaseManager db) {
        this.db = db;
        this.table = db.tablePrefix() + "seen_word";
    }

    public void init() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + table + " ("
                + "uuid VARCHAR(36) NOT NULL,"
                + "book_id VARCHAR(128) NOT NULL,"
                + "seen_date VARCHAR(16) NOT NULL,"
                + "word_hash VARCHAR(64) NOT NULL,"
                + "PRIMARY KEY (uuid, book_id, seen_date, word_hash)"
                + ")";
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    /** Hashes seen for {@code (uuid, bookId, date)}. */
    public Set<String> seenHashes(UUID uuid, String bookId, String date) throws SQLException {
        Set<String> out = new HashSet<>();
        String sql = "SELECT word_hash FROM " + table
                + " WHERE uuid = ? AND book_id = ? AND seen_date = ?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, bookId);
            ps.setString(3, date);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(rs.getString("word_hash"));
            }
        }
        return out;
    }

    /** Record the words of a generated session for {@code (uuid, bookId, date)}. */
    public void record(UUID uuid, String bookId, String date, Collection<String> words) throws SQLException {
        if (words == null || words.isEmpty()) return;
        String insert = db.type().equals("sqlite")
                ? "INSERT OR IGNORE INTO " : "INSERT IGNORE INTO ";
        String sql = insert + table + " (uuid, book_id, seen_date, word_hash) VALUES (?,?,?,?)";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (String word : words) {
                ps.setString(1, uuid.toString());
                ps.setString(2, bookId);
                ps.setString(3, date);
                ps.setString(4, hashWord(word));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Remove records older than {@code beforeDate} (exclusive). */
    public void purgeBefore(String beforeDate) throws SQLException {
        String sql = "DELETE FROM " + table + " WHERE seen_date < ?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, beforeDate);
            ps.executeUpdate();
        }
    }

    /** Stable hash for a word, lowercased and trimmed. */
    public static String hashWord(String word) {
        String normalized = word == null ? "" : word.trim().toLowerCase(Locale.ROOT);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(normalized.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) sb.append(Character.forDigit((b >> 4) & 0xF, 16))
                    .append(Character.forDigit(b & 0xF, 16));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandated by the Java specification; this cannot happen.
            return Integer.toHexString(normalized.hashCode());
        }
    }
}
