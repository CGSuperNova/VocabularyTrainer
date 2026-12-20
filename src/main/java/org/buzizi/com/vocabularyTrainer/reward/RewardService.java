package org.buzizi.com.vocabularyTrainer.reward;

import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.util.Messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Grants rewards. All Vault/command calls are executed on the main thread.
 */
public final class RewardService {
    private final VocabularyTrainer plugin;
    private final RewardConfig config;
    private final EconomyManager economy;

    public RewardService(VocabularyTrainer plugin, RewardConfig config, EconomyManager economy) {
        this.plugin = plugin;
        this.config = config;
        this.economy = economy;
    }

    public RewardConfig config() { return config; }

    /**
     * Represents a summary line to show in the result dialog.
     */
    public record Grant(String message) {}

    /**
     * Schedule reward granting on the main thread and return a list of summary
     * strings that will be filled in once grants are executed.
     */
    public List<String> grant(Player player, double accuracy, boolean firstToday, int streak, String bookId) {
        List<String> summary = new ArrayList<>();
        if (!config.enabled()) return summary;
        List<RewardConfig.Reward> completionRewards = config.completionFor(bookId);

        Bukkit.getScheduler().runTask(plugin, () -> {
            List<RewardConfig.Reward> toGrant = new ArrayList<>();

            // Completion reward: only on first completion of the day when configured.
            if (!config.dailyFirstOnly() || firstToday) {
                toGrant.addAll(completionRewards);
            }
            // Streak milestone reward: only when the streak exactly hits the milestone.
            toGrant.addAll(config.milestoneFor(bookId, streak));

            double multiplier = config.accuracyMultiplier() ? Math.max(0.0, Math.min(1.0, accuracy)) : 1.0;

            for (RewardConfig.Reward reward : toGrant) {
                switch (reward.type()) {
                    case MONEY -> {
                        double amount = round2(reward.amount() * multiplier);
                        if (amount <= 0) break;
                        if (!economy.isAvailable()) {
                            plugin.getLogger().warning(
                                    "Vault economy unavailable - skipped MONEY reward for " + player.getName());
                            player.sendMessage(Messages.of(
                                    "<yellow>[词汇训练] 经济系统不可用，金币奖励已跳过。</yellow>"));
                            break;
                        }
                        EconomyResponse response = economy.deposit(player, amount);
                        if (response == null || !response.transactionSuccess()) {
                            String reason = response == null ? "no response" : response.errorMessage;
                            plugin.getLogger().warning(
                                    "MONEY reward failed for " + player.getName() + ": " + reason);
                            player.sendMessage(Messages.of(
                                    "<yellow>[词汇训练] 奖励发放失败，请联系管理员。</yellow>"));
                        } else {
                            player.sendMessage(Messages.of(
                                    "<green>[词汇训练] 获得金币：&e" + amount + "</green>"));
                        }
                    }
                    case EXP -> {
                        int amount = (int) Math.round(reward.amount() * multiplier);
                        if (amount > 0) {
                            player.giveExp(amount);
                            player.sendMessage(Messages.of(
                                    "<green>[词汇训练] 获得经验：&e" + amount + "</green>"));
                        }
                    }
                    case COMMAND -> {
                        String cmd = reward.command()
                                .replace("%player%", player.getName())
                                .replace("%uuid%", player.getUniqueId().toString());
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                    }
                    case PERMISSION -> {
                        try {
                            // No tick count => the attachment lasts until the plugin disables,
                            // which is the intended "persistent for this session" behaviour.
                            PermissionAttachment attachment =
                                    player.addAttachment(plugin, reward.permission(), true);
                            plugin.getLogger().info("Granted permission " + reward.permission()
                                    + " to " + player.getName());
                        } catch (Throwable t) {
                            plugin.getLogger().warning(
                                    "Failed to grant permission " + reward.permission() + ": " + t.getMessage());
                        }
                    }
                }
            }
        });

        // Build a textual preview synchronously for the result dialog.
        if (!config.enabled()) return summary;
        boolean willGrant = config.dailyFirstOnly() ? firstToday : true;
        if (willGrant) {
            for (RewardConfig.Reward r : completionRewards) {
                summary.add(describe(r));
            }
        }
        for (RewardConfig.Reward r : config.milestoneFor(bookId, streak)) {
            summary.add("连续 " + streak + " 天：" + describe(r));
        }
        return summary;
    }

    private static String describe(RewardConfig.Reward r) {
        return switch (r.type()) {
            case MONEY -> "金币 " + r.amount();
            case EXP -> "经验 " + (int) r.amount();
            case COMMAND -> "命令奖励";
            case PERMISSION -> "权限 " + r.permission();
        };
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
