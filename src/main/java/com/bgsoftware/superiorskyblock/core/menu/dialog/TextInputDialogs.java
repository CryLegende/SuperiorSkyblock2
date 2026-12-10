package com.bgsoftware.superiorskyblock.core.menu.dialog;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.nms.NMSDialogs;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Text written by players from menus, asked in a native dialog (clients 1.21.6 and newer) instead of the chat.
 * <p>
 * A client can send any custom click at any time, so every shown dialog gets a random token, put in the click key
 * of its buttons (superiorskyblock:text_input/&lt;token&gt;/&lt;submit|cancel&gt;), and one dialog is expected per
 * player. A click is accepted once, with the expected token and before the dialog expires; anything else is ignored.
 * The callbacks check everything again (permissions, limits), like the chat inputs do.
 * <p>
 * The dialog stays on screen after a click: the server closes it, shows it again with an error line, or opens the
 * next menu in its place. While it is shown the player is blinded, like in the dialogs of the SkyHand plugins
 * (shared player key skyhand:dialogue_aveugle); the effect is removed when he answers, quits, opens an inventory or
 * the dialog expires. A Blindness that was not given for a dialog is never touched.
 */
public final class TextInputDialogs {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();
    private static final int TOKEN_LENGTH = 32;

    private static final Map<UUID, Pending> pendingDialogs = new ConcurrentHashMap<>();
    private static final Map<UUID, PendingChoice> pendingChoices = new ConcurrentHashMap<>();

    private TextInputDialogs() {

    }

    /**
     * Whether this player can get a text input dialog. When false, the text is asked in the chat.
     */
    public static boolean isSupported(Player player) {
        if (!plugin.getSettings().isTextInputDialogs() || !plugin.getNMSDialogs().isPresent())
            return false;
        return getClientProtocol(player) >= plugin.getSettings().getTextInputDialogsMinProtocol();
    }

    /**
     * Asks a text in a dialog when the client can show it, in the chat otherwise. The menu of the player must already
     * be closed: the dialog is shown on the next tick, once it is. May be called from any thread.
     *
     * @param dialog       creates the dialog, called on the main thread
     * @param chatFallback asks the text in the chat, called on the main thread when the dialog cannot be shown
     */
    public static void ask(Player player, Supplier<TextInputDialog> dialog, Runnable chatFallback) {
        if (!isSupported(player)) {
            BukkitExecutor.ensureMain(chatFallback);
            return;
        }

        BukkitExecutor.sync(() -> {
            if (player.isOnline() && !open(player, dialog.get()))
                chatFallback.run();
        });
    }

    /**
     * Sends a line of the chat with two buttons to click, for a choice that is made while the player looks at the
     * world (a dialog would hide it). The buttons are clickable chat components of clients 1.21.6 and newer.
     * A button is accepted once, before the choice expires, and the choice is dropped when the player quits.
     *
     * @return false when the client cannot click it: the choice is made by typing
     */
    public static boolean sendChoice(Player player, String line, String confirmLabel, String cancelLabel,
                                     Runnable onConfirm, Runnable onCancel) {
        NMSDialogs nmsDialogs = plugin.getNMSDialogs().orElse(null);
        if (nmsDialogs == null || !isSupported(player) || !player.isOnline())
            return false;

        PendingChoice choice = new PendingChoice(newToken(), onConfirm, onCancel);
        PendingChoice replaced = pendingChoices.put(player.getUniqueId(), choice);
        if (replaced != null)
            replaced.cancelExpiry();

        try {
            nmsDialogs.sendTextInputChoice(player, choice.token, line, confirmLabel, cancelLabel);
        } catch (Throwable error) {
            pendingChoices.remove(player.getUniqueId(), choice);
            Log.error(error, "Could not send a choice line to ", player.getName(), ":");
            return false;
        }

        UUID playerUUID = player.getUniqueId();
        choice.expiryTask = BukkitExecutor.sync(() -> pendingChoices.remove(playerUUID, choice),
                plugin.getSettings().getTextInputDialogsExpiry() * 20L);

        return true;
    }

    /**
     * Shows the dialog now, in place of the dialog or menu the player has open. Must be called on the main thread.
     *
     * @return false when the dialog could not be shown: the caller asks in the chat instead
     */
    public static boolean open(Player player, TextInputDialog request) {
        NMSDialogs nmsDialogs = plugin.getNMSDialogs().orElse(null);
        if (nmsDialogs == null || !player.isOnline())
            return false;

        UUID playerUUID = player.getUniqueId();
        long expiry = plugin.getSettings().getTextInputDialogsExpiry();
        long shownAt = System.currentTimeMillis();
        Pending ticket = new Pending(newToken(), request, shownAt, shownAt + expiry * 1000L);

        // The dialog expected before is replaced: its answer will be ignored.
        Pending replaced = pendingDialogs.put(playerUUID, ticket);
        if (replaced != null)
            replaced.cancelExpiry();

        try {
            nmsDialogs.markDialogShown(player, shownAt, plugin.getSettings().isTextInputDialogsBlind());
            nmsDialogs.openTextInput(player, request, ticket.token);
        } catch (Throwable error) {
            pendingDialogs.remove(playerUUID, ticket);
            clearBlindness(nmsDialogs, player, shownAt);
            Log.error(error, "Could not show a text input dialog to ", player.getName(), ":");
            return false;
        }

        ticket.expiryTask = BukkitExecutor.sync(() -> expire(playerUUID, ticket), expiry * 20L);

        return true;
    }

    /**
     * A button of a text input dialog was clicked, or Escape. May be called from any thread.
     *
     * @param confirmed true for the confirm button, false for the cancel button and Escape
     * @param text      the text of the field (null when cancelled)
     */
    public static void handleResponse(Player player, String token, boolean confirmed, @Nullable String text) {
        UUID playerUUID = player.getUniqueId();

        PendingChoice choice = pendingChoices.get(playerUUID);
        if (choice != null && choice.matches(token)) {
            if (pendingChoices.remove(playerUUID, choice)) {
                choice.cancelExpiry();
                BukkitExecutor.ensureMain(() -> {
                    try {
                        (confirmed ? choice.onConfirm : choice.onCancel).run();
                    } catch (Throwable error) {
                        Log.error(error, "An unexpected error occurred while handling the choice of ", player.getName(), ":");
                    }
                });
            }
            return;
        }

        Pending ticket = pendingDialogs.get(playerUUID);

        if (ticket == null) {
            // No dialog is expected from this player: the one on screen was left (expired, plugin reloaded).
            BukkitExecutor.ensureMain(() -> {
                if (player.isOnline())
                    plugin.getNMSDialogs().ifPresent(nmsDialogs -> {
                        nmsDialogs.closeTextInput(player, Long.MAX_VALUE);
                        clearBlindness(nmsDialogs, player, Long.MAX_VALUE);
                    });
            });
            return;
        }

        // An older dialog, or a click already handled: ignored.
        if (!ticket.matches(token) || !pendingDialogs.remove(playerUUID, ticket))
            return;

        ticket.cancelExpiry();

        BukkitExecutor.ensureMain(() -> answer(player, ticket, confirmed, text == null ? "" : text));
    }

    private static void answer(Player player, Pending ticket, boolean confirmed, String text) {
        NMSDialogs nmsDialogs = plugin.getNMSDialogs().orElse(null);
        if (nmsDialogs == null || !player.isOnline())
            return;

        TextInputDialog request = ticket.request;
        TextInputDialog.Callback callback = request.getCallback();

        try {
            if (System.currentTimeMillis() >= ticket.expiresAt) {
                nmsDialogs.closeTextInput(player, ticket.shownAt);
                callback.onExpire(player);
            } else if (!confirmed) {
                nmsDialogs.closeTextInput(player, ticket.shownAt);
                callback.onCancel(player);
            } else {
                // The client does not send more than the field accepts, unless it is modified.
                String written = text.length() > request.getMaxLength() ? text.substring(0, request.getMaxLength()) : text;
                String error = callback.check(player, written);
                if (error == null) {
                    // Closed before the callback opens the next menu.
                    nmsDialogs.closeTextInput(player, ticket.shownAt);
                    callback.onSubmit(player, written);
                } else if (!open(player, request.withError(error, written))) {
                    nmsDialogs.closeTextInput(player, ticket.shownAt);
                    callback.onCancel(player);
                }
            }
        } catch (Throwable error) {
            Log.error(error, "An unexpected error occurred while handling the text input dialog of ", player.getName(), ":");
        } finally {
            // Sight back, unless another dialog was shown in its place.
            if (!pendingDialogs.containsKey(player.getUniqueId()))
                clearBlindness(nmsDialogs, player, ticket.shownAt);
        }
    }

    private static void expire(UUID playerUUID, Pending ticket) {
        if (!pendingDialogs.remove(playerUUID, ticket))
            return;

        Player player = Bukkit.getPlayer(playerUUID);
        NMSDialogs nmsDialogs = plugin.getNMSDialogs().orElse(null);
        if (player == null || nmsDialogs == null)
            return;

        try {
            nmsDialogs.closeTextInput(player, ticket.shownAt);
            clearBlindness(nmsDialogs, player, ticket.shownAt);
            ticket.request.getCallback().onExpire(player);
        } catch (Throwable error) {
            Log.error(error, "An unexpected error occurred while expiring the text input dialog of ", player.getName(), ":");
        }
    }

    /**
     * The player left: his dialog is dropped and his sight given back, so the effect is not saved with him.
     */
    public static void onQuit(Player player) {
        PendingChoice choice = pendingChoices.remove(player.getUniqueId());
        if (choice != null)
            choice.cancelExpiry();

        Pending ticket = pendingDialogs.remove(player.getUniqueId());
        if (ticket != null) {
            ticket.cancelExpiry();
            plugin.getNMSDialogs().ifPresent(nmsDialogs -> clearBlindness(nmsDialogs, player, ticket.shownAt));
        }
    }

    /**
     * An inventory opened in place of the dialog: the dialog is dropped and the sight given back.
     */
    public static void onInventoryOpen(Player player) {
        if (pendingDialogs.isEmpty())
            return;

        Pending ticket = pendingDialogs.remove(player.getUniqueId());
        if (ticket != null) {
            ticket.cancelExpiry();
            plugin.getNMSDialogs().ifPresent(nmsDialogs -> clearBlindness(nmsDialogs, player, ticket.shownAt));
        }
    }

    /**
     * Removes a dialog Blindness left on the player by a crash.
     */
    public static void onJoin(Player player) {
        plugin.getNMSDialogs().ifPresent(nmsDialogs -> clearBlindness(nmsDialogs, player, Long.MAX_VALUE));
    }

    /**
     * Closes every dialog and gives the sight back (plugin disabled). Must be called on the main thread.
     */
    public static void closeAll() {
        for (PendingChoice choice : pendingChoices.values())
            choice.cancelExpiry();
        pendingChoices.clear();

        Iterator<Map.Entry<UUID, Pending>> iterator = pendingDialogs.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Pending> entry = iterator.next();
            iterator.remove();
            Pending ticket = entry.getValue();
            ticket.cancelExpiry();
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) {
                plugin.getNMSDialogs().ifPresent(nmsDialogs -> {
                    try {
                        nmsDialogs.closeTextInput(player, ticket.shownAt);
                    } finally {
                        clearBlindness(nmsDialogs, player, ticket.shownAt);
                    }
                });
            }
        }
    }

    private static void clearBlindness(NMSDialogs nmsDialogs, Player player, long shownAt) {
        try {
            nmsDialogs.clearDialogBlindness(player, shownAt);
        } catch (Throwable error) {
            Log.error(error, "Could not give the sight back to ", player.getName(), " after a dialog:");
        }
    }

    private static String newToken() {
        byte[] bytes = new byte[TOKEN_LENGTH / 2];
        RANDOM.nextBytes(bytes);
        char[] token = new char[TOKEN_LENGTH];
        for (int i = 0; i < bytes.length; ++i) {
            token[i * 2] = HEX_DIGITS[(bytes[i] >> 4) & 0xF];
            token[i * 2 + 1] = HEX_DIGITS[bytes[i] & 0xF];
        }
        return new String(token);
    }

    /**
     * The protocol version of the player's client, given by ViaVersion when it is installed. Without it, every client
     * has the version of the server. ViaVersion is optional: it is reached by reflection, through its own class loader.
     */
    private static int getClientProtocol(Player player) {
        Plugin viaVersion = Bukkit.getPluginManager().getPlugin("ViaVersion");
        if (viaVersion == null || !viaVersion.isEnabled())
            return Integer.MAX_VALUE;

        try {
            Class<?> viaClass = Class.forName("com.viaversion.viaversion.api.Via", true, viaVersion.getClass().getClassLoader());
            Method getApiMethod = viaClass.getMethod("getAPI");
            Object viaApi = getApiMethod.invoke(null);
            Class<?> viaApiClass = getApiMethod.getReturnType();
            try {
                Method getPlayerVersionMethod = viaApiClass.getMethod("getPlayerVersion", UUID.class);
                return ((Number) getPlayerVersionMethod.invoke(viaApi, player.getUniqueId())).intValue();
            } catch (NoSuchMethodException error) {
                // Newer ViaVersion: a ProtocolVersion object.
                Object protocolVersion = viaApiClass.getMethod("getPlayerProtocolVersion", UUID.class)
                        .invoke(viaApi, player.getUniqueId());
                return ((Number) protocolVersion.getClass().getMethod("getVersion").invoke(protocolVersion)).intValue();
            }
        } catch (Throwable error) {
            // Unknown version: the chat is used.
            return -1;
        }
    }

    private static final class Pending {

        private final String token;
        private final TextInputDialog request;
        private final long shownAt;
        private final long expiresAt;
        @Nullable
        private volatile BukkitTask expiryTask;

        Pending(String token, TextInputDialog request, long shownAt, long expiresAt) {
            this.token = token;
            this.request = request;
            this.shownAt = shownAt;
            this.expiresAt = expiresAt;
        }

        boolean matches(@Nullable String token) {
            return token != null && token.length() == TOKEN_LENGTH && MessageDigest.isEqual(
                    this.token.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
        }

        void cancelExpiry() {
            BukkitTask expiryTask = this.expiryTask;
            if (expiryTask != null)
                expiryTask.cancel();
        }

    }

    private static final class PendingChoice {

        private final String token;
        private final Runnable onConfirm;
        private final Runnable onCancel;
        @Nullable
        private volatile BukkitTask expiryTask;

        PendingChoice(String token, Runnable onConfirm, Runnable onCancel) {
            this.token = token;
            this.onConfirm = onConfirm;
            this.onCancel = onCancel;
        }

        boolean matches(@Nullable String token) {
            return token != null && token.length() == TOKEN_LENGTH && MessageDigest.isEqual(
                    this.token.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
        }

        void cancelExpiry() {
            BukkitTask expiryTask = this.expiryTask;
            if (expiryTask != null)
                expiryTask.cancel();
        }

    }

}
