package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuAddPlayer;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.island.IslandAccess;
import com.bgsoftware.superiorskyblock.island.privilege.IslandPrivileges;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.entity.Player;

public class AddPlayerChatInputButton extends AbstractMenuViewButton<MenuAddPlayer.View> {

    private AddPlayerChatInputButton(AbstractMenuTemplateButton<MenuAddPlayer.View> templateButton, MenuAddPlayer.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuAddPlayer.View> context) {
        Player player = context.getPlayer();
        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        MenuAddPlayer menu = (MenuAddPlayer) menuView.getMenu();

        if (!island.hasPermission(inventoryViewer, IslandPrivileges.ADD_FRIEND)) {
            Message.NO_ADD_FRIEND_PERMISSION.send(inventoryViewer, island.getRequiredPlayerRole(IslandPrivileges.ADD_FRIEND));
            return;
        }

        menuView.closeView();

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

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<MenuAddPlayer.View> {

        @Override
        public MenuTemplateButton<MenuAddPlayer.View> build() {
            return new MenuTemplateButtonImpl<>(this, AddPlayerChatInputButton.class,
                    AddPlayerChatInputButton::new);
        }

    }

}
