package com.bgsoftware.superiorskyblock.commands.player;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.commands.ISuperiorCommand;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuIslandPlayers;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CmdMembers implements ISuperiorCommand {

    @Override
    public List<String> getAliases() {
        return Arrays.asList("members", "acces", "acc\u00e8s");
    }

    @Override
    public String getPermission() {
        return "superior.island.members";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "members";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_MEMBERS.getMessage(locale);
    }

    @Override
    public int getMinArgs() {
        return 1;
    }

    @Override
    public int getMaxArgs() {
        return 1;
    }

    @Override
    public boolean canBeExecutedByConsole() {
        return false;
    }

    @Override
    public void execute(SuperiorSkyblockPlugin plugin, CommandSender sender, String[] args) {
        // Opens the island players menu: members, friends, coops, individual accesses and banned players.
        MenuIslandPlayers.openFor(plugin.getPlayers().getSuperiorPlayer(sender));
    }

    @Override
    public List<String> tabComplete(SuperiorSkyblockPlugin plugin, CommandSender sender, String[] args) {
        return Collections.emptyList();
    }

}
