package org.buzizi.com.vocabularyTrainer.reward;

import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.util.SchedulerBridge;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Grants rewards. All Vault/command calls are executed on the main thread.
 *
 * Completion MONEY/EXP rewards scale with accuracy (when enabled) and with
 * the number of words actually studied in the session relative to
 * {@code completion.base-count}. Milestone rewards are streak-based and only
 * scale with accuracy, matching previous behaviour.
 */
public final class RewardService {
    private final VocabularyTrainer plugin;
    private final RewardConfig config;
    private final EconomyManager economy;

    /** A reward ready to be granted, with the multiplier computed up-front. */
    private record PlannedReward(RewardConfig.Reward reward, double multiplier, boolean milestone) {}

    public RewardService(VocabularyTrainer plugin, RewardConfig config, EconomyManager economy) {
        this.plugin = plugin;
        this.config = config;
        this.economy = economy;
    }

    public RewardConfig config() { return config; }

    /**
     * Grant rewards for a finished session and return the summary lines that
     * are shown in the result dialog. {@code wordCount} is the number of words
     * actually completed in the session.
     */
    public List<String> grant(Player player, double accuracy, boolean firstToday,
                              int streak, String bookId, int wordCount) {
        List<String> summary = new ArrayList<>();
        if (!config.enabled()) return summary;

        LanguageManager lang = plugin.lang();
        double accuracyMult = config.accuracyMultiplier()
                ? Math.max(0.0, Math.min(1.0, accuracy)) : 1.0;
        double countMult = config.countScaling() && wordCount > 0
                ? (double) wordCount / config.baseCount() : 1.0;

        boolean willGrantCompletion = !config.dailyFirstOnly() || firstToday;
        List<PlannedReward> planned = new ArrayList<>();
        if (willGrantCompletion) {
            double completionMult = accuracyMult * countMult;
            for (RewardConfig.Reward reward : config.completionFor(bookId)) {
                planned.add(new PlannedReward(reward, completionMult, false));
            }
        }
        for (RewardConfig.Reward reward : config.milestoneFor(bookId, streak)) {
            planned.add(new PlannedReward(reward, accuracyMult, true));
        }

        SchedulerBridge.runSync(plugin, () -> {
            if (!plugin.isEnabled()) return;
            for (PlannedReward plannedReward : planned) {
                RewardConfig.Reward reward = plannedReward.reward();
                double multiplier = plannedReward.multiplier();
                switch (reward.type()) {
                    case MONEY -> {
                        double amount = round2(effectiveAmount(reward, multiplier));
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
                                    LanguageManager.map("amount", formatAmount(amount)))));
                        }
                    }
                    case EXP -> {
                        int amount = (int) Math.round(effectiveAmount(reward, multiplier));
                        if (amount > 0) {
                            player.giveExp(amount);
                            player.sendMessage(Messages.of(lang.raw("reward.exp-gained",
                                    LanguageManager.map("amount", String.valueOf(amount)))));
                        }
                    }
                    case COMMAND -> {
                        String cmd = reward.command()
                                .replace("%player%", player.getName())
                                .replace("%uuid%", player.getUniqueId().toString())
                                .replace("%count%", String.valueOf(wordCount));
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                    }
                    case PERMISSION -> {
                        try {
                            // No tick count => the attachment lasts until the plugin disables,
                            // which is the intended "persistent for this session" behaviour.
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

        // Build a textual preview synchronously using the same multipliers.
        for (PlannedReward plannedReward : planned) {
            RewardConfig.Reward reward = plannedReward.reward();
            double multiplier = plannedReward.multiplier();
            // Do not advertise numeric rewards that round/skip to zero.
            if ((reward.type() == RewardConfig.Type.MONEY || reward.type() == RewardConfig.Type.EXP)
                    && effectiveAmount(reward, multiplier) <= 0) {
                continue;
            }
            String description = describe(reward, multiplier);
            if (plannedReward.milestone()) {
                summary.add(lang.raw("reward.milestone",
                        LanguageManager.map("streak", String.valueOf(streak), "reward", description)));
            } else {
                summary.add(description);
            }
        }
        return summary;
    }

    private static double effectiveAmount(RewardConfig.Reward reward, double multiplier) {
        return reward.amount() * multiplier;
    }

    private String describe(RewardConfig.Reward r, double multiplier) {
        LanguageManager lang = plugin.lang();
        return switch (r.type()) {
            case MONEY -> lang.raw("reward.money",
                    LanguageManager.map("amount", formatAmount(round2(effectiveAmount(r, multiplier)))));
            case EXP -> lang.raw("reward.exp",
                    LanguageManager.map("amount", String.valueOf((int) Math.round(effectiveAmount(r, multiplier)))));
            case COMMAND -> lang.raw("reward.command");
            case PERMISSION -> lang.raw("reward.permission",
                    LanguageManager.map("permission", r.permission()));
        };
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static String formatAmount(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
