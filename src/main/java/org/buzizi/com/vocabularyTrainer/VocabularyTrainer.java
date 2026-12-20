package org.buzizi.com.vocabularyTrainer;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.buzizi.com.vocabularyTrainer.checkin.CheckInService;
import org.buzizi.com.vocabularyTrainer.command.VocabCommand;
import org.buzizi.com.vocabularyTrainer.listener.PlayerJoinListener;
import org.buzizi.com.vocabularyTrainer.reward.EconomyManager;
import org.buzizi.com.vocabularyTrainer.reward.RewardConfig;
import org.buzizi.com.vocabularyTrainer.reward.RewardService;
import org.buzizi.com.vocabularyTrainer.storage.DatabaseManager;
import org.buzizi.com.vocabularyTrainer.storage.PlayerRepository;
import org.buzizi.com.vocabularyTrainer.study.SessionManager;
import org.buzizi.com.vocabularyTrainer.ui.UIManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.vocab.QuestionGenerator;
import org.buzizi.com.vocabularyTrainer.vocab.VocabRepository;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * VocabularyTrainer - an in-game vocabulary trainer built on Paper Dialog API.
 */
public final class VocabularyTrainer extends JavaPlugin {
    private DatabaseManager database;
    private PlayerRepository playerRepository;
    private CheckInService checkIn;
    private VocabRepository vocab;
    private QuestionGenerator questionGenerator;
    private SessionManager sessions;
    private EconomyManager economy;
    private RewardConfig rewardConfig;
    private RewardService rewards;
    private UIManager ui;

    private final Map<UUID, String> selectedBooks = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("rewards.yml", false);

        try {
            database = new DatabaseManager(this);
            database.init();
        } catch (Exception e) {
            getLogger().severe("Failed to initialise database - disabling plugin: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        playerRepository = new PlayerRepository(database);
        checkIn = new CheckInService(this, playerRepository);

        vocab = new VocabRepository();
        questionGenerator = new QuestionGenerator();
        sessions = new SessionManager();
        ui = new UIManager(this);

        economy = new EconomyManager(this);
        rewardConfig = RewardConfig.load(this);
        rewards = new RewardService(this, rewardConfig, economy);

        if (!economy.isAvailable()) {
            getLogger().warning("Vault economy not available - MONEY rewards will be skipped.");
        }

        registerCommands();
        registerListeners();
        loadBooksAsync();
    }

    private void registerCommands() {
        VocabCommand command = new VocabCommand(this);
        if (getCommand("vocab") != null) {
            getCommand("vocab").setExecutor(command);
            getCommand("vocab").setTabCompleter(command);
        }
    }

    private void registerListeners() {
        Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this), this);
    }

    private void loadBooksAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            String dirSetting = getConfig().getString("books.directory", "vocabulary-books");
            // Absolute paths are used as-is; relative paths resolve against the server root.
            boolean absolute = dirSetting.startsWith("/") || dirSetting.matches("^[A-Za-z]:.*");
            Path dir = absolute
                    ? Path.of(dirSetting)
                    : getServer().getWorldContainer().toPath().resolve(dirSetting);
            Set<String> extensions = new HashSet<>(getConfig().getStringList("books.files"));
            if (extensions.isEmpty()) extensions.add(".jsonl");

            vocab.loadFromDirectory(dir, extensions, message ->
                    Bukkit.getScheduler().runTask(this, () ->
                            getLogger().info(stripColors(message))));
            Bukkit.getScheduler().runTask(this, () ->
                    getLogger().info("Loaded " + vocab.bookIds().size() + " word books."));
        });
    }

    private static String stripColors(String message) {
        return message.replaceAll("&[0-9a-fk-or]", "");
    }

    @Override
    public void onDisable() {
        if (sessions != null) {
            sessions.size();
        }
        if (database != null) database.close();
    }

    /**
     * Reload config + rewards and reload books asynchronously.
     */
    public void reloadConfigs(CommandSender sender) {
        reloadConfig();
        rewardConfig = RewardConfig.load(this);
        rewards = new RewardService(this, rewardConfig, economy);
        loadBooksAsync();
        sender.sendMessage(Messages.of("<green>[词汇训练] 配置已重载。</green>"));
    }

    public String msg(String key) {
        return getConfig().getString("messages." + key, "");
    }

    public String selectedBook(UUID uuid) {
        String stored = selectedBooks.get(uuid);
        if (stored != null && !stored.isEmpty()) return stored;
        String configured = getConfig().getString("books.default", "四级");
        return configured == null || configured.isEmpty() ? "" : configured;
    }

    public void selectBook(UUID uuid, String bookId) {
        selectedBooks.put(uuid, bookId);
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> checkIn.setBook(uuid, bookId));
    }

    // ---- Accessors used across packages ----
    public CheckInService checkIn() { return checkIn; }
    public VocabRepository vocab() { return vocab; }
    public QuestionGenerator questionGenerator() { return questionGenerator; }
    public SessionManager sessions() { return sessions; }
    public EconomyManager economy() { return economy; }
    public RewardService rewards() { return rewards; }
    public UIManager ui() { return ui; }
    public PlayerRepository playerRepository() { return playerRepository; }
}
