package org.buzizi.com.vocabularyTrainer.study;

import org.buzizi.com.vocabularyTrainer.vocab.Question;

import java.util.List;
import java.util.UUID;

/**
 * An in-memory study session. One question per Dialog, advanced by the
 * server rebuilding and showing a new Dialog after each answer.
 */
public final class StudySession {
    private final UUID playerUuid;
    private final String bookId;
    private final List<Question> questions;
    private int index;
    private int correct;
    private Boolean lastAnswerCorrect;
    private long lastActivity;

    public StudySession(UUID playerUuid, String bookId, List<Question> questions) {
        this.playerUuid = playerUuid;
        this.bookId = bookId;
        this.questions = List.copyOf(questions);
        this.index = 0;
        this.correct = 0;
        this.lastAnswerCorrect = null;
        this.lastActivity = System.currentTimeMillis();
    }

    public UUID playerUuid() { return playerUuid; }
    public String bookId() { return bookId; }
    public List<Question> questions() { return questions; }
    public int index() { return index; }
    public int correct() { return correct; }
    public int total() { return questions.size(); }
    /** null before the first answer; true/false for the most recent answer. */
    public Boolean lastAnswerCorrect() { return lastAnswerCorrect; }
    public boolean finished() { return index >= questions.size(); }
    public long lastActivity() { return lastActivity; }

    public Question current() {
        return finished() ? null : questions.get(index);
    }

    public void touch() {
        this.lastActivity = System.currentTimeMillis();
    }

    /**
     * Record an answer for the current question and advance.
     */
    public boolean answer(String optionId) {
        Question q = current();
        if (q == null) return false;
        boolean isCorrect = q.isCorrect(optionId);
        if (isCorrect) correct++;
        lastAnswerCorrect = isCorrect;
        index++;
        touch();
        return isCorrect;
    }

    public float accuracy() {
        return total() == 0 ? 0f : (float) correct / total();
    }

    public int correctCount() { return correct; }
}
