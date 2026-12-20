package org.buzizi.com.vocabularyTrainer.vocab;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A loaded word book (one JSONL file). Entries are grouped by part of speech
 * so the question generator can pick same-pos distractors.
 */
public final class VocabBook {
    private final String id;
    private final String displayName;
    private final List<VocabEntry> entries;
    private final Map<String, List<VocabEntry>> byPos;

    public VocabBook(String id, String displayName, List<VocabEntry> entries) {
        this.id = id;
        this.displayName = displayName;
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));

        Map<String, List<VocabEntry>> grouped = new LinkedHashMap<>();
        for (VocabEntry e : entries) {
            String key = normalisePos(e.pos());
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(e);
        }
        Map<String, List<VocabEntry>> unmodifiable = new LinkedHashMap<>();
        grouped.forEach((k, v) -> unmodifiable.put(k, Collections.unmodifiableList(v)));
        this.byPos = Collections.unmodifiableMap(unmodifiable);
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public List<VocabEntry> entries() { return entries; }
    public int size() { return entries.size(); }

    public List<VocabEntry> byPos(String pos) {
        return byPos.getOrDefault(normalisePos(pos), List.of());
    }

    public List<String> partsOfSpeech() {
        return new ArrayList<>(byPos.keySet());
    }

    private static String normalisePos(String pos) {
        if (pos == null || pos.isBlank()) return "unknown";
        // "v.", "vt." and "vi." are all treated as verbs for distractor purposes.
        String p = pos.trim().toLowerCase();
        if (p.startsWith("v")) return "v";
        if (p.startsWith("n")) return "n";
        if (p.startsWith("adj") || p.equals("a")) return "adj";
        if (p.startsWith("adv") || p.equals("ad")) return "adv";
        return p;
    }
}
