package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import net.kyori.adventure.audience.Audience;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.checkin.CheckInService;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Main menu - implemented as a multiAction Dialog (no Inventory GUI).
 */
public final class MainMenuDialog {
    private MainMenuDialog() {}

    public static Dialog build(VocabularyTrainer plugin, UUID uuid, String playerName) {
        CheckInService checkIn = plugin.checkIn();
        boolean done = checkIn.completedToday(uuid);
        int streak = checkIn.currentStreak(uuid);
        String book = plugin.selectedBook(uuid);

        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line("<bold><dark_aqua>词汇训练 VocabularyTrainer</dark_aqua></bold>"));
        body.add(DialogFactory.line(" "));
        if (done) {
            body.add(DialogFactory.line("<green>今日已打卡 - 连续 <gold>" + streak + "</gold> 天</green>"));
        } else {
            body.add(DialogFactory.line("<yellow>今日尚未打卡 - 完成一次学习即可打卡</yellow>"));
            body.add(DialogFactory.line("<gray>当前连续：<gold>" + streak + "</gold> 天</gray>"));
        }
        body.add(DialogFactory.line("<gray>当前词书：<white>" + book + "</white></gray>"));
        body.add(DialogFactory.line(" "));

        String learnLabel = done
                ? "<gray>今日已完成（连续 " + streak + " 天）</gray>"
                : "<green>开始学习</green>";

        List<ActionButton> actions = new ArrayList<>();
        actions.add(DialogFactory.button(learnLabel, "完成一组题目并获得奖励",
                (view, audience) -> onLearn(plugin, audience, done)));
        actions.add(DialogFactory.button("<aqua>选择词书</aqua>", "切换要学习的词书",
                (view, audience) -> plugin.ui().showBookList(audience)));
        actions.add(DialogFactory.button("<light_purple>查看统计</light_purple>", "查看打卡与正确率",
                (view, audience) -> {
                    if (audience instanceof org.bukkit.entity.Player p) {
                        plugin.ui().showStats(p, uuid);
                    }
                }));
        actions.add(DialogFactory.closeButton("<gray>关闭</gray>"));

        return DialogFactory.multiAction(
                "<dark_aqua>词汇训练 - 主菜单</dark_aqua>", body, actions);
    }

    private static void onLearn(VocabularyTrainer plugin, Audience audience, boolean doneToday) {
        if (!(audience instanceof org.bukkit.entity.Player player)) return;
        if (doneToday) {
            player.showDialog(DialogFactory.notice(
                    "<dark_aqua>提示</dark_aqua>",
                    DialogFactory.lines("<yellow>今日已完成打卡，明天再来吧！</yellow>"),
                    DialogFactory.closeButton("<gray>关闭</gray>")));
            return;
        }
        plugin.ui().startStudy(player, plugin.selectedBook(player.getUniqueId()));
    }
}
