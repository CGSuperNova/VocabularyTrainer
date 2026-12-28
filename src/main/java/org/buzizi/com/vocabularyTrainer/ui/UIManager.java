package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.checkin.CheckInService;
import org.buzizi.com.vocabularyTrainer.study.StudySession;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.util.WordCount;
import org.buzizi.com.vocabularyTrainer.vocab.Question;
import org.buzizi.com.vocabularyTrainer.vocab.VocabBook;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.buzizi.com.vocabularyTrainer.util.SchedulerBridge;

/**
 * High-level UI operations. All dialogs are created on demand and shown via
 * Audience#showDialog; there is no persistent Inventory GUI.
 */
public final class UIManager {
    private final VocabularyTrainer plugin;

    public UIManager(VocabularyTrainer plugin) {
        this.plugin = plugin;
    }

    public void showMainMenu(Player player) {
        player.showDialog(MainMenuDialog.build(plugin, player.getUniqueId(), player.getName()));
    }

    public void showBookList(Audience audience) {
        if (!(audience instanceof Player player)) return;
        player.showDialog(BookListDialog.build(plugin, player.getUniqueId()));
    }

    public void showStats(Player player, UUID uuid) {
        PlayerDataSnapshot snapshot = loadSnapshot(uuid);
        player.showDialog(StatsDialog.build(plugin.lang(), snapshot.data(), snapshot.streak()));
    }

    private record PlayerDataSnapshot(org.buzizi.com.vocabularyTrainer.storage.PlayerData data,
                                      int streak) {}

    private PlayerDataSnapshot loadSnapshot(UUID uuid) {
        // Stats are read async; the dialog is built on the main thread with
        // cached data (CheckInService caches on first access).
        CheckInService checkIn = plugin.checkIn();
        var data = checkIn.data(uuid);
        return new PlayerDataSnapshot(data, checkIn.currentStreak(uuid));
    }

    /**
     * Ask the player how many words to check in today (5–200, step 5) before
     * starting a session. Used by the main menu and /vocab learn.
     */
    public void promptStudy(Player player, String bookId) {
        VocabBook book = plugin.vocab().get(bookId);
        if (book == null) {
            player.sendMessage(Messages.of(plugin.lang().raw("command.book-not-found",
                    LanguageManager.map("book", bookId))));
            return;
        }
        player.showDialog(WordCountDialog.build(plugin, player.getUniqueId(), bookId));
    }

    /**
     * Start a study session with an explicit word count. Seen-word lookup and
     * question generation happen off the main thread; the session and dialog
     * are created back on main.
     */
    public void startStudy(Player player, String bookId, int requestedCount) {
        VocabBook book = plugin.vocab().get(bookId);
        if (book == null) {
            player.sendMessage(Messages.of(plugin.lang().raw("command.book-not-found",
                    LanguageManager.map("book", bookId))));
            return;
        }
        int count = WordCount.normalize(requestedCount);
        UUID uuid = player.getUniqueId();
        String date = CheckInService.today();

        SchedulerBridge.runAsync(plugin, () -> {
            try {
                plugin.checkIn().setPreferredWordCount(uuid, count);
            } catch (Exception e) {
                plugin.getLogger().fine("Failed to save word count preference: " + e.getMessage());
            }
            Set<String> seen;
            try {
                seen = plugin.seenWords().seenHashes(uuid, bookId, date);
            } catch (Exception e) {
                plugin.getLogger().fine("Failed to load seen words: " + e.getMessage());
                seen = Set.of();
            }
            List<Question> questions = plugin.questionGenerator()
                    .fillerTemplate(plugin.lang().raw("study.filler-meaning"))
                    .generate(book, count, seen);
            if (questions.isEmpty()) {
                SchedulerBridge.runSync(plugin, () -> {
                    if (plugin.isEnabled() && player.isOnline()) {
                        player.sendMessage(Messages.of(plugin.lang().raw("command.no-new-words")));
                    }
                });
                return;
            }
            List<String> words = new ArrayList<>(questions.size());
            for (Question q : questions) words.add(q.word());
            try {
                plugin.seenWords().record(uuid, bookId, date, words);
            } catch (Exception e) {
                plugin.getLogger().fine("Failed to record seen words: " + e.getMessage());
            }

            SchedulerBridge.runSync(plugin, () -> {
                if (!plugin.isEnabled() || !player.isOnline()) return;
                plugin.selectBook(uuid, bookId);
                StudySession session = new StudySession(uuid, bookId, questions);
                plugin.sessions().start(session);
                player.sendMessage(Messages.of(plugin.lang().raw("command.study-start",
                        LanguageManager.map("book", bookId,
                                "count", String.valueOf(questions.size())))));
                player.showDialog(StudyDialog.build(plugin, session, session.current()));
            });
        });
    }

    /**
     * Finish a session: persist check-in + answer stats off-thread, then grant
     * rewards and show the result dialog on the main thread.
     */
    public void finishStudy(Player player, StudySession session) {
        UUID uuid = player.getUniqueId();
        final String playerName = player.getName();
        final String bookId = session.bookId();
        final int correct = session.correctCount();
        final int total = session.total();
        final float accuracy = session.accuracy();

        SchedulerBridge.runAsync(plugin, () -> {
            var result = plugin.checkIn().checkIn(uuid, playerName, bookId);
            plugin.checkIn().recordAnswers(uuid, correct, total);

            SchedulerBridge.runSync(plugin, () -> {
                if (!plugin.isEnabled() || !player.isOnline()) return;
                plugin.sessions().remove(uuid);
                List<String> rewards = plugin.rewards().grant(
                        player, accuracy, result.firstToday(), result.streak(), bookId, total);

                boolean doneToday = plugin.checkIn().completedToday(uuid);
                int streak = plugin.checkIn().currentStreak(uuid);
                player.showDialog(ResultDialog.build(
                        plugin.lang(), correct, total, accuracy, doneToday, streak, rewards));
            });
        });
    }

    /**
     * Send a simple notice dialog with one close button.
     */
    public void notice(Audience audience, String title, Component message) {
        audience.showDialog(DialogFactory.notice(
                title, List.of(io.papermc.paper.registry.data.dialog.body.DialogBody.plainMessage(message, 400)),
                DialogFactory.closeButton(plugin.lang().raw("common.close"))));
    }
}
