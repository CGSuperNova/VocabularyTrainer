package org.buzizi.com.vocabularyTrainer.ui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.buzizi.com.vocabularyTrainer.util.Messages;

import java.util.ArrayList;
import java.util.List;

/**
 * Central place for building Paper Dialogs so the rest of the plugin never
 * touches raw registry builders.
 */
public final class DialogFactory {
    private DialogFactory() {}

    /**
     * Build a dialog from a base and a type.
     *
     * Dialog.create takes a Consumer of a RegistryBuilderFactory; calling
     * builder.empty() gives a DialogRegistryEntry.Builder on which base() and
     * type() are set.
     */
    public static Dialog build(Component title, List<DialogBody> body,
                               List<DialogInput> inputs, DialogType type) {
        return Dialog.create(builder -> {
            DialogRegistryEntry.Builder b = builder.empty();
            b.base(DialogBase.builder(title)
                    .body(body)
                    .inputs(inputs)
                    .canCloseWithEscape(true)
                    .build());
            b.type(type);
        });
    }

    public static Dialog notice(String titleComponent, List<DialogBody> body, ActionButton button) {
        return build(Messages.of(titleComponent), body, List.of(), DialogType.notice(button));
    }

    public static Dialog notice(String titleComponent, List<DialogBody> body) {
        return build(Messages.of(titleComponent), body, List.of(), DialogType.notice());
    }

    public static Dialog multiAction(String titleComponent, List<DialogBody> body,
                                     List<ActionButton> actions) {
        return build(Messages.of(titleComponent), body, List.of(), DialogType.multiAction(actions).build());
    }

    /**
     * A button whose click is handled by a local Java callback.
     * uses(1) keeps the callback from firing twice if the client resends.
     */
    public static ActionButton button(String label, DialogActionCallback callback) {
        return ActionButton.builder(Messages.of(label))
                .width(200)
                .action(DialogAction.customClick(callback,
                        ClickCallback.Options.builder()
                                .uses(1)
                                .lifetime(ClickCallback.DEFAULT_LIFETIME)
                                .build()))
                .build();
    }

    public static ActionButton button(String label, String tooltip, DialogActionCallback callback) {
        return ActionButton.builder(Messages.of(label))
                .tooltip(Messages.of(tooltip))
                .width(200)
                .action(DialogAction.customClick(callback,
                        ClickCallback.Options.builder()
                                .uses(1)
                                .lifetime(ClickCallback.DEFAULT_LIFETIME)
                                .build()))
                .build();
    }

    /**
     * A wide button used for answer options. Width is clamped to the legal 1..1024 range.
     */
    public static ActionButton optionButton(String label, String tooltip, int width,
                                            DialogActionCallback callback) {
        return ActionButton.builder(Messages.of(label))
                .tooltip(Messages.of(tooltip))
                .width(Math.max(1, Math.min(1024, width)))
                .action(DialogAction.customClick(callback,
                        ClickCallback.Options.builder()
                                .uses(1)
                                .lifetime(ClickCallback.DEFAULT_LIFETIME)
                                .build()))
                .build();
    }

    /**
     * A button with no action - just closes the dialog.
     */
    public static ActionButton closeButton(String label) {
        return ActionButton.builder(Messages.of(label))
                .width(200)
                .action(null)
                .build();
    }

    public static DialogBody line(String message) {
        return DialogBody.plainMessage(Messages.of(message), 400);
    }

    public static List<DialogBody> lines(String... messages) {
        List<DialogBody> out = new ArrayList<>();
        for (String m : messages) out.add(line(m));
        return out;
    }

    /**
     * singleOption input. Width must be within 1..1024; a sane default is
     * applied so long Chinese meanings do not overflow the client UI.
     */
    public static DialogInput singleOption(String key, String label,
                                           List<SingleOptionDialogInput.OptionEntry> entries,
                                           int width) {
        int safeWidth = Math.max(1, Math.min(1024, width));
        return DialogInput.singleOption(key, Messages.of(label), entries)
                .width(safeWidth)
                .labelVisible(true)
                .build();
    }

    /**
     * Option entry factory. The real API uses OptionEntry.create(...), not
     * builder(...). Only one entry should be marked initial.
     */
    public static SingleOptionDialogInput.OptionEntry option(String id, String display, boolean initial) {
        return SingleOptionDialogInput.OptionEntry.create(id, Messages.of(display), initial);
    }
}
