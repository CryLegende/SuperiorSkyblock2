package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.core.MoneyAmount;
import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.bank.BankTransaction;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.world.GameSound;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.MenuActions;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialogs;
import com.bgsoftware.superiorskyblock.core.menu.view.impl.IslandMenuView;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

public class BankCustomWithdrawButton extends AbstractMenuViewButton<IslandMenuView> {

    public static final String DIALOG_ERROR_INVALID_AMOUNT = "invalid-amount";

    private static final int AMOUNT_MAX_LENGTH = 24;

    public static final TextInputDialog.Texts DEFAULT_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fWithdraw Money"),
            Collections.singletonList("&7Write the amount of money to withdraw from the island bank."),
            "&fAmount", "&a&lWithdraw", "&c&lCancel",
            DIALOG_ERROR_INVALID_AMOUNT, "&c{0} is not a valid amount.");

    private BankCustomWithdrawButton(AbstractMenuTemplateButton<IslandMenuView> templateButton, IslandMenuView menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template getTemplate() {
        return (Template) super.getTemplate();
    }

    @Override
    public void onButtonClick(ButtonClickContext<IslandMenuView> context) {
        Player player = context.getPlayer();
        SuperiorPlayer clickedPlayer = plugin.getPlayers().getSuperiorPlayer(player);

        Island island = menuView.getIsland();

        menuView.closeView();

        TextInputDialogs.ask(player, () -> createAmountDialog(clickedPlayer, island),
                () -> listenChatInput(player, clickedPlayer, island));
    }

    private TextInputDialog createAmountDialog(SuperiorPlayer clickedPlayer, Island island) {
        TextInputDialog.Texts texts = getTemplate().dialogTexts;

        return new TextInputDialog(texts, null, "", AMOUNT_MAX_LENGTH, new TextInputDialog.Callback() {

            @Override
            public String check(Player player, String text) {
                try {
                    MoneyAmount.parse(text);
                    return null;
                } catch (IllegalArgumentException ex) {
                    Message.INVALID_AMOUNT.send(clickedPlayer, text);
                    return texts.getError(DIALOG_ERROR_INVALID_AMOUNT, text);
                }
            }

            @Override
            public void onSubmit(Player player, String text) {
                if (plugin.getGrid().getIslandByUUID(island.getUniqueId()) != null)
                    handleAmount(clickedPlayer, island, text);
            }

        });
    }

    private void listenChatInput(Player player, SuperiorPlayer clickedPlayer, Island island) {
        Message.BANK_WITHDRAW_CUSTOM.send(clickedPlayer);

        PlayerChat.listen(player, message -> {
            handleAmount(clickedPlayer, island, message);

            PlayerChat.remove(player);

            return true;
        });
    }

    private void handleAmount(SuperiorPlayer clickedPlayer, Island island, String message) {
        try {
            BigDecimal newAmount = MoneyAmount.parse(message);
            BankTransaction bankTransaction = island.getIslandBank().withdrawMoney(clickedPlayer, newAmount, null);
            MenuActions.handleWithdraw(clickedPlayer, island, bankTransaction,
                    getTemplate().successSound, getTemplate().failSound, newAmount);
        } catch (IllegalArgumentException ex) {
            Message.INVALID_AMOUNT.send(clickedPlayer, message);
        }
    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<IslandMenuView> {

        private GameSound successSound;
        private GameSound failSound;
        private TextInputDialog.Texts dialogTexts = DEFAULT_DIALOG_TEXTS;

        public Builder setSuccessSound(GameSound successSound) {
            this.successSound = successSound;
            return this;
        }

        public Builder setFailSound(GameSound failSound) {
            this.failSound = failSound;
            return this;
        }

        public Builder setDialogTexts(TextInputDialog.Texts dialogTexts) {
            this.dialogTexts = dialogTexts;
            return this;
        }

        @Override
        public MenuTemplateButton<IslandMenuView> build() {
            this.clickSound = null;
            return new Template(this, successSound, failSound, dialogTexts);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<IslandMenuView> {

        @Nullable
        private final GameSound successSound;
        @Nullable
        private final GameSound failSound;
        private final TextInputDialog.Texts dialogTexts;

        Template(AbstractBuilder<IslandMenuView> builder, @Nullable GameSound successSound, @Nullable GameSound failSound,
                 TextInputDialog.Texts dialogTexts) {
            super(builder, BankCustomWithdrawButton.class, BankCustomWithdrawButton::new);
            this.successSound = successSound;
            this.failSound = failSound;
            this.dialogTexts = dialogTexts;
        }

    }

}
