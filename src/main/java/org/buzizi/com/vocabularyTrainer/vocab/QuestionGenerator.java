package org.buzizi.com.vocabularyTrainer.vocab;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Generates 4-choice questions from a loaded book.
 *
 * Distractors are taken from entries with the same part of speech where
 * possible, and candidates with a similar meaning length are preferred so
 * the correct answer is not visually obvious.
 */
public final class QuestionGenerator {
    private static final String[] IDS = {"a", "b", "c", "d"};
    private volatile String fillerTemplate = "【释义 {n}】";

    /** Set the localized placeholder used for degenerate books. */
    public QuestionGenerator fillerTemplate(String template) {
        if (template != null && !template.isEmpty()) this.fillerTemplate = template;
        return this;
    }

    /**
     * Generate {@code count} unique questions from the book.
     */
    public List<Question> generate(VocabBook book, int count) {
        return generate(book, count, Set.of());
    }

    /**
     * Generate {@code count} unique questions from the book, excluding words
     * whose hashes are in {@code excludedWordHashes} (e.g. words already seen
     * today). Returns fewer than {@code count} when the filtered pool is small.
     */
    public List<Question> generate(VocabBook book, int count, Set<String> excludedWordHashes) {
        List<VocabEntry> pool = new ArrayList<>();
        for (VocabEntry e : book.entries()) {
            if (!e.hasMeaning()) continue;
            if (excludedWordHashes != null
                    && excludedWordHashes.contains(org.buzizi.com.vocabularyTrainer.storage.SeenWordRepository.hashWord(e.word()))) {
                continue;
            }
            pool.add(e);
        }
        if (pool.isEmpty()) return List.of();

        Collections.shuffle(pool, ThreadLocalRandom.current());
        int n = Math.min(count, pool.size());
        List<Question> questions = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            questions.add(buildQuestion(book, pool.get(i), pool));
        }
        return questions;
    }

    private Question buildQuestion(VocabBook book, VocabEntry correct, List<VocabEntry> pool) {
        String correctMeaning = trimMeaning(correct.meaning());
        Set<String> used = new LinkedHashSet<>();
        used.add(correctMeaning);

        // Prefer same part of speech, fall back to the whole book if needed.
        List<VocabEntry> candidates = new ArrayList<>(book.byPos(correct.pos()));
        if (candidates.size() < 12) {
            for (VocabEntry e : pool) {
                if (!candidates.contains(e)) candidates.add(e);
            }
        }

        int targetLength = correctMeaning.length();
        candidates.sort(Comparator.comparingInt(
                (VocabEntry e) -> Math.abs(trimMeaning(e.meaning()).length() - targetLength)));

        // Take a pool of similarly-sized meanings, then shuffle so the same
        // distractors are not reused for every question.
        int nearPoolSize = Math.min(candidates.size(), 40);
        List<VocabEntry> nearPool = new ArrayList<>(candidates.subList(0, nearPoolSize));
        Collections.shuffle(nearPool, ThreadLocalRandom.current());

        List<String> distractors = new ArrayList<>(3);
        for (VocabEntry e : nearPool) {
            String m = trimMeaning(e.meaning());
            if (m.isEmpty() || m.equals(correctMeaning)) continue;
            if (used.contains(m)) continue;
            distractors.add(m);
            used.add(m);
            if (distractors.size() == 3) break;
        }
        // Fallback: widen the search if the near pool had too few distinct meanings.
        if (distractors.size() < 3) {
            for (VocabEntry e : candidates) {
                String m = trimMeaning(e.meaning());
                if (m.isEmpty() || used.contains(m)) continue;
                distractors.add(m);
                used.add(m);
                if (distractors.size() == 3) break;
            }
        }

        // Degenerate book: pad with cheap variants rather than crashing.
        int pad = 1;
        while (distractors.size() < 3) {
            String filler = fillerTemplate.replace("{n}", String.valueOf(pad));
            if (used.add(filler)) distractors.add(filler);
            pad++;
        }

        List<String> displays = new ArrayList<>(4);
        displays.add(correctMeaning);
        displays.addAll(distractors);
        Collections.shuffle(displays, ThreadLocalRandom.current());

        List<Question.Option> options = new ArrayList<>(4);
        String correctId = "";
        for (int i = 0; i < displays.size() && i < IDS.length; i++) {
            String id = IDS[i];
            options.add(new Question.Option(id, displays.get(i)));
            if (displays.get(i).equals(correctMeaning)) correctId = id;
        }

        return new Question(correct.word(), correct.phonetic(),
                correct.example(), correct.exampleCn(), options, correctId);
    }

    private static String trimMeaning(String meaning) {
        if (meaning == null) return "";
        String m = meaning.replaceAll("\\s+", " ").trim();
        // Long multi-sense entries make the answer stand out; keep it readable.
        if (m.length() > 60) m = m.substring(0, 59).trim() + "…";
        return m;
    }
}
