package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.warps.IslandWarp;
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
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuWarpManage;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.IslandUtils;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;

public class WarpManageRenameButton extends AbstractMenuViewButton<MenuWarpManage.View> {

    public static final String DIALOG_ERROR_EMPTY = "empty";
    public static final String DIALOG_ERROR_ALREADY_EXIST = "already-exist";
    public static final String DIALOG_ERROR_TOO_LONG = "too-long";

    public static final TextInputDialog.Texts DEFAULT_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fRename the Warp"),
            Collections.singletonList("&7Write the new name of the warp."),
            "&fWarp name", "&a&lRename", "&c&lCancel",
            DIALOG_ERROR_EMPTY, "&cWrite a name for the warp.",
            DIALOG_ERROR_ALREADY_EXIST, "&cAnother warp is already called &e{0}&c.",
            DIALOG_ERROR_TOO_LONG, "&cThat name is too long.");

    private WarpManageRenameButton(AbstractMenuTemplateButton<MenuWarpManage.View> templateButton, MenuWarpManage.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template getTemplate() {
        return (Template) super.getTemplate();
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuWarpManage.View> context) {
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

                Message refusal = getRefusal(menuView.getIslandWarp(), newName);
                if (refusal == null)
                    return null;

                refusal.send(player);
                return texts.getError(refusal == Message.WARP_RENAME_ALREADY_EXIST ? DIALOG_ERROR_ALREADY_EXIST :
                        DIALOG_ERROR_TOO_LONG, newName);
            }

            @Override
            public void onSubmit(Player player, String text) {
                renameWarp(player, menuView.getIslandWarp(), text.trim());
                menuView.refreshView();
            }

            @Override
            public void onCancel(Player player) {
                menuView.refreshView();
            }

        });
    }

    private void listenChatInput(Player player) {
        Message.WARP_RENAME.send(player);

        PlayerChat.listen(player, newName -> {
            IslandWarp islandWarp = menuView.getIslandWarp();

            if (!newName.equalsIgnoreCase("-cancel")) {
                Message refusal = getRefusal(islandWarp, newName);
                if (refusal != null) {
                    refusal.send(player);
                    return true;
                }

                renameWarp(player, islandWarp, newName);
            }

            PlayerChat.remove(player);

            menuView.refreshView();

            return true;
        });
    }

    /**
     * The message that tells why the name is refused, or null when the warp can get it.
     */
    @Nullable
    private static Message getRefusal(IslandWarp islandWarp, String newName) {
        if (islandWarp.getIsland().getWarp(newName) != null)
            return Message.WARP_RENAME_ALREADY_EXIST;

        if (!IslandUtils.isWarpNameLengthValid(newName))
            return Message.WARP_NAME_TOO_LONG;

        return null;
    }

    private static void renameWarp(Player player, IslandWarp islandWarp, String newName) {
        PluginEvent<PluginEventArgs.IslandRenameWarp> event = PluginEventsFactory.callIslandRenameWarpEvent(
                islandWarp.getIsland(), player, islandWarp, newName);

        if (!event.isCancelled()) {
            islandWarp.getIsland().renameWarp(islandWarp, event.getArgs().warpName);

            Message.WARP_RENAME_SUCCESS.send(player, event.getArgs().warpName);

            GameSoundImpl.playSound(player, Menus.MENU_WARP_MANAGE.getSuccessUpdateSound());
        }
    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<MenuWarpManage.View> {

        private final TextInputDialog.Texts dialogTexts;

        public Builder(TextInputDialog.Texts dialogTexts) {
            this.dialogTexts = dialogTexts;
        }

        @Override
        public MenuTemplateButton<MenuWarpManage.View> build() {
            return new Template(this, dialogTexts);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<MenuWarpManage.View> {

        private final TextInputDialog.Texts dialogTexts;

        Template(AbstractBuilder<MenuWarpManage.View> builder, TextInputDialog.Texts dialogTexts) {
            super(builder, WarpManageRenameButton.class, WarpManageRenameButton::new);
            this.dialogTexts = dialogTexts;
        }

    }

}
