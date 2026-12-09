package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.Menu;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.menu.AbstractPagedMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.MyAccessPagedObjectButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractPagedMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.args.EmptyViewArgs;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

public class MenuMyAccess extends AbstractPagedMenu<MenuMyAccess.View, EmptyViewArgs, Island> {

    private final String friendStatus;
    private final String coopStatus;

    private MenuMyAccess(MenuParseResult<View> parseResult, YamlConfiguration cfg) {
        super(MenuIdentifiers.MENU_MY_ACCESS, parseResult, false);
        this.friendStatus = Formatters.COLOR_FORMATTER.format(cfg.getString("status.friend", "&aFriend"));
        this.coopStatus = Formatters.COLOR_FORMATTER.format(cfg.getString("status.coop", "&eCoop until you log out"));
    }

    @Override
    protected View createViewInternal(SuperiorPlayer superiorPlayer, EmptyViewArgs args,
                                      @Nullable MenuView<?, ?> previousMenuView) {
        return new View(superiorPlayer, previousMenuView, this, args);
    }

    public String getStatus(Island island, SuperiorPlayer superiorPlayer) {
        return island.isFriend(superiorPlayer) ? this.friendStatus : this.coopStatus;
    }

    @Nullable
    public static MenuMyAccess createInstance() {
        MenuParseResult<View> menuParseResult = MenuParserImpl.getInstance().loadMenu("my-access.yml",
                null, new MyAccessPagedObjectButton.Builder());
        return menuParseResult == null ? null : new MenuMyAccess(menuParseResult, menuParseResult.getConfig());
    }

    public static class View extends AbstractPagedMenuView<MenuMyAccess.View, EmptyViewArgs, Island> {

        View(SuperiorPlayer inventoryViewer, @Nullable MenuView<?, ?> previousMenuView,
             Menu<View, EmptyViewArgs> menu, EmptyViewArgs args) {
            super(inventoryViewer, previousMenuView, menu);
        }

        @Override
        protected List<Island> requestObjects() {
            // Islands where the player is a friend first, then the ones where he is a temporary coop.
            List<Island> islands = new ArrayList<>(getInventoryViewer().getFriendIslands());
            islands.addAll(getInventoryViewer().getCoopIslands());
            return islands;
        }

        @Override
        public void updateTitleArgs() {
            if (this.cachedTitleArgs == null) {
                this.cachedTitleArgs = new Object[1];
            }
            this.cachedTitleArgs[0] = String.valueOf(getInventoryViewer().getFriendIslands().size() +
                    getInventoryViewer().getCoopIslands().size());
        }

    }

}
