package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.island.IslandPrivilege;
import com.bgsoftware.superiorskyblock.api.island.PermissionNode;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.PagedMenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractPagedMenuButton;
import com.bgsoftware.superiorskyblock.core.menu.button.PagedMenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuAccessManage;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuCustomAccess;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class CustomAccessPagedObjectButton extends AbstractPagedMenuButton<MenuCustomAccess.View, SuperiorPlayer> {

    private CustomAccessPagedObjectButton(MenuTemplateButton<MenuCustomAccess.View> templateButton, MenuCustomAccess.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuCustomAccess.View> context) {
        MenuAccessManage.open(menuView.getInventoryViewer(), menuView.getIsland(), pagedObject, menuView);
    }

    @Override
    public ItemStack modifyViewItem(ItemBuilder itemBuilder) {
        MenuCustomAccess menu = (MenuCustomAccess) menuView.getMenu();

        PermissionNode permissionNode = menuView.getIsland().getPlayerPermissions().get(pagedObject);
        Map<IslandPrivilege, Boolean> customPermissions = permissionNode == null ? Collections.emptyMap() :
                permissionNode.getCustomPermissions();

        List<String> granted = new LinkedList<>();
        List<String> removed = new LinkedList<>();

        customPermissions.forEach((islandPrivilege, enabled) -> {
            String displayName = Menus.MENU_ISLAND_PRIVILEGES.getPrivilegeDisplayName(islandPrivilege);
            if (enabled) {
                granted.add(menu.getGrantedFormat().replace("{0}", displayName));
            } else {
                removed.add(menu.getRemovedFormat().replace("{0}", displayName));
            }
        });

        if (granted.isEmpty())
            granted.add(menu.getNoneFormat());
        if (removed.isEmpty())
            removed.add(menu.getNoneFormat());

        return itemBuilder
                .replaceAll("{0}", pagedObject.getName())
                .replaceLoreWithLines("{1}", granted)
                .replaceLoreWithLines("{2}", removed)
                .asSkullOf(pagedObject)
                .build(pagedObject);
    }

    public static class Builder extends PagedMenuTemplateButtonImpl.AbstractBuilder<MenuCustomAccess.View, SuperiorPlayer> {

        @Override
        public PagedMenuTemplateButton<MenuCustomAccess.View, SuperiorPlayer> build() {
            return new PagedMenuTemplateButtonImpl<>(this, CustomAccessPagedObjectButton.class,
                    CustomAccessPagedObjectButton::new);
        }

    }

}
