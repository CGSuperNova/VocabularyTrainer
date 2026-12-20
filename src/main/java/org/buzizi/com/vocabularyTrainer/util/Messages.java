package org.buzizi.com.vocabularyTrainer.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * Message helpers. Supports both MiniMessage and legacy &-codes (used by
 * startup log messages and configurable messages).
 */
public final class Messages {
    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.legacyAmpersand();

    private Messages() {}

    public static Component mini(String text) {
        return MINI.deserialize(text == null ? "" : text);
    }

    public static Component legacy(String text) {
        return LEGACY.deserialize(text == null ? "" : text);
    }

    /**
     * Convert a string that may contain either MiniMessage tags or &-codes.
     */
    public static Component of(String text) {
        if (text == null || text.isEmpty()) return Component.empty();
        if (text.indexOf('<') >= 0 && text.indexOf('>') > text.indexOf('<')) {
            return mini(text);
        }
        return legacy(text);
    }
}
