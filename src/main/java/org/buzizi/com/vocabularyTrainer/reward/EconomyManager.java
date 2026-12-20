package org.buzizi.com.vocabularyTrainer.reward;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;

/**
 * Vault economy wrapper. Vault is a soft dependency: when missing or when no
 * economy backend is registered, MONEY rewards are skipped with a warning.
 */
public final class EconomyManager {
    private final VocabularyTrainer plugin;
    private Economy economy;

    public EconomyManager(VocabularyTrainer plugin) {
        this.plugin = plugin;
        setupEconomy();
    }

    public boolean setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp =
                Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false; // Vault present but no economy backend (EssentialsX/CMI).
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    public boolean isAvailable() {
        return economy != null;
    }

    /**
     * Deposit money. MUST be called on the main thread - Vault Economy is a
     * synchronous API with no thread-safety guarantees.
     */
    public EconomyResponse deposit(OfflinePlayer player, double amount) {
        if (economy == null) return null;
        return economy.depositPlayer(player, amount);
    }

    public String currencyName() {
        if (economy == null) return "";
        try {
            return economy.currencyNamePlural();
        } catch (Throwable ignored) {
            return "";
        }
    }
}
