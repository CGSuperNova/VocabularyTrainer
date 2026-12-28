package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.audience.Audience;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.util.WordCount;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Dialog shown before a study session so the player can pick the daily
 * check-in word count. Values run from 5 to 200 in steps of 5; the option
 * list is rendered with a single-option Dialog input.
 */
public final class WordCountDialog {
    private static final String INPUT_KEY = "word_count";

    private WordCountDialog() {}

    public static Dialog build(VocabularyTrainer plugin, UUID uuid, String bookId) {
        LanguageManager lang = plugin.lang();
        int current = plugin.checkIn().preferredWordCount(uuid);

        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line(lang.raw("word-count.heading")));
        body.add(DialogFactory.line(lang.raw("word-count.book",
                LanguageManager.map("book", bookId))));
        body.add(DialogFactory.line(lang.raw("word-count.description",
                LanguageManager.map("min", String.valueOf(WordCount.MIN),
                        "max", String.valueOf(WordCount.MAX),
                        "step", String.valueOf(WordCount.STEP)))));
        body.add(DialogFactory.line(lang.raw("word-count.current",
                LanguageManager.map("count", String.valueOf(current)))));
        if (plugin.rewards() != null && plugin.rewards().config().countScaling()) {
            body.add(DialogFactory.line(lang.raw("word-count.reward-note",
                    LanguageManager.map("base", String.valueOf(plugin.rewards().config().baseCount())))));
        }
        body.add(DialogFactory.line(" "));

        List<SingleOptionDialogInput.OptionEntry> entries = new ArrayList<>();
        for (int n : WordCount.options()) {
            entries.add(DialogFactory.option(String.valueOf(n),
                    lang.raw("word-count.option", LanguageManager.map("count", String.valueOf(n))),
                    n == current));
        }
        List<DialogInput> inputs = List.of(DialogFactory.singleOption(
                INPUT_KEY, lang.raw("word-count.label"), entries, 200));

        List<ActionButton> actions = new ArrayList<>();
        actions.add(DialogFactory.button(lang.raw("word-count.confirm"),
                lang.raw("word-count.confirm-tooltip"),
                (view, audience) -> onConfirm(plugin, bookId, current, view.getText(INPUT_KEY), audience)));
        actions.add(DialogFactory.closeButton(lang.raw("common.back")));

        return DialogFactory.build(
                Messages.of(lang.raw("word-count.title")),
                body,
                inputs,
                DialogType.multiAction(actions).columns(1).build());
    }

    private static void onConfirm(VocabularyTrainer plugin, String bookId, int fallback,
                                  String raw, Audience audience) {
        if (!(audience instanceof Player player)) return;
        if (!plugin.isEnabled()) return;
        int selected = fallback;
        if (raw != null && !raw.isBlank()) {
            try {
                selected = Integer.parseInt(raw.trim());
            } catch (NumberFormatException ignored) {
                selected = fallback;
            }
        }
        plugin.ui().startStudy(player, bookId, WordCount.normalize(selected));
    }
}
