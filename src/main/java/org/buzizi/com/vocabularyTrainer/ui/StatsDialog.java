package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import org.buzizi.com.vocabularyTrainer.storage.PlayerData;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Statistics dialog.
 */
public final class StatsDialog {
    private StatsDialog() {}

    public static Dialog build(LanguageManager lang, PlayerData data, int currentStreak) {
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line(lang.raw("stats.heading")));
        body.add(DialogFactory.line(" "));
        body.add(DialogFactory.line(lang.raw("stats.player",
                LanguageManager.map("name", data.name()))));
        body.add(DialogFactory.line(lang.raw("stats.streak",
                LanguageManager.map("streak", String.valueOf(currentStreak)))));
        body.add(DialogFactory.line(lang.raw("stats.total-checkins",
                LanguageManager.map("count", String.valueOf(data.totalCheckins())))));
        body.add(DialogFactory.line(lang.raw("stats.total-sessions",
                LanguageManager.map("count", String.valueOf(data.totalSessions())))));
        body.add(DialogFactory.line(lang.raw("stats.last-checkin",
                LanguageManager.map("date", data.lastCheckinDate().isEmpty()
                        ? lang.raw("common.none") : data.lastCheckinDate()))));
        float rate = data.totalAnswers() == 0 ? 0f : (float) data.correctAnswers() / data.totalAnswers();
        body.add(DialogFactory.line(lang.raw("stats.accuracy",
                LanguageManager.map("accuracy", String.valueOf(Math.round(rate * 100)),
                        "correct", String.valueOf(data.correctAnswers()),
                        "total", String.valueOf(data.totalAnswers())))));
        body.add(DialogFactory.line(lang.raw("stats.book",
                LanguageManager.map("book", data.bookId()))));

        return DialogFactory.notice(
                lang.raw("stats.title"),
                body,
                DialogFactory.closeButton(lang.raw("common.close")));
    }
}
