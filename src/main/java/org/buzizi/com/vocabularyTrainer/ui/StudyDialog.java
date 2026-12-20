package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.audience.Audience;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.study.StudySession;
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
        int current = session.index() + 1;
        int total = session.total();
        int answered = session.index();
        int correct = session.correctCount();
        String accuracy = answered == 0 ? "—" : Math.round((float) correct / answered * 100) + "%";

        String last;
        if (session.lastAnswerCorrect() == null) {
            last = "<gray>—</gray>";
        } else if (session.lastAnswerCorrect()) {
            last = "<green>√ 正确</green>";
        } else {
            last = "<red>× 错误</red>";
        }

        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line("<gray>进度：<white>" + current + " / " + total + "</white> 题</gray>"));
        body.add(DialogFactory.line("<gray>已答：<white>" + answered + "</white> 题 · 正确：<green>"
                + correct + "</green> 题 · 正确率：<aqua>" + accuracy + "</aqua></gray>"));
        body.add(DialogFactory.line("<gray>上一题：" + last + "</gray>"));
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
        body.add(DialogFactory.line("<aqua>请选择正确的中文释义（点击下方按钮）：</aqua>"));

        UUID uuid = session.playerUuid();
        int expectedIndex = session.index();
        List<ActionButton> actions = new ArrayList<>();
        for (Question.Option option : question.options()) {
            String label = "<white>" + option.id().toUpperCase(Locale.ROOT) + ". "
                    + option.display() + "</white>";
            actions.add(DialogFactory.optionButton(label, "选择该释义", 380,
                    (view, audience) -> onSubmit(plugin, uuid, session, expectedIndex, option.id(), audience)));
        }

        return DialogFactory.build(
                Messages.of("<dark_aqua>词汇训练 - 答题</dark_aqua>"),
                body,
                List.of(),
                DialogType.multiAction(actions).columns(1).build());
    }

    private static void onSubmit(VocabularyTrainer plugin, UUID uuid, StudySession session,
                                 int expectedIndex, String optionId, Audience audience) {
        if (!(audience instanceof Player player)) return;
        StudySession active = plugin.sessions().get(uuid);
        if (active == null || active != session || !player.isOnline()) return;
        // Ignore callbacks belonging to a question that has already been answered.
        if (session.index() != expectedIndex) return;
        Question question = session.current();
        if (question == null) return;

        boolean correct = session.answer(optionId);
        if (correct) {
            player.sendMessage(Messages.of("<green>[词汇训练] 回答正确！</green>"));
        } else {
            player.sendMessage(Messages.of("<red>[词汇训练] 回答错误，正确答案是：<yellow>"
                    + question.correctMeaning() + "</yellow></red>"));
        }

        if (session.finished()) {
            plugin.ui().finishStudy(player, session);
        } else {
            player.showDialog(build(plugin, session, session.current()));
        }
    }
}
