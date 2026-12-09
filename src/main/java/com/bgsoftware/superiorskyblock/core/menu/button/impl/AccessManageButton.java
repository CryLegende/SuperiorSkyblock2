package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuAccessManage;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuConfirmAccess;
import com.bgsoftware.superiorskyblock.core.menu.view.MenuViewWrapper;
import com.bgsoftware.superiorskyblock.island.IslandAccess;
import com.bgsoftware.superiorskyblock.island.privilege.IslandPrivileges;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public class AccessManageButton extends AbstractMenuViewButton<MenuAccessManage.View> {

    private AccessManageButton(AbstractMenuTemplateButton<MenuAccessManage.View> templateButton, MenuAccessManage.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template getTemplate() {
        return (Template) super.getTemplate();
    }

    @Override
    public ItemStack createViewItem() {
        TemplateItem templateItem = getButtonTemplateItem();

        if (templateItem == null)
            return null;

        // Actions the viewer cannot do are hidden.
        if (!isAvailable())
            return new ItemStack(Material.AIR);

        SuperiorPlayer targetPlayer = menuView.getSuperiorPlayer();

        if (getTemplate().action != Action.PLAYER)
            return templateItem.getBuilder().replaceAll("{0}", targetPlayer.getName()).build(targetPlayer);

        MenuAccessManage menu = (MenuAccessManage) menuView.getMenu();

        return templateItem.getBuilder()
                .replaceAll("{0}", targetPlayer.getName())
                .replaceAll("{1}", menu.getStatus(menuView.getIsland(), targetPlayer))
                .asSkullOf(targetPlayer)
                .build(targetPlayer);
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuAccessManage.View> context) {
        if (!isAvailable())
            return;

        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        SuperiorPlayer targetPlayer = menuView.getSuperiorPlayer();

        switch (getTemplate().action) {
            case PERMISSIONS:
                plugin.getMenus().openPermissions(inventoryViewer, MenuViewWrapper.fromView(menuView), island, targetPlayer);
                break;
            case MAKE_FRIEND:
                IslandAccess.handleAddFriend(inventoryViewer, island, targetPlayer);
                break;
            case REMOVE:
                Menus.MENU_CONFIRM_REMOVE_ACCESS.createView(inventoryViewer,
                        new MenuConfirmAccess.Args(island, targetPlayer), menuView);
                break;
            default:
                break;
        }
    }

    private boolean isAvailable() {
        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        SuperiorPlayer targetPlayer = menuView.getSuperiorPlayer();

        switch (getTemplate().action) {
            case PERMISSIONS:
                return plugin.getSettings().isEditPlayerPermissions() && !island.isMember(targetPlayer) &&
                        island.hasPermission(inventoryViewer, IslandPrivileges.SET_PERMISSION);
            case MAKE_FRIEND: {
                IslandAccess.Type accessType = IslandAccess.getType(island, targetPlayer);
                return (accessType == IslandAccess.Type.COOP || accessType == IslandAccess.Type.CUSTOM) &&
                        !island.isBanned(targetPlayer) && island.hasPermission(inventoryViewer, IslandPrivileges.ADD_FRIEND);
            }
            case REMOVE:
                switch (IslandAccess.getType(island, targetPlayer)) {
                    case FRIEND:
                        return island.hasPermission(inventoryViewer, IslandPrivileges.REMOVE_FRIEND);
                    case COOP:
                        return island.hasPermission(inventoryViewer, IslandPrivileges.UNCOOP_MEMBER);
                    case CUSTOM:
                        return island.hasPermission(inventoryViewer, IslandPrivileges.SET_PERMISSION);
                    default:
                        return false;
                }
            default:
                return true;
        }
    }

    public enum Action {

        PLAYER("player"),
        PERMISSIONS("player-permissions"),
        MAKE_FRIEND("make-friend"),
        REMOVE("remove");

        private final String configKey;

        Action(String configKey) {
            this.configKey = configKey;
        }

        public String getConfigKey() {
            return configKey;
        }

    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<MenuAccessManage.View> {

        private Action action;

        public Builder setAction(Action action) {
            this.action = action;
            return this;
        }

        @Override
        public MenuTemplateButton<MenuAccessManage.View> build() {
            return new Template(this, action);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<MenuAccessManage.View> {

        private final Action action;

        Template(AbstractBuilder<MenuAccessManage.View> builder, Action action) {
            super(builder, AccessManageButton.class, AccessManageButton::new);
            this.action = Objects.requireNonNull(action, "action cannot be null");
        }

    }

}
