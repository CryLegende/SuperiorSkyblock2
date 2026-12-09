package com.bgsoftware.superiorskyblock.service.region;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.commands.SuperiorCommand;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.service.region.InteractionResult;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.CommandsHelper;
import com.bgsoftware.superiorskyblock.core.ObjectsPools;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.player.PlayerLocales;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public class ProtectionHelper {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private ProtectionHelper() {

    }

    public static boolean shouldPreventInteraction(InteractionResult interactionResult,
                                                   @Nullable SuperiorPlayer superiorPlayer, boolean sendMessages) {
        switch (interactionResult) {
            case ISLAND_RECALCULATE:
                if (sendMessages && superiorPlayer != null)
                    Message.ISLAND_BEING_CALCULATED.send(superiorPlayer);
                return true;
            case MISSING_PRIVILEGE:
                if (sendMessages && superiorPlayer != null)
                    sendProtectionMessage(superiorPlayer.asPlayer());
                return true;
            case OUTSIDE_ISLAND:
                if (sendMessages && superiorPlayer != null)
                    Message.BUILD_OUTSIDE_ISLAND.send(superiorPlayer);
                return true;
            case SUCCESS:
                return false;
        }

        throw new IllegalStateException("No handling for result " + interactionResult);
    }

    public static void sendProtectionMessage(CommandSender sender) {
        Island island;
        try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
            island = plugin.getGrid().getIslandAt(((Player) sender).getLocation(wrapper.getHandle()));
        }
        boolean isSpawnIsland = island != null && island.isSpawn();

        Locale locale = PlayerLocales.getLocale(sender);

        if (!isSpawnIsland) {
            // Friends and coops are told that the island decides what they may do.
            Message protectedMessage = Message.ISLAND_PROTECTED;
            if (island != null) {
                SuperiorPlayer superiorPlayer = plugin.getPlayers().getSuperiorPlayer(sender);
                if (!island.isMember(superiorPlayer)) {
                    if (island.isFriend(superiorPlayer))
                        protectedMessage = Message.ISLAND_PROTECTED_FRIEND;
                    else if (island.isCoop(superiorPlayer))
                        protectedMessage = Message.ISLAND_PROTECTED_COOP;
                }
                if (protectedMessage.isEmpty(locale))
                    protectedMessage = Message.ISLAND_PROTECTED;
            }
            protectedMessage.send(sender, locale);
        } else {
            Message.SPAWN_PROTECTED.send(sender, locale);
        }

        SuperiorCommand bypassCommand = plugin.getCommands().getAdminCommand("bypass");
        if (CommandsHelper.hasCommandAccess(bypassCommand, sender))
            if (!isSpawnIsland)
                Message.ISLAND_PROTECTED_OPPED.send(sender, locale);
            else
                Message.SPAWN_PROTECTED_OPPED.send(sender, locale);
    }

}
