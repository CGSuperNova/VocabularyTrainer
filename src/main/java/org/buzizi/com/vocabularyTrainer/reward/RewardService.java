package org.buzizi.com.vocabularyTrainer.reward;

import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;

import java.util.ArrayList;
import java.util.List;
import org.buzizi.com.vocabularyTrainer.util.SchedulerBridge;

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
     * Schedule reward granting on the main thread and return a list of summary
     * strings that will be shown in the result dialog.
     */
    public List<String> grant(Player player, double accuracy, boolean firstToday, int streak, String bookId) {
        List<String> summary = new ArrayList<>();
        if (!config.enabled()) return summary;
        List<RewardConfig.Reward> completionRewards = config.completionFor(bookId);
        LanguageManager lang = plugin.lang();

        SchedulerBridge.runSync(plugin, () -> {
            if (!plugin.isEnabled()) return;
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
                            plugin.getLogger().warning(lang.raw("log.economy-unavailable",
                                    LanguageManager.map("player", player.getName())));
                            player.sendMessage(Messages.of(lang.raw("reward.economy-unavailable")));
                            break;
                        }
                        EconomyResponse response = economy.deposit(player, amount);
                        if (response == null || !response.transactionSuccess()) {
                            String reason = response == null ? "no response" : response.errorMessage;
                            plugin.getLogger().warning(lang.raw("log.money-failed",
                                    LanguageManager.map("player", player.getName(), "reason", reason)));
                            player.sendMessage(Messages.of(lang.raw("reward.failed")));
                        } else {
                            player.sendMessage(Messages.of(lang.raw("reward.money-gained",
                                    LanguageManager.map("amount", String.valueOf(amount)))));
                        }
                    }
                    case EXP -> {
                        int amount = (int) Math.round(reward.amount() * multiplier);
                        if (amount > 0) {
                            player.giveExp(amount);
                            player.sendMessage(Messages.of(lang.raw("reward.exp-gained",
                                    LanguageManager.map("amount", String.valueOf(amount)))));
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
                            plugin.getLogger().info(lang.raw("log.permission-granted",
                                    LanguageManager.map("permission", reward.permission(),
                                            "player", player.getName())));
                        } catch (Throwable t) {
                            plugin.getLogger().warning(lang.raw("log.permission-failed",
                                    LanguageManager.map("permission", reward.permission(),
                                            "reason", String.valueOf(t.getMessage()))));
                        }
                    }
                }
            }
        });

        // Build a textual preview synchronously for the result dialog.
        boolean willGrant = config.dailyFirstOnly() ? firstToday : true;
        if (willGrant) {
            for (RewardConfig.Reward r : completionRewards) {
                summary.add(describe(r));
            }
        }
        for (RewardConfig.Reward r : config.milestoneFor(bookId, streak)) {
            summary.add(lang.raw("reward.milestone",
                    LanguageManager.map("streak", String.valueOf(streak), "reward", describe(r))));
        }
        return summary;
    }

    private String describe(RewardConfig.Reward r) {
        LanguageManager lang = plugin.lang();
        return switch (r.type()) {
            case MONEY -> lang.raw("reward.money",
                    LanguageManager.map("amount", String.valueOf(r.amount())));
            case EXP -> lang.raw("reward.exp",
                    LanguageManager.map("amount", String.valueOf((int) r.amount())));
            case COMMAND -> lang.raw("reward.command");
            case PERMISSION -> lang.raw("reward.permission",
                    LanguageManager.map("permission", r.permission()));
        };
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
