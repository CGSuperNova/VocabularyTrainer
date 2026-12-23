package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.audience.Audience;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.study.StudySession;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.vocab.Question;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * One question per Dialog. The four meanings are rendered as four separate
 * buttons via DialogType.multiAction, and the body shows live progress,
 * accuracy and the result of the previous question.
 *
 * Each button carries its own callback with the expected question index so a
 * stale click from a previous Dialog cannot answer the wrong question.
 */
public final class StudyDialog {
    private StudyDialog() {}

    public static Dialog build(VocabularyTrainer plugin, StudySession session, Question question) {
        LanguageManager lang = plugin.lang();
        int current = session.index() + 1;
        int total = session.total();
        int answered = session.index();
        int correct = session.correctCount();
        String accuracy = answered == 0 ? "—" : Math.round((float) correct / answered * 100) + "%";

        String last;
        if (session.lastAnswerCorrect() == null) {
            last = lang.raw("study.last-none");
        } else if (session.lastAnswerCorrect()) {
            last = lang.raw("study.last-correct");
        } else {
            last = lang.raw("study.last-wrong");
        }

        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line(lang.raw("study.progress",
                LanguageManager.map("current", String.valueOf(current), "total", String.valueOf(total)))));
        body.add(DialogFactory.line(lang.raw("study.stats-line",
                LanguageManager.map("answered", String.valueOf(answered),
                        "correct", String.valueOf(correct), "accuracy", accuracy))));
        body.add(DialogFactory.line(lang.raw("study.last-question",
                LanguageManager.map("result", last))));
        body.add(DialogFactory.line(" "));
        body.add(DialogFactory.line("<gold><bold>" + question.word() + "</bold></gold>"));
        if (!question.phonetic().isEmpty()) {
            body.add(DialogFactory.line("<gray>[" + question.phonetic() + "]</gray>"));
        }
        if (!question.example().isEmpty()) {
            body.add(DialogFactory.line(" "));
            body.add(DialogFactory.line("<white>" + question.example() + "</white>"));
            if (!question.exampleCn().isEmpty()) {
                body.add(DialogFactory.line("<gray>" + question.exampleCn() + "</gray>"));
            }
        }
        body.add(DialogFactory.line(" "));
        body.add(DialogFactory.line(lang.raw("study.prompt")));

        UUID uuid = session.playerUuid();
        int expectedIndex = session.index();
        List<ActionButton> actions = new ArrayList<>();
        for (Question.Option option : question.options()) {
            String label = lang.raw("study.option-label",
                    LanguageManager.map("id", option.id().toUpperCase(Locale.ROOT),
                            "display", option.display()));
            actions.add(DialogFactory.optionButton(label, lang.raw("study.option-tooltip"), 380,
                    (view, audience) -> onSubmit(plugin, uuid, session, expectedIndex, option.id(), audience)));
        }

        return DialogFactory.build(
                Messages.of(lang.raw("study.title")),
                body,
                List.of(),
                DialogType.multiAction(actions).columns(1).build());
    }

    private static void onSubmit(VocabularyTrainer plugin, UUID uuid, StudySession session,
                                 int expectedIndex, String optionId, Audience audience) {
        if (!(audience instanceof Player player)) return;
        if (!plugin.isEnabled()) return;
        StudySession active = plugin.sessions().get(uuid);
        if (active == null || active != session || !player.isOnline()) return;
        // Ignore callbacks belonging to a question that has already been answered.
        if (session.index() != expectedIndex) return;
        Question question = session.current();
        if (question == null) return;

        boolean correct = session.answer(optionId);
        LanguageManager lang = plugin.lang();
        if (correct) {
            player.sendMessage(Messages.of(lang.raw("study.answer-correct")));
        } else {
            player.sendMessage(Messages.of(lang.raw("study.answer-wrong",
                    LanguageManager.map("answer", question.correctMeaning()))));
        }

        if (session.finished()) {
            plugin.ui().finishStudy(player, session);
        } else {
            player.showDialog(build(plugin, session, session.current()));
        }
    }
}
