package com.bgsoftware.superiorskyblock.api.events;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.bank.BankTransaction;
import org.bukkit.command.CommandSender;

/**
 * IslandBankTransactionEvent is called once a bank transaction is done, completed or failed, after the balance of the
 * bank was changed. It cannot be cancelled: listeners read what happened, to keep their own history for example.
 * It is called from the thread that made the transaction, inside the call of the plugin that asked for it.
 */
public class IslandBankTransactionEvent extends IslandEvent {

    private final BankTransaction transaction;
    @Nullable
    private final CommandSender sender;
    private final boolean admin;

    /**
     * The constructor of the event.
     *
     * @param island      The island of the bank.
     * @param transaction The transaction that was made.
     * @param sender      Who made the transaction: the player for a deposit or a withdraw of a player, the sender given
     *                    to an admin deposit or withdraw. Null when the player is offline.
     * @param admin       Whether the transaction was an admin deposit or withdraw (no money taken from or given to a
     *                    player, made by a command or by another plugin).
     */
    public IslandBankTransactionEvent(Island island, BankTransaction transaction, @Nullable CommandSender sender,
                                      boolean admin) {
        super(island);
        this.transaction = transaction;
        this.sender = sender;
        this.admin = admin;
    }

    /**
     * Get the transaction that was made.
     */
    public BankTransaction getTransaction() {
        return transaction;
    }

    /**
     * Get who made the transaction, null when the player is offline.
     */
    @Nullable
    public CommandSender getSender() {
        return sender;
    }

    /**
     * Whether the transaction was an admin deposit or withdraw.
     */
    public boolean isAdmin() {
        return admin;
    }

}
