package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialogs;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuAddPlayer;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.island.IslandAccess;
import com.bgsoftware.superiorskyblock.island.privilege.IslandPrivileges;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.entity.Player;

import java.util.regex.Pattern;

public class AddPlayerChatInputButton extends AbstractMenuViewButton<MenuAddPlayer.View> {

    private static final int PLAYER_NAME_MAX_LENGTH = 16;
    // Java names, and Bedrock names with their "." prefix.
    private static final Pattern PLAYER_NAME_PATTERN = Pattern.compile("\\.?[A-Za-z0-9_]+");

    private AddPlayerChatInputButton(AbstractMenuTemplateButton<MenuAddPlayer.View> templateButton, MenuAddPlayer.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuAddPlayer.View> context) {
        Player player = context.getPlayer();
        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();

        if (!island.hasPermission(inventoryViewer, IslandPrivileges.ADD_FRIEND)) {
            Message.NO_ADD_FRIEND_PERMISSION.send(inventoryViewer, island.getRequiredPlayerRole(IslandPrivileges.ADD_FRIEND));
            return;
        }

        menuView.closeView();

        if (!TextInputDialogs.isSupported(player)) {
            listenChatInput(player);
            return;
        }

        // Shown once the menu is closed.
        BukkitExecutor.sync(() -> {
            if (player.isOnline() && !TextInputDialogs.open(player, createNameDialog()))
                listenChatInput(player);
        });
    }

    private TextInputDialog createNameDialog() {
        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        MenuAddPlayer menu = (MenuAddPlayer) menuView.getMenu();
        TextInputDialog.Texts texts = menu.getDialogTexts();

        return new TextInputDialog(texts, null, "", PLAYER_NAME_MAX_LENGTH, new TextInputDialog.Callback() {

            @Override
            public String check(Player player, String text) {
                String name = text.trim();
                if (name.isEmpty())
                    return texts.getError(MenuAddPlayer.DIALOG_ERROR_EMPTY);

                if (findPlayer(name) != null)
                    return null;

                String shownName = getShownName(name);
                Message.INVALID_PLAYER.send(player, shownName);
                return texts.getError(MenuAddPlayer.DIALOG_ERROR_UNKNOWN_PLAYER, shownName);
            }

            @Override
            public void onSubmit(Player player, String text) {
                SuperiorPlayer targetPlayer = findPlayer(text.trim());

                if (plugin.getGrid().getIslandByUUID(island.getUniqueId()) == null)
                    return; // The island was disbanded meanwhile.

                if (targetPlayer == null) {
                    Message.INVALID_PLAYER.send(player, getShownName(text.trim()));
                } else {
                    IslandAccess.handleAddFriend(inventoryViewer, island, targetPlayer);
                }

                menuView.refreshView();
            }

            @Override
            public void onCancel(Player player) {
                if (plugin.getGrid().getIslandByUUID(island.getUniqueId()) != null)
                    menuView.refreshView();
            }

            @Override
            public void onExpire(Player player) {
                Message.FRIEND_CHAT_INPUT_TIMEOUT.send(player);
            }

        });
    }

    private void listenChatInput(Player player) {
        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        MenuAddPlayer menu = (MenuAddPlayer) menuView.getMenu();

        Message.FRIEND_CHAT_INPUT.send(player);

        PlayerChat.listen(player, message -> {
            PlayerChat.remove(player);

            // The chat event is not on the main thread.
            BukkitExecutor.sync(() -> {
                if (menu.isCancelWord(message)) {
                    Message.FRIEND_CHAT_INPUT_CANCELLED.send(player);
                } else {
                    SuperiorPlayer targetPlayer = plugin.getPlayers().getSuperiorPlayer(message.trim());
                    if (targetPlayer == null) {
                        Message.INVALID_PLAYER.send(player, message.trim());
                    } else {
                        IslandAccess.handleAddFriend(inventoryViewer, island, targetPlayer);
                    }
                }

                if (player.isOnline())
                    menuView.refreshView();
            });

            return true;
        });

        PlayerChat chatListener = PlayerChat.getChatListener(player);

        BukkitExecutor.sync(() -> {
            if (PlayerChat.getChatListener(player) == chatListener) {
                PlayerChat.remove(player);
                Message.FRIEND_CHAT_INPUT_TIMEOUT.send(player);
            }
        }, menu.getChatInputTimeoutTicks());
    }

    @Nullable
    private static SuperiorPlayer findPlayer(String name) {
        if (name.length() > PLAYER_NAME_MAX_LENGTH || !PLAYER_NAME_PATTERN.matcher(name).matches())
            return null;
        return plugin.getPlayers().getSuperiorPlayer(name);
    }

    /**
     * The written name, as it can be shown back in a message.
     */
    private static String getShownName(String name) {
        String shownName = name.replace("§", "");
        return shownName.length() > PLAYER_NAME_MAX_LENGTH ? shownName.substring(0, PLAYER_NAME_MAX_LENGTH) : shownName;
    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<MenuAddPlayer.View> {

        @Override
        public MenuTemplateButton<MenuAddPlayer.View> build() {
            return new MenuTemplateButtonImpl<>(this, AddPlayerChatInputButton.class,
                    AddPlayerChatInputButton::new);
        }

    }

}
