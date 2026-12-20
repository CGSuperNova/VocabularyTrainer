package org.buzizi.com.vocabularyTrainer.vocab;

import java.util.Objects;

/**
 * A single vocabulary entry loaded from a JSONL word book.
 */
public final class VocabEntry {
    private final String word;
    private final String phonetic;
    private final String meaning;
    private final String pos;
    private final String example;
    private final String exampleCn;
    private final String bookId;

    public VocabEntry(String word, String phonetic, String meaning, String pos,
                      String example, String exampleCn, String bookId) {
        this.word = word == null ? "" : word;
        this.phonetic = phonetic == null ? "" : phonetic;
        this.meaning = meaning == null ? "" : meaning;
        this.pos = pos == null ? "" : pos;
        this.example = example == null ? "" : example;
        this.exampleCn = exampleCn == null ? "" : exampleCn;
        this.bookId = bookId == null ? "" : bookId;
    }

    public String word() { return word; }
    public String phonetic() { return phonetic; }
    public String meaning() { return meaning; }
    public String pos() { return pos; }
    public String example() { return example; }
    public String exampleCn() { return exampleCn; }
    public String bookId() { return bookId; }

    public boolean hasMeaning() { return !meaning.isEmpty(); }

    @Override
    public String toString() {
        return word + " (" + pos + ") " + meaning;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VocabEntry other)) return false;
        return word.equals(other.word)
                && meaning.equals(other.meaning)
                && bookId.equals(other.bookId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(word, meaning, bookId);
    }
}
