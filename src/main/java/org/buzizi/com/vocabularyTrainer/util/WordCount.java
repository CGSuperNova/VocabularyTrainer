package org.buzizi.com.vocabularyTrainer.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Daily check-in word count rules: minimum 5, maximum 200, step 5.
 *
 * Any requested value is clamped into range and rounded to the nearest step
 * so the generated question count and the reward scaling always agree with
 * the values offered in the selection dialog.
 */
public final class WordCount {
    public static final int MIN = 5;
    public static final int MAX = 200;
    public static final int STEP = 5;
    public static final int DEFAULT = 10;

    private WordCount() {}

    /** All selectable counts from MIN to MAX inclusive, stepping by STEP. */
    public static List<Integer> options() {
        List<Integer> out = new ArrayList<>();
        for (int n = MIN; n <= MAX; n += STEP) out.add(n);
        return out;
    }

    /** Whether {@code value} is one of the selectable counts. */
    public static boolean isValid(int value) {
        return value >= MIN && value <= MAX && (value - MIN) % STEP == 0;
    }

    /** Clamp to [MIN, MAX] and round to the nearest step (ties round up). */
    public static int normalize(int requested) {
        int clamped = Math.max(MIN, Math.min(MAX, requested));
        int steps = (int) Math.floor((clamped - MIN) / (double) STEP + 0.5);
        int value = MIN + steps * STEP;
        return Math.max(MIN, Math.min(MAX, value));
    }

    /** Normalize a configured default; non-positive values fall back to DEFAULT. */
    public static int normalizeDefault(int configured) {
        return normalize(configured <= 0 ? DEFAULT : configured);
    }
}
