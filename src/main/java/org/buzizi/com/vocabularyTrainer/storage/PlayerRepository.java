package org.buzizi.com.vocabularyTrainer.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Read/write access to vt_player. All methods are synchronous; callers must
 * run them off the main thread.
 */
public final class PlayerRepository {
    private final DatabaseManager db;

    public PlayerRepository(DatabaseManager db) {
        this.db = db;
    }

    public PlayerData get(UUID uuid) throws SQLException {
        String sql = "SELECT * FROM " + db.table() + " WHERE uuid = ?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return new PlayerData(uuid);
                PlayerData d = new PlayerData(uuid);
                d.name(rs.getString("name"));
                d.bookId(rs.getString("book_id"));
                d.lastCheckinDate(rs.getString("last_checkin_date"));
                d.streak(rs.getInt("streak"));
                d.totalCheckins(rs.getInt("total_checkins"));
                d.totalSessions(rs.getInt("total_sessions"));
                d.correctAnswers(rs.getInt("correct_answers"));
                d.totalAnswers(rs.getInt("total_answers"));
                d.wordCount(rs.getInt("word_count"));
                return d;
            }
        }
    }

    public void save(PlayerData d) throws SQLException {
        String sql = "INSERT INTO " + db.table() + " (uuid, name, book_id, last_checkin_date, streak, "
                + "total_checkins, total_sessions, correct_answers, total_answers, word_count) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?) ON CONFLICT(uuid) DO UPDATE SET "
                + "name=excluded.name, book_id=excluded.book_id, last_checkin_date=excluded.last_checkin_date, "
                + "streak=excluded.streak, total_checkins=excluded.total_checkins, "
                + "total_sessions=excluded.total_sessions, correct_answers=excluded.correct_answers, "
                + "total_answers=excluded.total_answers, word_count=excluded.word_count";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, d.uuid().toString());
            ps.setString(2, d.name());
            ps.setString(3, d.bookId());
            ps.setString(4, d.lastCheckinDate());
            ps.setInt(5, d.streak());
            ps.setInt(6, d.totalCheckins());
            ps.setInt(7, d.totalSessions());
            ps.setInt(8, d.correctAnswers());
            ps.setInt(9, d.totalAnswers());
            ps.setInt(10, d.wordCount());
            ps.executeUpdate();
        }
    }
}
