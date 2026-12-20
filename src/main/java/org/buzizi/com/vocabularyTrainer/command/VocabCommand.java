package org.buzizi.com.vocabularyTrainer.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.vocab.VocabBook;

import java.util.ArrayList;
import java.util.List;

/**
 * /vocab command - opens Dialogs instead of Inventory GUIs.
 */
public final class VocabCommand implements CommandExecutor, TabCompleter {
    private final VocabularyTrainer plugin;

    public VocabCommand(VocabularyTrainer plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.of(plugin.msg("player-only")));
            return true;
        }
        if (!player.hasPermission("vocab.use")) {
            player.sendMessage(Messages.of(plugin.msg("no-permission")));
            return true;
        }

        if (args.length == 0) {
            plugin.ui().showMainMenu(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "learn" -> {
                String book = args.length >= 2 ? args[1] : plugin.selectedBook(player.getUniqueId());
                plugin.ui().startStudy(player, book);
            }
            case "status" -> {
                if (!player.hasPermission("vocab.status")) {
                    player.sendMessage(Messages.of(plugin.msg("no-permission")));
                    return true;
                }
                plugin.ui().showStats(player, player.getUniqueId());
            }
            case "admin" -> handleAdmin(player, args);
            default -> player.sendMessage(Messages.of(
                    "<gray>用法：/vocab, /vocab learn [book], /vocab status, /vocab admin ...</gray>"));
        }
        return true;
    }

    private void handleAdmin(Player player, String[] args) {
        if (!player.hasPermission("vocab.admin")) {
            player.sendMessage(Messages.of(plugin.msg("no-permission")));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(Messages.of("<gray>用法：/vocab admin book list | /vocab admin reload</gray>"));
            return;
        }
        switch (args[1].toLowerCase()) {
            case "book" -> {
                if (args.length >= 3 && args[2].equalsIgnoreCase("list")) {
                    if (plugin.vocab().isEmpty()) {
                        player.sendMessage(Messages.of(plugin.msg("no-books")));
                        return;
                    }
                    StringBuilder sb = new StringBuilder("<aqua>可用词书：</aqua>");
                    for (VocabBook book : plugin.vocab().all()) {
                        sb.append("\n<white>- ").append(book.displayName())
                                .append(" <gray>(").append(book.size()).append(" 词条)</gray></white>");
                    }
                    player.sendMessage(Messages.of(sb.toString()));
                }
            }
            case "reload" -> plugin.reloadConfigs(player);
            default -> player.sendMessage(Messages.of("<gray>未知的子命令。</gray>"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.add("learn");
            out.add("status");
            if (sender.hasPermission("vocab.admin")) out.add("admin");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("learn")) {
            out.addAll(plugin.vocab().bookIds());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("admin")
                && sender.hasPermission("vocab.admin")) {
            out.add("book");
            out.add("reload");
        } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")
                && args[1].equalsIgnoreCase("book")) {
            out.add("list");
        }
        return out;
    }
}
