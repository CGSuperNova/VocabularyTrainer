package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import net.kyori.adventure.audience.Audience;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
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
        List<VocabBook> books = plugin.vocab().all();
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogFactory.line("<aqua>选择要学习的词书：</aqua>"));
        body.add(DialogFactory.line("<gray>共 " + books.size() + " 本可用</gray>"));
        body.add(DialogFactory.line(" "));

        List<ActionButton> actions = new ArrayList<>();
        for (VocabBook book : books) {
            String label = book.displayName().equals(plugin.selectedBook(uuid))
                    ? "<green>" + book.displayName() + " ✓</green>"
                    : book.displayName();
            actions.add(DialogFactory.button(label, book.size() + " 个词条",
                    (view, audience) -> onSelect(plugin, audience, book.id())));
        }
        actions.add(DialogFactory.closeButton("<gray>返回</gray>"));

        return DialogFactory.multiAction(
                "<dark_aqua>词汇训练 - 词书列表</dark_aqua>", body, actions);
    }

    private static void onSelect(VocabularyTrainer plugin, Audience audience, String bookId) {
        if (!(audience instanceof Player player)) return;
        plugin.selectBook(player.getUniqueId(), bookId);
        player.sendMessage(org.buzizi.com.vocabularyTrainer.util.Messages.of(
                "<green>[词汇训练] 已选择词书：<yellow>" + bookId + "</yellow></green>"));
        plugin.ui().showMainMenu(player);
    }
}
