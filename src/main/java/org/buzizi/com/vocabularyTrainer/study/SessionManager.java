package org.buzizi.com.vocabularyTrainer.study;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active study sessions. The callback validates that a session is
 * still active before processing an answer, covering the case where a
 * Dialog callback outlives the player's session or logout.
 */
public final class SessionManager {
    private final ConcurrentHashMap<UUID, StudySession> sessions = new ConcurrentHashMap<>();

    public void start(StudySession session) {
        sessions.put(session.playerUuid(), session);
    }

    public StudySession get(UUID uuid) {
        return sessions.get(uuid);
    }

    public StudySession remove(UUID uuid) {
        return sessions.remove(uuid);
    }

    public boolean has(UUID uuid) {
        return sessions.containsKey(uuid);
    }

    public void invalidate(UUID uuid) {
        sessions.remove(uuid);
    }

    public int size() {
        return sessions.size();
    }

    /** Clear all sessions (used on plugin disable / hot reload). */
    public void clear() {
        sessions.clear();
    }
}
