package org.buzizi.com.vocabularyTrainer.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.buzizi.com.vocabularyTrainer.VocabularyTrainer;
import org.buzizi.com.vocabularyTrainer.util.LanguageManager;
import org.buzizi.com.vocabularyTrainer.util.Messages;
import org.buzizi.com.vocabularyTrainer.util.WordCount;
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
        LanguageManager lang = plugin.lang();
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.of(lang.raw("command.player-only")));
            return true;
        }
        if (!player.hasPermission("vocab.use")) {
            player.sendMessage(Messages.of(lang.raw("command.no-permission")));
            return true;
        }

        if (args.length == 0) {
            plugin.ui().showMainMenu(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "learn" -> {
                String book = args.length >= 2 ? args[1] : plugin.selectedBook(player.getUniqueId());
                if (args.length >= 3) {
                    Integer count = parseWordCount(args[2]);
                    if (count == null) {
                        player.sendMessage(Messages.of(lang.raw("command.invalid-count",
                                LanguageManager.map("min", String.valueOf(WordCount.MIN),
                                        "max", String.valueOf(WordCount.MAX),
                                        "step", String.valueOf(WordCount.STEP)))));
                        return true;
                    }
                    plugin.ui().startStudy(player, book, count);
                } else {
                    plugin.ui().promptStudy(player, book);
                }
            }
            case "status" -> {
                if (!player.hasPermission("vocab.status")) {
                    player.sendMessage(Messages.of(lang.raw("command.no-permission")));
                    return true;
                }
                plugin.ui().showStats(player, player.getUniqueId());
            }
            case "admin" -> handleAdmin(player, args);
            default -> player.sendMessage(Messages.of(lang.raw("command.usage")));
        }
        return true;
    }

    private static Integer parseWordCount(String raw) {
        try {
            int value = Integer.parseInt(raw);
            return WordCount.isValid(value) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void handleAdmin(Player player, String[] args) {
        LanguageManager lang = plugin.lang();
        if (!player.hasPermission("vocab.admin")) {
            player.sendMessage(Messages.of(lang.raw("command.no-permission")));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(Messages.of(lang.raw("command.admin-usage")));
            return;
        }
        switch (args[1].toLowerCase()) {
            case "book" -> {
                if (args.length >= 3 && args[2].equalsIgnoreCase("list")) {
                    if (plugin.vocab().isEmpty()) {
                        player.sendMessage(Messages.of(lang.raw("command.no-books")));
                        return;
                    }
                    StringBuilder sb = new StringBuilder(lang.raw("command.book-list-header"));
                    for (VocabBook book : plugin.vocab().all()) {
                        sb.append("\n").append(lang.raw("command.book-list-entry",
                                LanguageManager.map("book", book.displayName(),
                                        "count", String.valueOf(book.size()))));
                    }
                    player.sendMessage(Messages.of(sb.toString()));
                }
            }
            case "reload" -> plugin.reloadConfigs(player);
            case "language" -> {
                if (args.length < 3) {
                    player.sendMessage(Messages.of(lang.raw("command.language-usage")));
                    return;
                }
                String code = args[2];
                if (!plugin.lang().setLanguage(code)) {
                    player.sendMessage(Messages.of(lang.raw("command.language-invalid",
                            LanguageManager.map("lang", code))));
                    return;
                }
                player.sendMessage(Messages.of(lang.raw("command.language-set",
                        LanguageManager.map("lang", plugin.lang().current()))));
            }
            default -> player.sendMessage(Messages.of(lang.raw("command.admin-unknown")));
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
        } else if (args.length == 3 && args[0].equalsIgnoreCase("learn")) {
            for (int n : WordCount.options()) out.add(String.valueOf(n));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("admin")
                && sender.hasPermission("vocab.admin")) {
            out.add("book");
            out.add("reload");
            out.add("language");
        } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")
                && args[1].equalsIgnoreCase("book")) {
            out.add("list");
        } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")
                && args[1].equalsIgnoreCase("language")) {
            out.addAll(LanguageManager.SUPPORTED);
        }
        return out;
    }
}
