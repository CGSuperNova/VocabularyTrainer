package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Result dialog shown after a session finishes.
 */
public final class ResultDialog {
    private ResultDialog() {}

    public static Dialog build(LanguageManager lang, int correct, int total, float accuracy,
                               boolean checkedIn, int streak, List<String> rewards) {
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line(lang.raw("result.heading")));
        body.add(DialogFactory.line(" "));
        body.add(DialogFactory.line(lang.raw("result.accuracy",
                LanguageManager.map("accuracy", String.valueOf(Math.round(accuracy * 100)),
                        "correct", String.valueOf(correct), "total", String.valueOf(total)))));
        body.add(DialogFactory.line(lang.raw("result.checked-in",
                LanguageManager.map("color", checkedIn ? "green" : "red",
                        "text", lang.raw(checkedIn ? "result.checked-in-yes" : "result.checked-in-no")))));
        body.add(DialogFactory.line(lang.raw("result.streak",
                LanguageManager.map("streak", String.valueOf(streak)))));
        if (!rewards.isEmpty()) {
            body.add(DialogFactory.line(" "));
            body.add(DialogFactory.line(lang.raw("result.rewards-header")));
            for (String reward : rewards) {
                body.add(DialogFactory.line(lang.raw("result.reward-entry",
                        LanguageManager.map("reward", reward))));
            }
        }
        body.add(DialogFactory.line(" "));
        body.add(DialogFactory.line(lang.raw("result.footer")));

        return DialogFactory.notice(
                lang.raw("result.title"),
                body,
                DialogFactory.closeButton(lang.raw("common.done")));
    }
}
