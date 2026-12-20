package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.checkin.CheckInService;
import org.buzizi.com.vocabularyTrainer.study.StudySession;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.vocab.Question;
import org.buzizi.com.vocabularyTrainer.vocab.VocabBook;

import java.util.List;
import java.util.UUID;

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
        player.showDialog(StatsDialog.build(snapshot.data(), snapshot.streak()));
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
     * Start a study session. Book loading/questions are generated off-thread
     * when possible; here the book is already in memory so it is instant.
     */
    public void startStudy(Player player, String bookId) {
        VocabBook book = plugin.vocab().get(bookId);
        if (book == null) {
            player.sendMessage(Messages.of(plugin.msg("book-not-found")
                    .replace("<book>", bookId)));
            return;
        }
        int count = Math.max(1, plugin.getConfig().getInt("books.questions-per-session", 10));
        List<Question> questions = plugin.questionGenerator().generate(book, count);
        if (questions.isEmpty()) {
            player.sendMessage(Messages.of(plugin.msg("no-books")));
            return;
        }
        plugin.selectBook(player.getUniqueId(), bookId);
        StudySession session = new StudySession(player.getUniqueId(), bookId, questions);
        plugin.sessions().start(session);
        player.sendMessage(Messages.of(plugin.msg("study-start")
                .replace("<book>", bookId)
                .replace("<count>", String.valueOf(questions.size()))));
        player.showDialog(StudyDialog.build(plugin, session, session.current()));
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

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            var result = plugin.checkIn().checkIn(uuid, playerName, bookId);
            plugin.checkIn().recordAnswers(uuid, correct, total);

            Bukkit.getScheduler().runTask(plugin, () -> {
                plugin.sessions().remove(uuid);
                List<String> rewards = plugin.rewards().grant(
                        player, accuracy, result.firstToday(), result.streak(), bookId);

                boolean doneToday = plugin.checkIn().completedToday(uuid);
                int streak = plugin.checkIn().currentStreak(uuid);
                player.showDialog(ResultDialog.build(
                        correct, total, accuracy, doneToday, streak, rewards));
            });
        });
    }

    /**
     * Send a simple notice dialog with one close button.
     */
    public void notice(Audience audience, String title, String message) {
        audience.showDialog(DialogFactory.notice(
                title, DialogFactory.lines(message), DialogFactory.closeButton("<gray>关闭</gray>")));
    }
}
