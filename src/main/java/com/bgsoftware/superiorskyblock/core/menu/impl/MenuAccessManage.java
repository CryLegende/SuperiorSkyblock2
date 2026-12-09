package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.Menu;
import com.bgsoftware.superiorskyblock.api.menu.layout.MenuLayout;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.menu.AbstractMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.MenuSlotsMap;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.AccessManageButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IIslandMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IPlayerMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import com.bgsoftware.superiorskyblock.island.IslandAccess;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.EnumMap;
import java.util.Map;

public class MenuAccessManage extends AbstractMenu<MenuAccessManage.View, MenuAccessManage.Args> {

    private final Map<IslandAccess.Type, String> statuses = new EnumMap<>(IslandAccess.Type.class);

    private MenuAccessManage(MenuParseResult<View> parseResult, YamlConfiguration cfg) {
        super(MenuIdentifiers.MENU_ACCESS_MANAGE, parseResult);
        statuses.put(IslandAccess.Type.FRIEND, Formatters.COLOR_FORMATTER.format(cfg.getString("status.friend", "&aFriend, added by {0} on {1}")));
        statuses.put(IslandAccess.Type.COOP, Formatters.COLOR_FORMATTER.format(cfg.getString("status.coop", "&eCoop until he logs out")));
        statuses.put(IslandAccess.Type.CUSTOM, Formatters.COLOR_FORMATTER.format(cfg.getString("status.custom", "&bIndividual permissions")));
        statuses.put(IslandAccess.Type.NONE, Formatters.COLOR_FORMATTER.format(cfg.getString("status.none", "&7No access")));
    }

    @Override
    protected View createViewInternal(SuperiorPlayer superiorPlayer, Args args,
                                      @Nullable MenuView<?, ?> previousMenuView) {
        return new View(superiorPlayer, previousMenuView, this, args);
    }

    public void refreshViews(Island island) {
        refreshViews(view -> view.island.equals(island));
    }

    public String getStatus(Island island, SuperiorPlayer superiorPlayer) {
        IslandAccess.Type accessType = IslandAccess.getType(island, superiorPlayer);
        String status = statuses.get(accessType);

        if (accessType == IslandAccess.Type.FRIEND) {
            status = status
                    .replace("{0}", Menus.MENU_ISLAND_FRIENDS.formatAddedBy(island.getFriendAddedBy(superiorPlayer)))
                    .replace("{1}", Menus.MENU_ISLAND_FRIENDS.formatDate(island.getFriendTime(superiorPlayer)));
        }

        return status;
    }

    public static void open(SuperiorPlayer superiorPlayer, Island island, SuperiorPlayer targetPlayer,
                            @Nullable MenuView<?, ?> previousMenuView) {
        Menus.MENU_ACCESS_MANAGE.createView(superiorPlayer, new Args(island, targetPlayer), previousMenuView);
    }

    @Nullable
    public static MenuAccessManage createInstance() {
        MenuParseResult<View> menuParseResult = MenuParserImpl.getInstance().loadMenu("access-manage.yml",
                null);

        if (menuParseResult == null) {
            return null;
        }

        MenuSlotsMap menuSlotsMap = menuParseResult.getPatternSlots();
        YamlConfiguration cfg = menuParseResult.getConfig();
        MenuLayout.Builder<View> patternBuilder = menuParseResult.getLayoutBuilder();

        for (AccessManageButton.Action action : AccessManageButton.Action.values()) {
            patternBuilder.mapButtons(MenuParserImpl.getInstance().parseButtonSlots(cfg, action.getConfigKey(), menuSlotsMap),
                    new AccessManageButton.Builder().setAction(action));
        }

        return new MenuAccessManage(menuParseResult, cfg);
    }

    public static class Args extends IslandViewArgs {

        private final SuperiorPlayer targetPlayer;

        public Args(Island island, SuperiorPlayer targetPlayer) {
            super(island);
            this.targetPlayer = targetPlayer;
        }

    }

    public static class View extends AbstractMenuView<View, Args> implements IIslandMenuView, IPlayerMenuView {

        private final Island island;
        private final SuperiorPlayer targetPlayer;

        View(SuperiorPlayer inventoryViewer, @Nullable MenuView<?, ?> previousMenuView,
             Menu<View, Args> menu, Args args) {
            super(inventoryViewer, previousMenuView, menu);
            this.island = args.getIsland();
            this.targetPlayer = args.targetPlayer;
            this.cachedTitleArgs = new Object[]{this.targetPlayer.getName()};
        }

        @Override
        public Island getIsland() {
            return island;
        }

        @Override
        public SuperiorPlayer getSuperiorPlayer() {
            return targetPlayer;
        }

    }

}
