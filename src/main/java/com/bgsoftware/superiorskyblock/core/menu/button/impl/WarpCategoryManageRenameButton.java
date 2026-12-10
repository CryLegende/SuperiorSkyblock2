package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.warps.WarpCategory;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.GameSoundImpl;
import com.bgsoftware.superiorskyblock.core.events.args.PluginEventArgs;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEvent;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialogs;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuWarpCategoryManage;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.IslandUtils;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;

public class WarpCategoryManageRenameButton extends AbstractMenuViewButton<MenuWarpCategoryManage.View> {

    public static final String DIALOG_ERROR_EMPTY = "empty";
    public static final String DIALOG_ERROR_ALREADY_EXIST = "already-exist";
    public static final String DIALOG_ERROR_TOO_LONG = "too-long";

    public static final TextInputDialog.Texts DEFAULT_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fRename the Category"),
            Collections.singletonList("&7Write the new name of the category."),
            "&fCategory name", "&a&lRename", "&c&lCancel",
            DIALOG_ERROR_EMPTY, "&cWrite a name for the category.",
            DIALOG_ERROR_ALREADY_EXIST, "&cAnother category is already called &e{0}&c.",
            DIALOG_ERROR_TOO_LONG, "&cThat name is too long.");

    private WarpCategoryManageRenameButton(AbstractMenuTemplateButton<MenuWarpCategoryManage.View> templateButton, MenuWarpCategoryManage.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template getTemplate() {
        return (Template) super.getTemplate();
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuWarpCategoryManage.View> context) {
        Player player = context.getPlayer();

        menuView.closeView();

        TextInputDialogs.ask(player, this::createNameDialog, () -> listenChatInput(player));
    }

    private TextInputDialog createNameDialog() {
        TextInputDialog.Texts texts = getTemplate().dialogTexts;

        return new TextInputDialog(texts, null, "", IslandUtils.getMaxWarpNameLength(), new TextInputDialog.Callback() {

            @Override
            public String check(Player player, String text) {
                String newName = text.trim();
                if (newName.isEmpty())
                    return texts.getError(DIALOG_ERROR_EMPTY);

                Message refusal = getRefusal(menuView.getWarpCategory(), newName);
                if (refusal == null)
                    return null;

                refusal.send(player);
                return texts.getError(refusal == Message.WARP_CATEGORY_RENAME_ALREADY_EXIST ? DIALOG_ERROR_ALREADY_EXIST :
                        DIALOG_ERROR_TOO_LONG, newName);
            }

            @Override
            public void onSubmit(Player player, String text) {
                renameCategory(player, menuView.getWarpCategory(), text.trim());
                menuView.refreshView();
            }

            @Override
            public void onCancel(Player player) {
                menuView.refreshView();
            }

        });
    }

    private void listenChatInput(Player player) {
        Message.WARP_CATEGORY_RENAME.send(player);

        PlayerChat.listen(player, newName -> {
            WarpCategory warpCategory = menuView.getWarpCategory();

            if (warpCategory.getIsland().getWarpCategory(warpCategory.getName()) != null &&
                    !newName.equalsIgnoreCase("-cancel")) {
                Message refusal = getRefusal(warpCategory, newName);
                if (refusal != null) {
                    refusal.send(player);
                    return true;
                }

                renameCategory(player, warpCategory, newName);
            }

            PlayerChat.remove(player);

            menuView.refreshView();

            return true;
        });
    }

    /**
     * The message that tells why the name is refused, or null when the category can get it.
     */
    @Nullable
    private static Message getRefusal(WarpCategory warpCategory, String newName) {
        if (warpCategory.getIsland().getWarpCategory(newName) != null)
            return Message.WARP_CATEGORY_RENAME_ALREADY_EXIST;

        if (!IslandUtils.isWarpNameLengthValid(newName))
            return Message.WARP_CATEGORY_NAME_TOO_LONG;

        return null;
    }

    private void renameCategory(Player player, WarpCategory warpCategory, String newName) {
        // The category was removed meanwhile.
        if (warpCategory.getIsland().getWarpCategory(warpCategory.getName()) == null)
            return;

        PluginEvent<PluginEventArgs.IslandRenameWarpCategory> event = PluginEventsFactory.callIslandRenameWarpCategoryEvent(
                warpCategory.getIsland(), plugin.getPlayers().getSuperiorPlayer(player), warpCategory, newName);

        if (!event.isCancelled()) {
            warpCategory.getIsland().renameCategory(warpCategory, event.getArgs().categoryName);

            Message.WARP_CATEGORY_RENAME_SUCCESS.send(player, event.getArgs().categoryName);

            GameSoundImpl.playSound(player, Menus.MENU_WARP_CATEGORY_MANAGE.getSuccessUpdateSound());
        }
    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<MenuWarpCategoryManage.View> {

        private final TextInputDialog.Texts dialogTexts;

        public Builder(TextInputDialog.Texts dialogTexts) {
            this.dialogTexts = dialogTexts;
        }

        @Override
        public MenuTemplateButton<MenuWarpCategoryManage.View> build() {
            return new Template(this, dialogTexts);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<MenuWarpCategoryManage.View> {

        private final TextInputDialog.Texts dialogTexts;

        Template(AbstractBuilder<MenuWarpCategoryManage.View> builder, TextInputDialog.Texts dialogTexts) {
            super(builder, WarpCategoryManageRenameButton.class, WarpCategoryManageRenameButton::new);
            this.dialogTexts = dialogTexts;
        }

    }

}
