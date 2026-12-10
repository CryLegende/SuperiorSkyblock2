package com.bgsoftware.superiorskyblock.island.preview;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.IslandPreview;
import com.bgsoftware.superiorskyblock.api.menu.MenuIslandCreationConfig;
import com.bgsoftware.superiorskyblock.api.schematic.Schematic;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.MenuActions;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialogs;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import com.google.common.base.Preconditions;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;

public class SIslandPreview implements IslandPreview {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    // A dialog would hide the island that is being looked at, so the choice is two clickable labels in the chat.
    // The texts are in config.yml (text-input-dialogs.island-preview): text, confirm and cancel.
    private static final TextInputDialog.Texts DEFAULT_CHOICE_TEXTS = TextInputDialog.Texts.of(
            Collections.emptyList(),
            Collections.singletonList("&7&l\u00AB &e&lPreview &8&l\u00BB &7Click to choose:"),
            "", "&a&l[Create the island]", "&c&l[Cancel]");

    private final SuperiorPlayer superiorPlayer;
    private final Location previewLocation;
    private final Schematic schematic;
    private final String islandName;
    private final GameMode previousGameMode;

    public SIslandPreview(SuperiorPlayer superiorPlayer, Location previewLocation, Schematic schematic, String islandName, GameMode previousGameMode) {
        this.superiorPlayer = superiorPlayer;
        this.previewLocation = previewLocation;
        this.schematic = schematic;
        this.islandName = islandName;
        this.previousGameMode = previousGameMode;

        Player player = superiorPlayer.asPlayer();
        Preconditions.checkNotNull(player, "Cannot start island preview to an offline player.");

        PlayerChat.listen(player, message -> {
            if (message.equalsIgnoreCase(Message.ISLAND_PREVIEW_CONFIRM_TEXT.getMessage(superiorPlayer.getUserLocale()))) {
                handleConfirm();
                return true;
            } else if (message.equalsIgnoreCase(Message.ISLAND_PREVIEW_CANCEL_TEXT.getMessage(superiorPlayer.getUserLocale()))) {
                handleCancel();
                return true;
            }

            return false;
        });
    }

    /**
     * Sends the line with the two buttons that confirm or cancel the preview, for clients that can click it. The
     * words typed in the chat work for every client.
     */
    public void sendChoice() {
        Player player = superiorPlayer.asPlayer();
        if (player == null)
            return;

        ConfigurationSection dialogsSection = plugin.getSettings().getTextInputDialogsSection();
        TextInputDialog.Texts texts = TextInputDialog.Texts.parse(dialogsSection == null ? null :
                dialogsSection.getConfigurationSection("island-preview"), DEFAULT_CHOICE_TEXTS);

        String line = texts.getText().isEmpty() ? "" : texts.getText().get(0);

        TextInputDialogs.sendChoice(player, line, texts.getConfirmLabel(), texts.getCancelLabel(), () -> {
            if (plugin.getGrid().getIslandPreview(superiorPlayer) == this)
                handleConfirm();
        }, () -> {
            if (plugin.getGrid().getIslandPreview(superiorPlayer) == this)
                handleCancel();
        });
    }

    @Override
    public SuperiorPlayer getPlayer() {
        return superiorPlayer;
    }

    @Override
    public Location getLocation() {
        return previewLocation.clone();
    }

    @Override
    public Location getLocation(Location location) {
        if (location != null) {
            location.setWorld(this.previewLocation.getWorld());
            location.setX(this.previewLocation.getX());
            location.setY(this.previewLocation.getY());
            location.setZ(this.previewLocation.getZ());
            location.setYaw(this.previewLocation.getYaw());
            location.setPitch(this.previewLocation.getPitch());
        }

        return location;
    }

    @Override
    public String getSchematic() {
        return this.schematic.getName();
    }

    @Override
    public String getIslandName() {
        return this.islandName;
    }

    @Override
    public GameMode getPreviousGameMode() {
        return this.previousGameMode;
    }

    @Override
    public void handleConfirm() {
        MenuIslandCreationConfig creationConfig = plugin.getProviders().getMenusProvider().getIslandCreationConfig(this.schematic);
        MenuActions.simulateIslandCreationClick(superiorPlayer, islandName, creationConfig, false, superiorPlayer.getOpenedView());
        superiorPlayer.runIfOnline(PlayerChat::remove);
    }

    @Override
    public void handleCancel() {
        plugin.getGrid().cancelIslandPreview(superiorPlayer);
        Message.ISLAND_PREVIEW_CANCEL.send(superiorPlayer);
    }

    @Override
    public void handleEscape() {
        plugin.getGrid().cancelIslandPreview(superiorPlayer);
        Message.ISLAND_PREVIEW_CANCEL_DISTANCE.send(superiorPlayer);
    }

}
