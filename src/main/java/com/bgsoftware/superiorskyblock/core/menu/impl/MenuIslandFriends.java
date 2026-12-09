package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.Menu;
import com.bgsoftware.superiorskyblock.api.menu.layout.MenuLayout;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.menu.AbstractPagedMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.MenuSlotsMap;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.FriendsPagedObjectButton;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.IslandPlayersButton;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.OpenAddPlayerButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractPagedMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IIslandMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import org.bukkit.configuration.file.YamlConfiguration;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class MenuIslandFriends extends AbstractPagedMenu<MenuIslandFriends.View, IslandViewArgs, SuperiorPlayer> {

    private final String dateFormat;
    private final String lastSeenOnline;
    private final String lastSeenToday;
    private final String lastSeenOneDay;
    private final String lastSeenDays;
    private final String addedByConsole;
    private final String permissionsNone;
    private final String permissionsOne;
    private final String permissionsMany;

    private MenuIslandFriends(MenuParseResult<View> parseResult, YamlConfiguration cfg) {
        super(MenuIdentifiers.MENU_ISLAND_FRIENDS, parseResult, false);
        this.dateFormat = cfg.getString("date-format", "dd/MM/yyyy");
        this.lastSeenOnline = Formatters.COLOR_FORMATTER.format(cfg.getString("last-seen.online", "&aOnline"));
        this.lastSeenToday = Formatters.COLOR_FORMATTER.format(cfg.getString("last-seen.today", "&7Seen today"));
        this.lastSeenOneDay = Formatters.COLOR_FORMATTER.format(cfg.getString("last-seen.one-day", "&7Seen yesterday"));
        this.lastSeenDays = Formatters.COLOR_FORMATTER.format(cfg.getString("last-seen.days", "&7Seen {0} days ago"));
        this.addedByConsole = Formatters.COLOR_FORMATTER.format(cfg.getString("added-by-console", "the server"));
        this.permissionsNone = Formatters.COLOR_FORMATTER.format(cfg.getString("custom-permissions.none", "&7No individual permission"));
        this.permissionsOne = Formatters.COLOR_FORMATTER.format(cfg.getString("custom-permissions.one", "&71 individual permission"));
        this.permissionsMany = Formatters.COLOR_FORMATTER.format(cfg.getString("custom-permissions.many", "&7{0} individual permissions"));
    }

    @Override
    protected View createViewInternal(SuperiorPlayer superiorPlayer, IslandViewArgs args,
                                      @Nullable MenuView<?, ?> previousMenuView) {
        return new View(superiorPlayer, previousMenuView, this, args);
    }

    public void refreshViews(Island island) {
        refreshViews(view -> view.island.equals(island));
    }

    public String formatDate(long time) {
        return new SimpleDateFormat(this.dateFormat).format(new Date(time));
    }

    public String formatAddedBy(@Nullable SuperiorPlayer addedBy) {
        return addedBy == null ? this.addedByConsole : addedBy.getName();
    }

    public String formatLastSeen(SuperiorPlayer superiorPlayer) {
        if (superiorPlayer.isShownAsOnline())
            return this.lastSeenOnline;

        long days = (System.currentTimeMillis() / 1000 - superiorPlayer.getLastTimeStatus()) / 86400;

        if (days <= 0)
            return this.lastSeenToday;

        return days == 1 ? this.lastSeenOneDay : this.lastSeenDays.replace("{0}", String.valueOf(days));
    }

    public String formatCustomPermissions(int count) {
        return count <= 0 ? this.permissionsNone : count == 1 ? this.permissionsOne :
                this.permissionsMany.replace("{0}", String.valueOf(count));
    }

    @Nullable
    public static MenuIslandFriends createInstance() {
        MenuParseResult<View> menuParseResult = MenuParserImpl.getInstance().loadMenu("friends.yml",
                null, new FriendsPagedObjectButton.Builder());

        if (menuParseResult == null)
            return null;

        MenuSlotsMap menuSlotsMap = menuParseResult.getPatternSlots();
        YamlConfiguration cfg = menuParseResult.getConfig();
        MenuLayout.Builder<View> patternBuilder = menuParseResult.getLayoutBuilder();

        patternBuilder.mapButtons(MenuParserImpl.getInstance().parseButtonSlots(cfg, "add-player", menuSlotsMap),
                new OpenAddPlayerButton.Builder<>());

        return new MenuIslandFriends(menuParseResult, cfg);
    }

    public static class View extends AbstractPagedMenuView<MenuIslandFriends.View, IslandViewArgs, SuperiorPlayer> implements IIslandMenuView {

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
            return island.getFriends();
        }

        @Override
        public void updateTitleArgs() {
            if (this.cachedTitleArgs == null) {
                this.cachedTitleArgs = new Object[2];
            }
            this.cachedTitleArgs[0] = String.valueOf(this.island.getFriends().size());
            this.cachedTitleArgs[1] = IslandPlayersButton.formatLimit(this.island.getFriendsLimit());
        }

    }

}
