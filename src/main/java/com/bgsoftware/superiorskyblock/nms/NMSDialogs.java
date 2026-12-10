package com.bgsoftware.superiorskyblock.nms;

import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.dialog.DialogWrapper;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.listener.BukkitEventsListener;
import com.bgsoftware.superiorskyblock.platform.event.args.GameEventArgs;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;

public interface NMSDialogs {

    PlayerCustomClickEventFunctions<?> createCustomClickEventFunctions();

    <V extends MenuView<V, ?>> DialogWrapper<V> createDialog(V menuView);

    void openDialog(SuperiorPlayer superiorPlayer, DialogWrapper<?> dialog);

    void closeDialog(SuperiorPlayer superiorPlayer, DialogWrapper<?> dialog);

    TextInputClickEventFunctions<?> createTextInputClickEventFunctions();

    /**
     * Shows a dialog with one text field. Its buttons send superiorskyblock:text_input/&lt;token&gt;/submit (with the
     * text of the field) and superiorskyblock:text_input/&lt;token&gt;/cancel (also sent by Escape). The dialog stays
     * on screen after a click.
     */
    void openTextInput(Player player, TextInputDialog request, String token);

    /**
     * Sends a line of the chat followed by two clickable labels, that send the same clicks as the buttons of a text
     * input dialog (superiorskyblock:text_input/&lt;token&gt;/submit and /cancel), without a text.
     */
    void sendTextInputChoice(Player player, String token, String line, String confirmLabel, String cancelLabel);

    /**
     * Closes the text input dialog shown at the given time, unless another dialog was shown since or an inventory
     * is open.
     */
    void closeTextInput(Player player, long shownAt);

    /**
     * Notes on the player that a dialog is shown (skyhand:dialogue_affiche, shared with the SkyHand plugins) and,
     * when blind is true, blinds him (skyhand:dialogue_aveugle). A Blindness that was not given for a dialog is left
     * as it is.
     */
    void markDialogShown(Player player, long shownAt, boolean blind);

    /**
     * Removes the Blindness given for a dialog, unless another dialog was shown after the given time.
     */
    void clearDialogBlindness(Player player, long shownAt);

    interface PlayerCustomClickEventFunctions<E extends Event> extends
            BukkitEventsListener.GameEventCreator<GameEventArgs.DialogClickEvent, E> {

        Class<E> getEventClass();

    }

    interface TextInputClickEventFunctions<E extends Event> extends
            BukkitEventsListener.GameEventCreator<GameEventArgs.DialogTextInputEvent, E> {

        Class<E> getEventClass();

    }

}
