package org.buzizi.com.vocabularyTrainer.util;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * Folia-safe scheduling bridge.
 *
 * Folia (and Paper's region-threaded fork family) forbids
 * {@code Bukkit.getScheduler()}, throwing UnsupportedOperationException.
 * Paper itself implements {@link org.bukkit.Server#getAsyncScheduler()} and
 * {@link org.bukkit.Server#getGlobalRegionScheduler()} as delegates to the
 * classic main/async threads, so using these APIs works identically on both
 * Paper and Folia.
 */
public final class SchedulerBridge {
    private SchedulerBridge() {}

    /** Run a task off the main thread (async scheduler, Paper &amp; Folia). */
    public static void runAsync(Plugin plugin, Runnable task) {
        Bukkit.getServer().getAsyncScheduler().runNow(plugin, scheduled -> task.run());
    }

    /** Run a task on the global/primary thread (Paper &amp; Folia). */
    public static void runSync(Plugin plugin, Runnable task) {
        Bukkit.getServer().getGlobalRegionScheduler().execute(plugin, task);
    }

    /** Cancel all tasks owned by this plugin on both schedulers. */
    public static void cancelAll(Plugin plugin) {
        Bukkit.getServer().getAsyncScheduler().cancelTasks(plugin);
        Bukkit.getServer().getGlobalRegionScheduler().cancelTasks(plugin);
    }
}
