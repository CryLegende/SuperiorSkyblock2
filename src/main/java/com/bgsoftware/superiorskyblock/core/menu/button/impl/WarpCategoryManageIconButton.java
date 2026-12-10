package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.warps.WarpCategory;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.GameSoundImpl;
import com.bgsoftware.superiorskyblock.core.events.args.PluginEventArgs;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEvent;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialogs;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuWarpCategoryManage;
import com.bgsoftware.superiorskyblock.core.menu.view.MenuViewWrapper;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;

public class WarpCategoryManageIconButton extends AbstractMenuViewButton<MenuWarpCategoryManage.View> {

    public static final String DIALOG_ERROR_INVALID_SLOT = "invalid-slot";
    public static final String DIALOG_ERROR_ALREADY_TAKEN = "already-taken";

    private static final int SLOT_MAX_LENGTH = 4;

    public static final TextInputDialog.Texts DEFAULT_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fSlot of the Category"),
            Collections.singletonList("&7Write the slot of the category in the warps menu."),
            "&fSlot", "&a&lChange the slot", "&c&lCancel",
            DIALOG_ERROR_INVALID_SLOT, "&c{0} is not a slot between 0 and {1}.",
            DIALOG_ERROR_ALREADY_TAKEN, "&cAnother category already has the slot &e{0}&c.");

    private WarpCategoryManageIconButton(AbstractMenuTemplateButton<MenuWarpCategoryManage.View> templateButton, MenuWarpCategoryManage.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template getTemplate() {
        return (Template) super.getTemplate();
    }

    @Override
    public ItemStack createViewItem() {
        WarpCategory warpCategory = menuView.getWarpCategory();

        ItemBuilder newItemBuilder = new ItemBuilder(warpCategory.getRawIcon());
        ItemBuilder itemBuilder = getButtonTemplateItem().getBuilder();

        if (itemBuilder != null) {
            if (itemBuilder.hasDisplayName()) {
                newItemBuilder.withName(itemBuilder.getDisplayName());
            }
            if (itemBuilder.hasLore()) {
                newItemBuilder.appendLore(itemBuilder.getLore());
            }
        }

        return newItemBuilder.build(menuView.getInventoryViewer());
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuWarpCategoryManage.View> context) {
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        WarpCategory warpCategory = menuView.getWarpCategory();

        if (context.getClickType().isRightClick()) {
            menuView.setPreviousMove(false);
            plugin.getMenus().openWarpCategoryIconEdit(inventoryViewer, MenuViewWrapper.fromView(menuView), warpCategory);
            return;
        }

        Player player = context.getPlayer();

        menuView.closeView();

        TextInputDialogs.ask(player, () -> createSlotDialog(inventoryViewer, warpCategory),
                () -> listenChatInput(player, inventoryViewer, warpCategory));
    }

    private TextInputDialog createSlotDialog(SuperiorPlayer inventoryViewer, WarpCategory warpCategory) {
        TextInputDialog.Texts texts = getTemplate().dialogTexts;

        return new TextInputDialog(texts, null, "", SLOT_MAX_LENGTH, new TextInputDialog.Callback() {

            @Override
            public String check(Player player, String text) {
                String slotText = text.trim();
                int rowsSize = Menus.MENU_WARP_CATEGORIES.getRowsSize();

                Message refusal = getRefusal(warpCategory, slotText, rowsSize);
                if (refusal == null)
                    return null;

                refusal.send(player, slotText);
                return refusal == Message.INVALID_SLOT ?
                        texts.getError(DIALOG_ERROR_INVALID_SLOT, slotText, rowsSize * 9 - 1) :
                        texts.getError(DIALOG_ERROR_ALREADY_TAKEN, slotText);
            }

            @Override
            public void onSubmit(Player player, String text) {
                changeSlot(player, inventoryViewer, warpCategory, Integer.parseInt(text.trim()));
                menuView.refreshView();
            }

            @Override
            public void onCancel(Player player) {
                menuView.refreshView();
            }

        });
    }

    private void listenChatInput(Player player, SuperiorPlayer inventoryViewer, WarpCategory warpCategory) {
        Message.WARP_CATEGORY_SLOT.send(player);

        PlayerChat.listen(player, message -> {
            if (!message.equalsIgnoreCase("-cancel")) {
                Message refusal = getRefusal(warpCategory, message, Menus.MENU_WARP_CATEGORIES.getRowsSize());
                if (refusal != null) {
                    refusal.send(player, message);
                    return true;
                }

                changeSlot(player, inventoryViewer, warpCategory, Integer.parseInt(message));
            }

            PlayerChat.remove(player);

            menuView.refreshView();

            return true;
        });
    }

    /**
     * The message that tells why the text is not a slot the category can take, or null when it is one.
     */
    @Nullable
    private static Message getRefusal(WarpCategory warpCategory, String slotText, int rowsSize) {
        int slot;

        try {
            slot = Integer.parseInt(slotText);
            if (slot < 0 || slot >= rowsSize * 9)
                throw new IllegalArgumentException();
        } catch (IllegalArgumentException ex) {
            return Message.INVALID_SLOT;
        }

        if (warpCategory.getIsland().getWarpCategory(slot) != null)
            return Message.WARP_CATEGORY_SLOT_ALREADY_TAKEN;

        return null;
    }

    private static void changeSlot(Player player, SuperiorPlayer inventoryViewer, WarpCategory warpCategory, int slot) {
        int rowsSize = Menus.MENU_WARP_CATEGORIES.getRowsSize();

        PluginEvent<PluginEventArgs.IslandChangeWarpCategorySlot> event = PluginEventsFactory.callIslandChangeWarpCategorySlotEvent(
                warpCategory.getIsland(), inventoryViewer, warpCategory, slot, rowsSize * 9);

        if (!event.isCancelled()) {
            warpCategory.setSlot(event.getArgs().slot);

            Message.WARP_CATEGORY_SLOT_SUCCESS.send(player, event.getArgs().slot);

            GameSoundImpl.playSound(player, Menus.MENU_WARP_CATEGORY_MANAGE.getSuccessUpdateSound());
        }
    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<MenuWarpCategoryManage.View> {

        private final TextInputDialog.Texts dialogTexts;

        public Builder(TextInputDialog.Texts dialogTexts) {
            this.dialogTexts = dialogTexts;
        }

        @Override
        public MenuTemplateButton<MenuWarpCategoryManage.View> build() {
            return new Template(this, dialogTexts);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<MenuWarpCategoryManage.View> {

        private final TextInputDialog.Texts dialogTexts;

        Template(AbstractBuilder<MenuWarpCategoryManage.View> builder, TextInputDialog.Texts dialogTexts) {
            super(builder, WarpCategoryManageIconButton.class, WarpCategoryManageIconButton::new);
            this.dialogTexts = dialogTexts;
        }

    }

}
