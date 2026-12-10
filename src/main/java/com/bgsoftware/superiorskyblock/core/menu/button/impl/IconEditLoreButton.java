package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialogs;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractIconProviderMenu;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class IconEditLoreButton<E> extends AbstractMenuViewButton<AbstractIconProviderMenu.View<E>> {

    public static final String DIALOG_ERROR_EMPTY = "empty";

    private static final int LORE_MAX_LENGTH = 600;
    private static final int LORE_MAX_LINES = 8;

    public static final TextInputDialog.Texts DEFAULT_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fDescription of the Icon"),
            Collections.singletonList("&7Write one line of the description per line of the field."),
            "&fDescription", "&a&lChange the description", "&c&lCancel",
            DIALOG_ERROR_EMPTY, "&cWrite at least one line.");

    private IconEditLoreButton(AbstractMenuTemplateButton<AbstractIconProviderMenu.View<E>> templateButton, AbstractIconProviderMenu.View<E> menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template<E> getTemplate() {
        return (Template<E>) super.getTemplate();
    }

    @Override
    public void onButtonClick(ButtonClickContext<AbstractIconProviderMenu.View<E>> context) {
        Player player = context.getPlayer();

        menuView.closeView();

        TextInputDialogs.ask(player, this::createLoreDialog, () -> listenChatInput(player));
    }

    private TextInputDialog createLoreDialog() {
        TextInputDialog.Texts texts = getTemplate().dialogTexts;

        // One line of the field is one line of the lore.
        return new TextInputDialog(texts, null, "", LORE_MAX_LENGTH, LORE_MAX_LINES, new TextInputDialog.Callback() {

            @Override
            public String check(Player player, String text) {
                return getLoreLines(text).isEmpty() ? texts.getError(DIALOG_ERROR_EMPTY) : null;
            }

            @Override
            public void onSubmit(Player player, String text) {
                menuView.getIconTemplate().getEditableBuilder().withLore(getLoreLines(text));
                menuView.refreshView();
            }

            @Override
            public void onCancel(Player player) {
                menuView.refreshView();
            }

        });
    }

    private void listenChatInput(Player player) {
        getTemplate().newLoreMessage.send(player);

        PlayerChat.listen(player, message -> {
            if (!message.equalsIgnoreCase("-cancel")) {
                menuView.getIconTemplate().getEditableBuilder().withLore(message.split("\\\\n"));
            }

            PlayerChat.remove(player);

            menuView.refreshView();

            return true;
        });
    }

    /**
     * The lines of the field, without the empty lines at its end.
     */
    private static List<String> getLoreLines(String text) {
        List<String> lines = new ArrayList<>(Arrays.asList(text.split("\r?\n", -1)));
        while (!lines.isEmpty() && lines.get(lines.size() - 1).trim().isEmpty())
            lines.remove(lines.size() - 1);
        return lines;
    }

    public static class Builder<E> extends AbstractMenuTemplateButton.AbstractBuilder<AbstractIconProviderMenu.View<E>> {

        private final Message newLoreMessage;
        private final TextInputDialog.Texts dialogTexts;

        public Builder(Message newLoreMessage, TextInputDialog.Texts dialogTexts) {
            this.newLoreMessage = newLoreMessage;
            this.dialogTexts = dialogTexts;
        }

        @Override
        public MenuTemplateButton<AbstractIconProviderMenu.View<E>> build() {
            return new Template<>(this, newLoreMessage, dialogTexts);
        }

    }

    public static class Template<E> extends MenuTemplateButtonImpl<AbstractIconProviderMenu.View<E>> {

        private final Message newLoreMessage;
        private final TextInputDialog.Texts dialogTexts;

        Template(AbstractBuilder<AbstractIconProviderMenu.View<E>> builder, Message newLoreMessage,
                 TextInputDialog.Texts dialogTexts) {
            super(builder, IconEditLoreButton.class, IconEditLoreButton::new);
            this.newLoreMessage = Objects.requireNonNull(newLoreMessage, "newLoreMessage cannot be null");
            this.dialogTexts = dialogTexts;
        }

    }

}
