package org.buzizi.com.vocabularyTrainer;

import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bstats.charts.SingleLineChart;
import org.bukkit.Bukkit;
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
import org.buzizi.com.vocabularyTrainer.storage.SeenWordRepository;
import org.buzizi.com.vocabularyTrainer.study.SessionManager;
import org.buzizi.com.vocabularyTrainer.ui.UIManager;
import org.buzizi.com.vocabularyTrainer.util.LanguageDetector;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.util.SchedulerBridge;
import org.buzizi.com.vocabularyTrainer.util.UpdateChecker;
import org.buzizi.com.vocabularyTrainer.vocab.QuestionGenerator;
import org.buzizi.com.vocabularyTrainer.vocab.VocabRepository;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * VocabularyTrainer - an in-game vocabulary trainer built on Paper Dialog API.
 *
 * All mutable state is instance-scoped and released in onDisable() so the
 * plugin can be cleanly reloaded by PlugMan and similar tools.
 */
public final class VocabularyTrainer extends JavaPlugin {
    private static final int BSTATS_PLUGIN_ID = 36219;

    private DatabaseManager database;
    private PlayerRepository playerRepository;
    private SeenWordRepository seenWords;
    private CheckInService checkIn;
    private VocabRepository vocab;
    private QuestionGenerator questionGenerator;
    private SessionManager sessions;
    private EconomyManager economy;
    private RewardConfig rewardConfig;
    private RewardService rewards;
    private UIManager ui;
    private LanguageManager language;
    private UpdateChecker updateChecker;
    private LanguageDetector languageDetector;
    private Metrics metrics;

    private final Map<UUID, String> selectedBooks = new HashMap<>();

    @Override
    public void onEnable() {
        // The entire UI is built on Paper's native Dialog API. On Spigot,
        // Bukkit or Sponge those classes do not exist; fail gracefully with a
        // clear message instead of crashing with NoClassDefFoundError.
        if (!isPaperCompatible()) {
            getLogger().severe("VocabularyTrainer requires a Paper-based server (Paper / Folia, 1.21.7+) "
                    + "because it uses Paper's native Dialog API. Disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        saveResource("rewards.yml", false);
        language = new LanguageManager(this);
        language.reload();

        try {
            database = new DatabaseManager(this);
            database.init();
            seenWords = new SeenWordRepository(database);
            seenWords.init();
        } catch (Exception e) {
            getLogger().severe(language.raw("log.db-failed",
                    LanguageManager.map("reason", String.valueOf(e.getMessage()))));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        playerRepository = new PlayerRepository(database);
        checkIn = new CheckInService(this, playerRepository);

        vocab = new VocabRepository();
        questionGenerator = new QuestionGenerator()
                .fillerTemplate(language.raw("study.filler-meaning"));
        sessions = new SessionManager();
        ui = new UIManager(this);

        economy = new EconomyManager(this);
        rewardConfig = RewardConfig.load(this);
        rewards = new RewardService(this, rewardConfig, economy);

        if (!economy.isAvailable()) {
            getLogger().warning(language.raw("log.vault-unavailable"));
        }

        registerCommands();
        registerListeners();
        setupMetrics();
        loadBooksAsync();

        updateChecker = new UpdateChecker(this);
        updateChecker.check();
        languageDetector = new LanguageDetector(this);
        languageDetector.detect();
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

    private void setupMetrics() {
        try {
            metrics = new Metrics(this, BSTATS_PLUGIN_ID);
            metrics.addCustomChart(new SimplePie("language", () -> language.current()));
            metrics.addCustomChart(new SingleLineChart("word_books", () -> vocab.bookIds().size()));
        } catch (Exception e) {
            getLogger().fine("bStats metrics could not be initialised: " + e.getMessage());
        }
    }

    private void loadBooksAsync() {
        SchedulerBridge.runAsync(this, () -> {
            String dirSetting = getConfig().getString("books.directory", "vocabulary-books");
            // Absolute paths are used as-is; relative paths resolve against the server root.
            boolean absolute = dirSetting.startsWith("/") || dirSetting.matches("^[A-Za-z]:.*");
            Path dir = absolute
                    ? Path.of(dirSetting)
                    : getServer().getWorldContainer().toPath().resolve(dirSetting);
            Set<String> extensions = new HashSet<>(getConfig().getStringList("books.files"));
            if (extensions.isEmpty()) extensions.add(".jsonl");

            vocab.loadFromDirectory(dir, extensions, (key, params) ->
                    SchedulerBridge.runSync(this, () -> {
                        if (isEnabled()) getLogger().info(stripTags(language.raw(key, params)));
                    }));
            SchedulerBridge.runSync(this, () -> {
                if (!isEnabled()) return;
                getLogger().info(language.raw("log.books-loaded",
                        LanguageManager.map("count", String.valueOf(vocab.bookIds().size()))));
            });
            // Lazy per-day cleanup of seen-word records (keep 7 days).
            try {
                seenWords.purgeBefore(LocalDate.now().minusDays(7).toString());
            } catch (Exception e) {
                getLogger().fine("Seen-word cleanup failed: " + e.getMessage());
            }
        });
    }

    private static String stripTags(String message) {
        return message == null ? "" : message.replaceAll("<[^>]+>", "");
    }

    /**
     * Detect a Paper/Folia runtime by checking for the Dialog API and the
     * region-threaded scheduler methods that Paper introduced and Folia
     * requires. Uses only reflective class/string checks so this class itself
     * loads cleanly on non-Paper servers.
     */
    private boolean isPaperCompatible() {
        try {
            Class.forName("io.papermc.paper.dialog.Dialog");
            org.bukkit.Server.class.getMethod("getGlobalRegionScheduler");
            org.bukkit.Server.class.getMethod("getAsyncScheduler");
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    @Override
    public void onDisable() {
        // Full teardown for PlugMan / hot-reload compatibility.
        if (isPaperCompatible()) SchedulerBridge.cancelAll(this);
        org.bukkit.event.HandlerList.unregisterAll(this);
        if (sessions != null) sessions.clear();
        selectedBooks.clear();
        if (metrics != null) {
            try {
                metrics.shutdown();
            } catch (Exception ignored) {
            }
            metrics = null;
        }
        if (database != null) database.close();
        database = null;
        ui = null;
        rewards = null;
        rewardConfig = null;
        economy = null;
        sessions = null;
        questionGenerator = null;
        vocab = null;
        checkIn = null;
        seenWords = null;
        playerRepository = null;
        updateChecker = null;
        languageDetector = null;
    }

    /**
     * Reload config + rewards + language and reload books asynchronously.
     */
    public void reloadConfigs(CommandSender sender) {
        reloadConfig();
        language.reload();
        rewardConfig = RewardConfig.load(this);
        rewards = new RewardService(this, rewardConfig, economy);
        loadBooksAsync();
        sender.sendMessage(Messages.of(language.raw("command.reload-success")));
    }

    /** Backwards-compatible message lookup (key from language file). */
    public String msg(String key) {
        return language.raw(key);
    }

    public String selectedBook(UUID uuid) {
        String stored = selectedBooks.get(uuid);
        if (stored != null && !stored.isEmpty()) return stored;
        String configured = getConfig().getString("books.default", "四级");
        return configured == null || configured.isEmpty() ? "" : configured;
    }

    public void selectBook(UUID uuid, String bookId) {
        selectedBooks.put(uuid, bookId);
        SchedulerBridge.runAsync(this, () -> {
            if (isEnabled()) checkIn.setBook(uuid, bookId);
        });
    }

    // ---- Accessors used across packages ----
    public LanguageManager lang() { return language; }
    public CheckInService checkIn() { return checkIn; }
    public VocabRepository vocab() { return vocab; }
    public QuestionGenerator questionGenerator() { return questionGenerator; }
    public SessionManager sessions() { return sessions; }
    public EconomyManager economy() { return economy; }
    public RewardService rewards() { return rewards; }
    public UIManager ui() { return ui; }
    public PlayerRepository playerRepository() { return playerRepository; }
    public SeenWordRepository seenWords() { return seenWords; }
    public UpdateChecker updateChecker() { return updateChecker; }
    public LanguageDetector languageDetector() { return languageDetector; }
}
