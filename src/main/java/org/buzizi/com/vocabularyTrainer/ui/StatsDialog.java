package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import org.buzizi.com.vocabularyTrainer.storage.PlayerData;

import java.util.ArrayList;
import java.util.List;

/**
 * Statistics dialog.
 */
public final class StatsDialog {
    private StatsDialog() {}

    public static Dialog build(PlayerData data, int currentStreak) {
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line("<bold><dark_aqua>学习统计</dark_aqua></bold>"));
        body.add(DialogFactory.line(" "));
        body.add(DialogFactory.line("<gray>玩家：<white>" + data.name() + "</white></gray>"));
        body.add(DialogFactory.line("<gray>当前连续：<gold>" + currentStreak + "</gold> 天</gray>"));
        body.add(DialogFactory.line("<gray>累计打卡：<white>" + data.totalCheckins() + "</white> 天</gray>"));
        body.add(DialogFactory.line("<gray>完成会话：<white>" + data.totalSessions() + "</white> 次</gray>"));
        body.add(DialogFactory.line("<gray>最近打卡：<white>"
                + (data.lastCheckinDate().isEmpty() ? "无" : data.lastCheckinDate()) + "</white></gray>"));
        float rate = data.totalAnswers() == 0 ? 0f : (float) data.correctAnswers() / data.totalAnswers();
        body.add(DialogFactory.line("<gray>累计正确率：<white>" + Math.round(rate * 100)
                + "%</white> （" + data.correctAnswers() + "/" + data.totalAnswers() + "）</gray>"));
        body.add(DialogFactory.line("<gray>常用词书：<white>" + data.bookId() + "</white></gray>"));

        return DialogFactory.notice(
                "<dark_aqua>词汇训练 - 统计</dark_aqua>",
                body,
                DialogFactory.closeButton("<gray>关闭</gray>"));
    }
}
