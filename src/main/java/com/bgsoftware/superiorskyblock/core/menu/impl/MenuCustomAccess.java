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
import com.bgsoftware.superiorskyblock.core.menu.button.impl.CustomAccessPagedObjectButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractPagedMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IIslandMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import com.bgsoftware.superiorskyblock.island.IslandAccess;
import com.bgsoftware.superiorskyblock.island.top.SortingComparators;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

public class MenuCustomAccess extends AbstractPagedMenu<MenuCustomAccess.View, IslandViewArgs, SuperiorPlayer> {

    private final String grantedFormat;
    private final String removedFormat;
    private final String noneFormat;

    private MenuCustomAccess(MenuParseResult<View> parseResult, YamlConfiguration cfg) {
        super(MenuIdentifiers.MENU_CUSTOM_ACCESS, parseResult, false);
        this.grantedFormat = Formatters.COLOR_FORMATTER.format(cfg.getString("granted-format", "&a+ &7{0}"));
        this.removedFormat = Formatters.COLOR_FORMATTER.format(cfg.getString("removed-format", "&c- &7{0}"));
        this.noneFormat = Formatters.COLOR_FORMATTER.format(cfg.getString("none-format", "&7None"));
    }

    @Override
    protected View createViewInternal(SuperiorPlayer superiorPlayer, IslandViewArgs args,
                                      @Nullable MenuView<?, ?> previousMenuView) {
        return new View(superiorPlayer, previousMenuView, this, args);
    }

    public void refreshViews(Island island) {
        refreshViews(view -> view.island.equals(island));
    }

    public String getGrantedFormat() {
        return grantedFormat;
    }

    public String getRemovedFormat() {
        return removedFormat;
    }

    public String getNoneFormat() {
        return noneFormat;
    }

    /**
     * Players with individual permissions on the island that are neither members, friends nor coops.
     */
    public static List<SuperiorPlayer> getCustomAccessPlayers(Island island) {
        List<SuperiorPlayer> players = new ArrayList<>();

        for (SuperiorPlayer superiorPlayer : island.getPlayerPermissions().keySet()) {
            if (!island.isMember(superiorPlayer) && !island.isCoop(superiorPlayer) &&
                    IslandAccess.hasCustomAccess(island, superiorPlayer))
                players.add(superiorPlayer);
        }

        players.sort(SortingComparators.PLAYER_NAMES_COMPARATOR);

        return players;
    }

    @Nullable
    public static MenuCustomAccess createInstance() {
        MenuParseResult<View> menuParseResult = MenuParserImpl.getInstance().loadMenu("custom-access.yml",
                null, new CustomAccessPagedObjectButton.Builder());
        return menuParseResult == null ? null : new MenuCustomAccess(menuParseResult, menuParseResult.getConfig());
    }

    public static class View extends AbstractPagedMenuView<MenuCustomAccess.View, IslandViewArgs, SuperiorPlayer> implements IIslandMenuView {

        private final Island island;

        View(SuperiorPlayer inventoryViewer, @Nullable MenuView<?, ?> previousMenuView,
             Menu<View, IslandViewArgs> menu, IslandViewArgs args) {
            super(inventoryViewer, previousMenuView, menu);
            this.island = args.getIsland();
        }

        @Override
        public Island getIsland() {
            return this.island;
        }

        @Override
        protected List<SuperiorPlayer> requestObjects() {
            return getCustomAccessPlayers(island);
        }

        @Override
        public void updateTitleArgs() {
            if (this.cachedTitleArgs == null) {
                this.cachedTitleArgs = new Object[1];
            }
            this.cachedTitleArgs[0] = String.valueOf(getCustomAccessPlayers(island).size());
        }

    }

}
