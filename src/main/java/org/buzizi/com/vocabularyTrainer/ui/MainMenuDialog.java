package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import net.kyori.adventure.audience.Audience;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.checkin.CheckInService;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Main menu - implemented as a multiAction Dialog (no Inventory GUI).
 */
public final class MainMenuDialog {
    private MainMenuDialog() {}

    public static Dialog build(VocabularyTrainer plugin, UUID uuid, String playerName) {
        LanguageManager lang = plugin.lang();
        CheckInService checkIn = plugin.checkIn();
        boolean done = checkIn.completedToday(uuid);
        int streak = checkIn.currentStreak(uuid);
        int wordCount = checkIn.preferredWordCount(uuid);
        String book = plugin.selectedBook(uuid);

        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line(lang.raw("menu.heading")));
        body.add(DialogFactory.line(" "));
        if (done) {
            body.add(DialogFactory.line(lang.raw("menu.checked-in",
                    LanguageManager.map("streak", String.valueOf(streak)))));
        } else {
            body.add(DialogFactory.line(lang.raw("menu.not-checked-in")));
            body.add(DialogFactory.line(lang.raw("menu.current-streak",
                    LanguageManager.map("streak", String.valueOf(streak)))));
        }
        body.add(DialogFactory.line(lang.raw("menu.current-book",
                LanguageManager.map("book", book))));
        body.add(DialogFactory.line(lang.raw("menu.word-count",
                LanguageManager.map("count", String.valueOf(wordCount)))));
        body.add(DialogFactory.line(" "));

        String learnLabel = done
                ? lang.raw("menu.learn-done-button", LanguageManager.map("streak", String.valueOf(streak)))
                : lang.raw("menu.learn-button");

        List<ActionButton> actions = new ArrayList<>();
        actions.add(DialogFactory.button(learnLabel, lang.raw("menu.learn-tooltip"),
                (view, audience) -> onLearn(plugin, audience, done)));
        actions.add(DialogFactory.button(lang.raw("menu.select-book-button"),
                lang.raw("menu.select-book-tooltip"),
                (view, audience) -> plugin.ui().showBookList(audience)));
        actions.add(DialogFactory.button(lang.raw("menu.stats-button"),
                lang.raw("menu.stats-tooltip"),
                (view, audience) -> {
                    if (audience instanceof org.bukkit.entity.Player p) {
                        plugin.ui().showStats(p, uuid);
                    }
                }));
        actions.add(DialogFactory.closeButton(lang.raw("common.close")));

        return DialogFactory.multiAction(lang.raw("menu.title"), body, actions);
    }

    private static void onLearn(VocabularyTrainer plugin, Audience audience, boolean doneToday) {
        if (!(audience instanceof org.bukkit.entity.Player player)) return;
        if (!plugin.isEnabled()) return;
        if (doneToday) {
            player.showDialog(DialogFactory.notice(
                    plugin.lang().raw("common.notice-title"),
                    DialogFactory.lines(plugin.lang().raw("menu.already-checked-in")),
                    DialogFactory.closeButton(plugin.lang().raw("common.close"))));
            return;
        }
        plugin.ui().promptStudy(player, plugin.selectedBook(player.getUniqueId()));
    }
}
