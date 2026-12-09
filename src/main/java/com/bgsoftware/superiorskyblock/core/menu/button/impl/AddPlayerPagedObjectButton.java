package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.PagedMenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractPagedMenuButton;
import com.bgsoftware.superiorskyblock.core.menu.button.PagedMenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuAddPlayer;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.island.IslandAccess;
import org.bukkit.inventory.ItemStack;

public class AddPlayerPagedObjectButton extends AbstractPagedMenuButton<MenuAddPlayer.View, SuperiorPlayer> {

    private AddPlayerPagedObjectButton(MenuTemplateButton<MenuAddPlayer.View> templateButton, MenuAddPlayer.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuAddPlayer.View> context) {
        if (context.getClickType().isRightClick()) {
            IslandAccess.handleAddFriend(menuView.getInventoryViewer(), menuView.getIsland(), pagedObject);
        } else {
            // Same path as the coop command: privilege, limit, event and announcements.
            plugin.getCommands().dispatchSubCommand(context.getPlayer(), "coop", pagedObject.getName());
        }
    }

    @Override
    public ItemStack modifyViewItem(ItemBuilder itemBuilder) {
        return itemBuilder
                .replaceAll("{0}", pagedObject.getName())
                .asSkullOf(pagedObject)
                .build(pagedObject);
    }

    public static class Builder extends PagedMenuTemplateButtonImpl.AbstractBuilder<MenuAddPlayer.View, SuperiorPlayer> {

        @Override
        public PagedMenuTemplateButton<MenuAddPlayer.View, SuperiorPlayer> build() {
            return new PagedMenuTemplateButtonImpl<>(this, AddPlayerPagedObjectButton.class,
                    AddPlayerPagedObjectButton::new);
        }

    }

}
