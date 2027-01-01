package com.bgsoftware.superiorskyblock.external.async;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.function.Consumer;

public interface AsyncProvider {

    default void teleport(Entity entity, Location location) {
        teleport(entity, location, PlayerTeleportEvent.TeleportCause.PLUGIN, r -> {
        });
    }

    void teleport(Entity entity, Location location, PlayerTeleportEvent.TeleportCause cause, Consumer<Boolean> teleportResult);


}
