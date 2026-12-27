package org.buzizi.com.vocabularyTrainer.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.util.SchedulerBridge;

/**
 * Resolves today's check-in state on join and cleans up stale sessions.
 * Vault may load late; the EconomyManager retries lazily when needed.
 * Also delivers pending update / language suggestions to joining admins.
 */
public final class PlayerJoinListener implements Listener {
    private final VocabularyTrainer plugin;

    public PlayerJoinListener(VocabularyTrainer plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        var player = event.getPlayer();
        // Warm the cache off the main thread; resolveToday is dynamic.
        SchedulerBridge.runAsync(plugin, () -> {
            if (!plugin.isEnabled()) return;
            plugin.checkIn().data(player.getUniqueId());
            plugin.checkIn().currentStreak(player.getUniqueId());
        });
        plugin.sessions().invalidate(player.getUniqueId());
        plugin.updateChecker().notifyAdmin(player);
        plugin.languageDetector().notifyAdmin(player);
    }
}
