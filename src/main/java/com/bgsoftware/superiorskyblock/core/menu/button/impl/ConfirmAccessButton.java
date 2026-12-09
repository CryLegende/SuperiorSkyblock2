package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuConfirmAccess;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.island.IslandAccess;
import org.bukkit.inventory.ItemStack;

public class ConfirmAccessButton extends AbstractMenuViewButton<MenuConfirmAccess.View> {

    private ConfirmAccessButton(AbstractMenuTemplateButton<MenuConfirmAccess.View> templateButton, MenuConfirmAccess.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template getTemplate() {
        return (Template) super.getTemplate();
    }

    @Override
    public ItemStack createViewItem() {
        TemplateItem templateItem = getButtonTemplateItem();
        return templateItem == null ? null : templateItem.getBuilder()
                .replaceAll("{0}", menuView.getSuperiorPlayer().getName())
                .replaceAll("{1}", menuView.getIsland().getOwner().getName())
                .build(menuView.getInventoryViewer());
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuConfirmAccess.View> context) {
        if (!getTemplate().confirm) {
            goBack(1);
            return;
        }

        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        SuperiorPlayer targetPlayer = menuView.getSuperiorPlayer();

        if (((MenuConfirmAccess) menuView.getMenu()).getAction() == Action.LEAVE) {
            IslandAccess.handleLeave(inventoryViewer, island);
            goBack(1);
            return;
        }

        switch (IslandAccess.getType(island, targetPlayer)) {
            case FRIEND:
                IslandAccess.handleRemoveFriend(inventoryViewer, island, targetPlayer);
                break;
            case COOP:
                plugin.getCommands().dispatchSubCommand(context.getPlayer(), "uncoop", targetPlayer.getName());
                break;
            case CUSTOM:
                IslandAccess.handleClearCustomAccess(inventoryViewer, island, targetPlayer);
                break;
            default:
                break;
        }

        // Back to the list the player was picked from.
        goBack(2);
    }

    private void goBack(int levels) {
        MenuView<?, ?> targetView = menuView;
        for (int i = 0; i < levels && targetView != null; ++i)
            targetView = targetView.getPreviousMenuView();

        MenuView<?, ?> previousMenuView = targetView;
        BukkitExecutor.sync(() -> {
            if (previousMenuView != null) {
                previousMenuView.refreshView();
            } else {
                menuView.closeView();
            }
        }, 1L);
    }

    public enum Action {

        REMOVE,
        LEAVE

    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<MenuConfirmAccess.View> {

        private boolean confirm;

        public Builder setConfirm(boolean confirm) {
            this.confirm = confirm;
            return this;
        }

        @Override
        public MenuTemplateButton<MenuConfirmAccess.View> build() {
            return new Template(this, confirm);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<MenuConfirmAccess.View> {

        private final boolean confirm;

        Template(AbstractBuilder<MenuConfirmAccess.View> builder, boolean confirm) {
            super(builder, ConfirmAccessButton.class, ConfirmAccessButton::new);
            this.confirm = confirm;
        }

    }

}
