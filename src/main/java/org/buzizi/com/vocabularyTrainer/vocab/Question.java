package org.buzizi.com.vocabularyTrainer.vocab;

import java.util.List;

/**
 * A generated multiple-choice question. Each option has an id that is sent
 * back by the Dialog singleOption input and a display text for the player.
 */
public final class Question {
    public record Option(String id, String display) {}

    private final String word;
    private final String phonetic;
    private final String example;
    private final String exampleCn;
    private final List<Option> options;
    private final String correctOptionId;

    public Question(String word, String phonetic, String example, String exampleCn,
                    List<Option> options, String correctOptionId) {
        this.word = word;
        this.phonetic = phonetic;
        this.example = example;
        this.exampleCn = exampleCn;
        this.options = List.copyOf(options);
        this.correctOptionId = correctOptionId;
    }

    public String word() { return word; }
    public String phonetic() { return phonetic; }
    public String example() { return example; }
    public String exampleCn() { return exampleCn; }
    public List<Option> options() { return options; }
    public String correctOptionId() { return correctOptionId; }

    public String correctMeaning() {
        for (Option o : options) {
            if (o.id().equals(correctOptionId)) return o.display();
        }
        return "";
    }

    public boolean isCorrect(String optionId) {
        return correctOptionId.equals(optionId);
    }
}
