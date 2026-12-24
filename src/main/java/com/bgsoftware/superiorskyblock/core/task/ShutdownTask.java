package com.bgsoftware.superiorskyblock.core.task;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.core.logging.Log;

public class ShutdownTask extends Thread {

    /**
     * How long a server that is stopping has to disable the plugin itself.
     */
    private static final long SERVER_STOP_TIMEOUT = 60000L;

    private final SuperiorSkyblockPlugin plugin;
    /**
     * This task is created while the plugin loads, on the main thread of the server.
     */
    private final Thread serverThread = Thread.currentThread();

    public ShutdownTask(SuperiorSkyblockPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        // A signal (machine reboot, closed console) runs the shutdown hook of the server as well, which stops it normally and
        // disables this plugin on the main thread, after the ones that depend on it. Saving from here at the same time closed
        // the database while it was still used: the normal shutdown then failed with "Database Executor is not running".
        long deadline = System.currentTimeMillis() + SERVER_STOP_TIMEOUT;
        try {
            while (!plugin.getGrid().wasPluginDisabled() && serverThread.isAlive() && System.currentTimeMillis() < deadline)
                Thread.sleep(50L);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }

        if (!plugin.getGrid().wasPluginDisabled()) {
            Log.error("Detected crash. SuperiorSkyblock will attempt to save data...");
            plugin.onDisable();
        }
    }

}
