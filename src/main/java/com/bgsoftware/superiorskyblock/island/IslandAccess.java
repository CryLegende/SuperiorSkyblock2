package com.bgsoftware.superiorskyblock.island;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.events.IslandUncoopPlayerEvent;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.privilege.IslandPrivileges;

import java.util.Collections;

/**
 * Flows of the island accesses given to players that are not members: friends, temporary coops
 * and players with individual permissions.
 */
public class IslandAccess {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private IslandAccess() {

    }

    public enum Type {

        FRIEND,
        COOP,
        CUSTOM,
        NONE

    }

    public static Type getType(Island island, SuperiorPlayer superiorPlayer) {
        if (island.isMember(superiorPlayer))
            return Type.NONE;
        if (island.isFriend(superiorPlayer))
            return Type.FRIEND;
        if (island.isCoop(superiorPlayer))
            return Type.COOP;
        if (hasCustomAccess(island, superiorPlayer))
            return Type.CUSTOM;
        return Type.NONE;
    }

    public static boolean isTemporaryCoop(Island island, SuperiorPlayer superiorPlayer) {
        return island.isCoop(superiorPlayer) && !island.isFriend(superiorPlayer);
    }

    public static boolean hasCustomAccess(Island island, SuperiorPlayer superiorPlayer) {
        return island.getPlayerPermissions().containsKey(superiorPlayer) &&
                !island.getPermissionNode(superiorPlayer).getCustomPermissions().isEmpty();
    }

    public static boolean isFriendsLimitReached(Island island) {
        int friendsLimit = island.getFriendsLimit();
        int friendsCount = island instanceof SIsland ? ((SIsland) island).getFriendsCount() : island.getFriends().size();
        return friendsLimit >= 0 && friendsCount >= friendsLimit;
    }

    public static boolean handleAddFriend(SuperiorPlayer caller, Island island, SuperiorPlayer target) {
        // Friends are a kind of coop, they are off with coops.
        if (!plugin.getSettings().isCoopMembers())
            return false;

        if (!island.hasPermission(caller, IslandPrivileges.ADD_FRIEND)) {
            Message.NO_ADD_FRIEND_PERMISSION.send(caller, island.getRequiredPlayerRole(IslandPrivileges.ADD_FRIEND));
            return false;
        }

        if (island.isMember(target)) {
            Message.ALREADY_IN_ISLAND_OTHER.send(caller);
            return false;
        }

        if (island.isBanned(target)) {
            Message.FRIEND_BANNED_PLAYER.send(caller);
            return false;
        }

        if (island.isFriend(target)) {
            Message.PLAYER_ALREADY_FRIEND.send(caller);
            return false;
        }

        if (isFriendsLimitReached(island)) {
            Message.FRIENDS_LIMIT_EXCEED.send(caller);
            return false;
        }

        if (island instanceof SIsland) {
            // Checked again with the add itself: another player of the island may act at the same time.
            switch (((SIsland) island).tryAddFriend(target, caller, island.getFriendsLimit())) {
                case BANNED:
                    Message.FRIEND_BANNED_PLAYER.send(caller);
                    return false;
                case ALREADY_FRIEND:
                    Message.PLAYER_ALREADY_FRIEND.send(caller);
                    return false;
                case LIMIT_REACHED:
                    Message.FRIENDS_LIMIT_EXCEED.send(caller);
                    return false;
                default:
                    break;
            }
        } else {
            island.addFriend(target, caller);
        }

        IslandUtils.sendMessage(island, Message.ADD_FRIEND_ANNOUNCEMENT, Collections.emptyList(),
                caller.getName(), target.getName());

        if (island.getName().isEmpty())
            Message.JOINED_ISLAND_AS_FRIEND.send(target, island.getOwner().getName());
        else
            Message.JOINED_ISLAND_AS_FRIEND_NAME.send(target, island.getName());

        return true;
    }

    public static boolean handleRemoveFriend(SuperiorPlayer caller, Island island, SuperiorPlayer target) {
        if (!island.hasPermission(caller, IslandPrivileges.REMOVE_FRIEND)) {
            Message.NO_REMOVE_FRIEND_PERMISSION.send(caller, island.getRequiredPlayerRole(IslandPrivileges.REMOVE_FRIEND));
            return false;
        }

        if (!island.isFriend(target))
            return false;

        island.removeFriend(target);

        IslandUtils.sendMessage(island, Message.REMOVE_FRIEND_ANNOUNCEMENT, Collections.emptyList(),
                caller.getName(), target.getName());

        if (island.getName().isEmpty())
            Message.LEFT_ISLAND_FRIEND.send(target, island.getOwner().getName(), caller.getName());
        else
            Message.LEFT_ISLAND_FRIEND_NAME.send(target, island.getName(), caller.getName());

        return true;
    }

    public static boolean handleClearCustomAccess(SuperiorPlayer caller, Island island, SuperiorPlayer target) {
        if (!island.hasPermission(caller, IslandPrivileges.SET_PERMISSION)) {
            Message.NO_PERMISSION_CHECK_PERMISSION.send(caller, island.getRequiredPlayerRole(IslandPrivileges.SET_PERMISSION));
            return false;
        }

        if (!PluginEventsFactory.callIslandClearPlayerPrivilegesEvent(island, caller, target))
            return false;

        island.resetPermissions(target);
        Message.PERMISSIONS_RESET_PLAYER.send(caller, target.getName());

        return true;
    }

    public static boolean handleLeave(SuperiorPlayer superiorPlayer, Island island) {
        if (island.isFriend(superiorPlayer)) {
            island.removeFriend(superiorPlayer);
            IslandUtils.sendMessage(island, Message.FRIEND_LEFT_ACCESS_ANNOUNCEMENT, Collections.emptyList(),
                    superiorPlayer.getName());
        } else if (island.isCoop(superiorPlayer)) {
            if (!PluginEventsFactory.callIslandUncoopPlayerEvent(island, superiorPlayer, superiorPlayer,
                    IslandUncoopPlayerEvent.UncoopReason.PLAYER))
                return false;

            island.removeCoop(superiorPlayer);
            IslandUtils.sendMessage(island, Message.COOP_LEFT_ACCESS_ANNOUNCEMENT, Collections.emptyList(),
                    superiorPlayer.getName());
        } else {
            return false;
        }

        Message.LEFT_ISLAND_ACCESS.send(superiorPlayer, island.getOwner().getName(), island.getName());

        return true;
    }

}
