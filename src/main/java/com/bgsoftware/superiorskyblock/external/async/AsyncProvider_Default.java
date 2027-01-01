package com.bgsoftware.superiorskyblock.external.async;

import com.bgsoftware.superiorskyblock.external.async.AsyncProvider;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.function.Consumer;

public class AsyncProvider_Default implements AsyncProvider {

    @Override
    public void teleport(Entity entity, Location location, PlayerTeleportEvent.TeleportCause cause, Consumer<Boolean> teleportResult) {
        boolean result = entity.teleport(location, cause);
        if (teleportResult != null)
            teleportResult.accept(result);
    }

}
