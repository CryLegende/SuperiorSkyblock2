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
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuCustomAccess;
import com.bgsoftware.superiorskyblock.core.menu.view.MenuViewWrapper;
import com.bgsoftware.superiorskyblock.core.menu.view.args.EmptyViewArgs;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import com.bgsoftware.superiorskyblock.core.menu.view.impl.IslandMenuView;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.privilege.IslandPrivileges;
import com.bgsoftware.superiorskyblock.island.role.SPlayerRole;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public class IslandPlayersButton extends AbstractMenuViewButton<IslandMenuView> {

    private IslandPlayersButton(AbstractMenuTemplateButton<IslandMenuView> templateButton, IslandMenuView menuView) {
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

        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();

        int count;
        int limit;

        switch (getTemplate().action) {
            case MEMBERS:
                count = island.getIslandMembers(true).size();
                limit = island.getTeamLimit();
                break;
            case FRIENDS:
                count = island.getFriends().size();
                limit = island.getFriendsLimit();
                break;
            case COOPS:
                count = island.getCoopPlayers().size();
                limit = island.getCoopLimit();
                break;
            case CUSTOM_ACCESS:
                count = MenuCustomAccess.getCustomAccessPlayers(island).size();
                limit = -1;
                break;
            case BANNED_PLAYERS:
                count = island.getBannedPlayers().size();
                limit = -1;
                break;
            case MY_ACCESS:
                count = inventoryViewer.getFriendIslands().size() + inventoryViewer.getCoopIslands().size();
                limit = -1;
                break;
            default:
                count = 0;
                limit = -1;
                break;
        }

        return templateItem.getBuilder()
                .replaceAll("{0}", String.valueOf(count))
                .replaceAll("{1}", formatLimit(limit))
                .build(inventoryViewer);
    }

    @Override
    public void onButtonClick(ButtonClickContext<IslandMenuView> context) {
        Island island = menuView.getIsland();
        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();

        switch (getTemplate().action) {
            case MEMBERS:
                plugin.getMenus().openMembers(inventoryViewer, MenuViewWrapper.fromView(menuView), island);
                break;
            case FRIENDS:
                Menus.MENU_ISLAND_FRIENDS.createView(inventoryViewer, new IslandViewArgs(island), menuView);
                break;
            case COOPS:
                plugin.getMenus().openCoops(inventoryViewer, MenuViewWrapper.fromView(menuView), island);
                break;
            case CUSTOM_ACCESS:
                Menus.MENU_CUSTOM_ACCESS.createView(inventoryViewer, new IslandViewArgs(island), menuView);
                break;
            case BANNED_PLAYERS:
                plugin.getMenus().openIslandBannedPlayers(inventoryViewer, MenuViewWrapper.fromView(menuView), island);
                break;
            case ROLE_PERMISSIONS:
                if (!island.hasPermission(inventoryViewer, IslandPrivileges.SET_PERMISSION)) {
                    Message.NO_PERMISSION_CHECK_PERMISSION.send(inventoryViewer,
                            island.getRequiredPlayerRole(IslandPrivileges.SET_PERMISSION));
                    return;
                }
                plugin.getMenus().openPermissions(inventoryViewer, MenuViewWrapper.fromView(menuView), island,
                        SPlayerRole.guestRole());
                break;
            case MY_ACCESS:
                Menus.MENU_MY_ACCESS.createView(inventoryViewer, EmptyViewArgs.INSTANCE, menuView);
                break;
        }
    }

    public static String formatLimit(int limit) {
        return limit < 0 ? "\u221E" : String.valueOf(limit);
    }

    public enum Action {

        MEMBERS("members"),
        FRIENDS("friends"),
        COOPS("coops"),
        CUSTOM_ACCESS("custom-access"),
        BANNED_PLAYERS("banned-players"),
        ROLE_PERMISSIONS("role-permissions"),
        MY_ACCESS("my-access");

        private final String configKey;

        Action(String configKey) {
            this.configKey = configKey;
        }

        public String getConfigKey() {
            return configKey;
        }

    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<IslandMenuView> {

        private Action action;

        public Builder setAction(Action action) {
            this.action = action;
            return this;
        }

        @Override
        public MenuTemplateButton<IslandMenuView> build() {
            return new Template(this, action);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<IslandMenuView> {

        private final Action action;

        Template(AbstractBuilder<IslandMenuView> builder, Action action) {
            super(builder, IslandPlayersButton.class, IslandPlayersButton::new);
            this.action = Objects.requireNonNull(action, "action cannot be null");
        }

    }

}
