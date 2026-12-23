package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import net.kyori.adventure.audience.Audience;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.vocab.VocabBook;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Book selection dialog. Each book is a button that sets the player's book.
 */
public final class BookListDialog {
    private BookListDialog() {}

    public static Dialog build(VocabularyTrainer plugin, UUID uuid) {
        LanguageManager lang = plugin.lang();
        List<VocabBook> books = plugin.vocab().all();
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line(lang.raw("book-list.header")));
        body.add(DialogFactory.line(lang.raw("book-list.count",
                LanguageManager.map("count", String.valueOf(books.size())))));
        body.add(DialogFactory.line(" "));

        List<ActionButton> actions = new ArrayList<>();
        for (VocabBook book : books) {
            String label = book.displayName().equals(plugin.selectedBook(uuid))
                    ? lang.raw("book-list.selected-label", LanguageManager.map("book", book.displayName()))
                    : book.displayName();
            actions.add(DialogFactory.button(label,
                    lang.raw("book-list.entry-tooltip", LanguageManager.map("count", String.valueOf(book.size()))),
                    (view, audience) -> onSelect(plugin, audience, book.id())));
        }
        actions.add(DialogFactory.closeButton(lang.raw("common.back")));

        return DialogFactory.multiAction(lang.raw("book-list.title"), body, actions);
    }

    private static void onSelect(VocabularyTrainer plugin, Audience audience, String bookId) {
        if (!(audience instanceof Player player)) return;
        if (!plugin.isEnabled()) return;
        plugin.selectBook(player.getUniqueId(), bookId);
        player.sendMessage(Messages.of(plugin.lang().raw("command.book-selected",
                LanguageManager.map("book", bookId))));
        plugin.ui().showMainMenu(player);
    }
}
