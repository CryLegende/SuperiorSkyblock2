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

import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;

public class IconRenameButton<E> extends AbstractMenuViewButton<AbstractIconProviderMenu.View<E>> {

    public static final String DIALOG_ERROR_EMPTY = "empty";

    private static final int NAME_MAX_LENGTH = 100;

    public static final TextInputDialog.Texts DEFAULT_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fName of the Icon"),
            Collections.singletonList("&7Write the name shown on the icon."),
            "&fName", "&a&lRename", "&c&lCancel",
            DIALOG_ERROR_EMPTY, "&cWrite a name for the icon.");

    private IconRenameButton(AbstractMenuTemplateButton<AbstractIconProviderMenu.View<E>> templateButton, AbstractIconProviderMenu.View<E> menuView) {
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

        TextInputDialogs.ask(player, this::createNameDialog, () -> listenChatInput(player));
    }

    private TextInputDialog createNameDialog() {
        TextInputDialog.Texts texts = getTemplate().dialogTexts;

        return new TextInputDialog(texts, null, "", NAME_MAX_LENGTH, new TextInputDialog.Callback() {

            @Override
            public String check(Player player, String text) {
                return text.trim().isEmpty() ? texts.getError(DIALOG_ERROR_EMPTY) : null;
            }

            @Override
            public void onSubmit(Player player, String text) {
                menuView.getIconTemplate().getEditableBuilder().withName(text.trim());
                menuView.refreshView();
            }

            @Override
            public void onCancel(Player player) {
                menuView.refreshView();
            }

        });
    }

    private void listenChatInput(Player player) {
        getTemplate().newNameMessage.send(player);

        PlayerChat.listen(player, message -> {
            if (!message.equalsIgnoreCase("-cancel")) {
                menuView.getIconTemplate().getEditableBuilder().withName(message);
            }

            PlayerChat.remove(player);

            menuView.refreshView();

            return true;
        });
    }

    public static class Builder<E> extends AbstractMenuTemplateButton.AbstractBuilder<AbstractIconProviderMenu.View<E>> {

        private final Message newNameMessage;
        private final TextInputDialog.Texts dialogTexts;

        public Builder(Message newNameMessage, TextInputDialog.Texts dialogTexts) {
            this.newNameMessage = newNameMessage;
            this.dialogTexts = dialogTexts;
        }

        @Override
        public MenuTemplateButton<AbstractIconProviderMenu.View<E>> build() {
            return new Template<>(this, newNameMessage, dialogTexts);
        }

    }

    public static class Template<E> extends MenuTemplateButtonImpl<AbstractIconProviderMenu.View<E>> {

        private final Message newNameMessage;
        private final TextInputDialog.Texts dialogTexts;

        Template(AbstractBuilder<AbstractIconProviderMenu.View<E>> builder, Message newNameMessage,
                 TextInputDialog.Texts dialogTexts) {
            super(builder, IconRenameButton.class, IconRenameButton::new);
            this.newNameMessage = Objects.requireNonNull(newNameMessage, "newNameMessage cannot be null");
            this.dialogTexts = dialogTexts;
        }

    }

}
