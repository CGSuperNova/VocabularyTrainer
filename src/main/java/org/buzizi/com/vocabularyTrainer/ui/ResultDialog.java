package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import org.buzizi.com.vocabularyTrainer.checkin.CheckInService;
import org.buzizi.com.vocabularyTrainer.study.StudySession;

import java.util.ArrayList;
import java.util.List;

/**
 * Result dialog shown after a session finishes.
 */
public final class ResultDialog {
    private ResultDialog() {}

    public static Dialog build(int correct, int total, float accuracy,
                               boolean checkedIn, int streak, List<String> rewards) {
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line("<bold><gold>学习完成！</gold></bold>"));
        body.add(DialogFactory.line(" "));
        body.add(DialogFactory.line("<gray>本次正确率：<white>"
                + Math.round(accuracy * 100) + "%</white> （" + correct + "/" + total + "）</gray>"));
        body.add(DialogFactory.line("<gray>今日打卡：<" + (checkedIn ? "green>已完成" : "red>未完成") + "</gray>"));
        body.add(DialogFactory.line("<gray>当前连续：<gold>" + streak + "</gold> 天</gray>"));
        if (!rewards.isEmpty()) {
            body.add(DialogFactory.line(" "));
            body.add(DialogFactory.line("<aqua>本次奖励：</aqua>"));
            for (String reward : rewards) {
                body.add(DialogFactory.line("<white>- " + reward + "</white>"));
            }
        }
        body.add(DialogFactory.line(" "));
        body.add(DialogFactory.line("<gray>输入 /vocab status 查看完整统计</gray>"));

        return DialogFactory.notice(
                "<dark_aqua>词汇训练 - 结果</dark_aqua>",
                body,
                DialogFactory.closeButton("<green>完成</green>"));
    }
}
