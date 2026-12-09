package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.PermissionNode;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.PagedMenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractPagedMenuButton;
import com.bgsoftware.superiorskyblock.core.menu.button.PagedMenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuAccessManage;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuIslandFriends;
import org.bukkit.inventory.ItemStack;

public class FriendsPagedObjectButton extends AbstractPagedMenuButton<MenuIslandFriends.View, SuperiorPlayer> {

    private FriendsPagedObjectButton(MenuTemplateButton<MenuIslandFriends.View> templateButton, MenuIslandFriends.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuIslandFriends.View> context) {
        MenuAccessManage.open(menuView.getInventoryViewer(), menuView.getIsland(), pagedObject, menuView);
    }

    @Override
    public ItemStack modifyViewItem(ItemBuilder itemBuilder) {
        MenuIslandFriends menu = (MenuIslandFriends) menuView.getMenu();
        Island island = menuView.getIsland();

        PermissionNode permissionNode = island.getPlayerPermissions().get(pagedObject);
        int customPermissions = permissionNode == null ? 0 : permissionNode.getCustomPermissions().size();

        return itemBuilder
                .replaceAll("{0}", pagedObject.getName())
                .replaceAll("{1}", menu.formatAddedBy(island.getFriendAddedBy(pagedObject)))
                .replaceAll("{2}", menu.formatDate(island.getFriendTime(pagedObject)))
                .replaceAll("{3}", menu.formatLastSeen(pagedObject))
                .replaceAll("{4}", menu.formatCustomPermissions(customPermissions))
                .asSkullOf(pagedObject)
                .build(pagedObject);
    }

    public static class Builder extends PagedMenuTemplateButtonImpl.AbstractBuilder<MenuIslandFriends.View, SuperiorPlayer> {

        @Override
        public PagedMenuTemplateButton<MenuIslandFriends.View, SuperiorPlayer> build() {
            return new PagedMenuTemplateButtonImpl<>(this, FriendsPagedObjectButton.class,
                    FriendsPagedObjectButton::new);
        }

    }

}
