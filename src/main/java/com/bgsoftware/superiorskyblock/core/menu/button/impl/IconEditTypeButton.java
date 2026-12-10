package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.common.annotations.Nullable;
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
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Objects;

public class IconEditTypeButton<E> extends AbstractMenuViewButton<AbstractIconProviderMenu.View<E>> {

    public static final String DIALOG_ERROR_INVALID_MATERIAL = "invalid-material";
    public static final String DIALOG_ERROR_INVALID_DATA = "invalid-data";

    private static final int TYPE_MAX_LENGTH = 64;

    public static final TextInputDialog.Texts DEFAULT_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fItem of the Icon"),
            Collections.singletonList("&7Write the name of the item, such as DIAMOND."),
            "&fItem", "&a&lChange the item", "&c&lCancel",
            DIALOG_ERROR_INVALID_MATERIAL, "&c{0} is not an item.",
            DIALOG_ERROR_INVALID_DATA, "&c{0} is not a valid item data.");

    private IconEditTypeButton(AbstractMenuTemplateButton<AbstractIconProviderMenu.View<E>> templateButton, AbstractIconProviderMenu.View<E> menuView) {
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

        TextInputDialogs.ask(player, this::createTypeDialog, () -> listenChatInput(player));
    }

    private TextInputDialog createTypeDialog() {
        TextInputDialog.Texts texts = getTemplate().dialogTexts;

        return new TextInputDialog(texts, null, "", TYPE_MAX_LENGTH, new TextInputDialog.Callback() {

            @Override
            public String check(Player player, String text) {
                String message = text.trim();
                String refusal = getRefusal(player, message);
                if (refusal == null)
                    return null;

                return texts.getError(refusal, refusal.equals(DIALOG_ERROR_INVALID_MATERIAL) ? message :
                        getRawData(message.split(":")));
            }

            @Override
            public void onSubmit(Player player, String text) {
                applyType(text.trim());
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
                if (getRefusal(player, message) != null)
                    return true;

                applyType(message);
            }

            PlayerChat.remove(player);

            menuView.refreshView();

            return true;
        });
    }

    /**
     * Tells the player why the text is not a material with its data (MATERIAL or MATERIAL:data).
     *
     * @return the key of the error, or null when the text is accepted
     */
    @Nullable
    private static String getRefusal(Player player, String message) {
        String[] sections = message.split(":");

        try {
            Material material = Material.valueOf(sections[0].toUpperCase(Locale.ENGLISH));
            if (material == Material.AIR)
                throw new IllegalArgumentException();
        } catch (IllegalArgumentException ex) {
            Message.INVALID_MATERIAL.send(player, message);
            return DIALOG_ERROR_INVALID_MATERIAL;
        }

        String rawData = getRawData(sections);

        try {
            if (Short.parseShort(rawData) < 0)
                throw new IllegalArgumentException();
        } catch (IllegalArgumentException ex) {
            Message.INVALID_MATERIAL_DATA.send(player, rawData);
            return DIALOG_ERROR_INVALID_DATA;
        }

        return null;
    }

    private static String getRawData(String[] sections) {
        return sections.length == 2 ? sections[1] : "0";
    }

    private void applyType(String message) {
        String[] sections = message.split(":");
        Material material = Material.valueOf(sections[0].toUpperCase(Locale.ENGLISH));
        short data = Short.parseShort(getRawData(sections));
        menuView.getIconTemplate().getEditableBuilder().withType(material).withDurablity(data);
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
            super(builder, IconEditTypeButton.class, IconEditTypeButton::new);
            this.newLoreMessage = Objects.requireNonNull(newLoreMessage, "newLoreMessage cannot be null");
            this.dialogTexts = dialogTexts;
        }

    }

}
