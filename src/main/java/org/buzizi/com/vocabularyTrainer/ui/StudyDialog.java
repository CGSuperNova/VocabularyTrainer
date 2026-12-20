package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import net.kyori.adventure.audience.Audience;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.study.StudySession;
import org.buzizi.com.vocabularyTrainer.vocab.Question;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One question per Dialog. The callback validates the session is still active
 * before recording an answer, then the next Dialog is built and shown.
 */
public final class StudyDialog {
    private StudyDialog() {}

    public static final String INPUT_KEY = "meaning";

    public static Dialog build(VocabularyTrainer plugin, StudySession session, Question question) {
        int index = session.index() + 1;
        int total = session.total();

        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line("<gray>第 " + index + " / " + total + " 题 - 《" + session.bookId() + "》</gray>"));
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
        body.add(DialogFactory.line("<aqua>请选择正确的中文释义：</aqua>"));

        List<SingleOptionDialogInput.OptionEntry> entries = new ArrayList<>();
        for (int i = 0; i < question.options().size(); i++) {
            Question.Option option = question.options().get(i);
            entries.add(DialogFactory.option(option.id(), option.display(), i == 0));
        }
        DialogInput input = DialogFactory.singleOption(INPUT_KEY, "正确答案", entries, 380);

        UUID uuid = session.playerUuid();
        return DialogFactory.build(
                org.buzizi.com.vocabularyTrainer.util.Messages.of("<dark_aqua>词汇训练 - 答题</dark_aqua>"),
                body,
                List.of(input),
                io.papermc.paper.registry.data.dialog.type.DialogType.notice(
                        DialogFactory.button("<green>提交答案</green>", "提交当前选择并进入下一题",
                                (view, audience) -> onSubmit(plugin, uuid, session, view, audience))));
    }

    private static void onSubmit(VocabularyTrainer plugin, UUID uuid, StudySession session,
                                 DialogResponseView view, Audience audience) {
        // Callback may outlive the session (logout / server restart / stale click).
        if (!(audience instanceof Player player)) return;
        StudySession active = plugin.sessions().get(uuid);
        if (active == null || active != session || !player.isOnline()) return;

        String selected = view == null ? null : view.getText(INPUT_KEY);
        if (selected == null || selected.isBlank()) {
            player.sendMessage(org.buzizi.com.vocabularyTrainer.util.Messages.of(
                    "<red>[词汇训练] 请先选择一个答案。</red>"));
            return;
        }

        Question question = session.current();
        boolean correct = session.answer(selected);
        if (correct) {
            player.sendMessage(org.buzizi.com.vocabularyTrainer.util.Messages.of(
                    "<green>[词汇训练] 回答正确！</green>"));
        } else {
            player.sendMessage(org.buzizi.com.vocabularyTrainer.util.Messages.of(
                    "<red>[词汇训练] 回答错误，正确答案是：<yellow>"
                            + (question == null ? "" : question.correctMeaning()) + "</yellow></red>"));
        }

        if (session.finished()) {
            plugin.ui().finishStudy(player, session);
        } else {
            player.showDialog(build(plugin, session, session.current()));
        }
    }
}
