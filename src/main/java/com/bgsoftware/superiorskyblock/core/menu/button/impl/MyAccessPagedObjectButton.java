package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.PagedMenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractPagedMenuButton;
import com.bgsoftware.superiorskyblock.core.menu.button.PagedMenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuConfirmAccess;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuMyAccess;
import org.bukkit.inventory.ItemStack;

public class MyAccessPagedObjectButton extends AbstractPagedMenuButton<MenuMyAccess.View, Island> {

    private MyAccessPagedObjectButton(MenuTemplateButton<MenuMyAccess.View> templateButton, MenuMyAccess.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuMyAccess.View> context) {
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();

        if (context.getClickType().isRightClick()) {
            Menus.MENU_CONFIRM_LEAVE_ACCESS.createView(inventoryViewer,
                    new MenuConfirmAccess.Args(pagedObject, inventoryViewer), menuView);
        } else {
            plugin.getCommands().dispatchSubCommand(context.getPlayer(), "visit", pagedObject.getOwner().getName());
        }
    }

    @Override
    public ItemStack modifyViewItem(ItemBuilder itemBuilder) {
        MenuMyAccess menu = (MenuMyAccess) menuView.getMenu();
        SuperiorPlayer owner = pagedObject.getOwner();
        String islandName = pagedObject.getName().isEmpty() ? owner.getName() : pagedObject.getName();

        return itemBuilder
                .replaceAll("{0}", owner.getName())
                .replaceAll("{1}", islandName)
                .replaceAll("{2}", menu.getStatus(pagedObject, menuView.getInventoryViewer()))
                .asSkullOf(owner)
                .build(menuView.getInventoryViewer());
    }

    public static class Builder extends PagedMenuTemplateButtonImpl.AbstractBuilder<MenuMyAccess.View, Island> {

        @Override
        public PagedMenuTemplateButton<MenuMyAccess.View, Island> build() {
            return new PagedMenuTemplateButtonImpl<>(this, MyAccessPagedObjectButton.class,
                    MyAccessPagedObjectButton::new);
        }

    }

}
