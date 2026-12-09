package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.Menu;
import com.bgsoftware.superiorskyblock.api.menu.layout.MenuLayout;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.AbstractMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.MenuSlotsMap;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.ConfirmAccessButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IIslandMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IPlayerMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Confirmation of an access change: removing the access of a player from an island,
 * or leaving the access a player has on another island.
 */
public class MenuConfirmAccess extends AbstractMenu<MenuConfirmAccess.View, MenuConfirmAccess.Args> {

    private final ConfirmAccessButton.Action action;

    private MenuConfirmAccess(String identifier, MenuParseResult<View> parseResult, ConfirmAccessButton.Action action) {
        super(identifier, parseResult);
        this.action = action;
    }

    public ConfirmAccessButton.Action getAction() {
        return action;
    }

    @Override
    protected View createViewInternal(SuperiorPlayer superiorPlayer, Args args,
                                      @Nullable MenuView<?, ?> previousMenuView) {
        return new View(superiorPlayer, previousMenuView, this, args);
    }

    @Nullable
    public static MenuConfirmAccess createRemoveInstance() {
        return createInstance(MenuIdentifiers.MENU_CONFIRM_REMOVE_ACCESS, "confirm-remove-access.yml",
                ConfirmAccessButton.Action.REMOVE);
    }

    @Nullable
    public static MenuConfirmAccess createLeaveInstance() {
        return createInstance(MenuIdentifiers.MENU_CONFIRM_LEAVE_ACCESS, "confirm-leave-access.yml",
                ConfirmAccessButton.Action.LEAVE);
    }

    @Nullable
    private static MenuConfirmAccess createInstance(String identifier, String fileName, ConfirmAccessButton.Action action) {
        MenuParseResult<View> menuParseResult = MenuParserImpl.getInstance().loadMenu(fileName, null);

        if (menuParseResult == null) {
            return null;
        }

        MenuSlotsMap menuSlotsMap = menuParseResult.getPatternSlots();
        YamlConfiguration cfg = menuParseResult.getConfig();
        MenuLayout.Builder<View> patternBuilder = menuParseResult.getLayoutBuilder();

        patternBuilder.mapButtons(MenuParserImpl.getInstance().parseButtonSlots(cfg, "confirm", menuSlotsMap),
                new ConfirmAccessButton.Builder().setConfirm(true));
        patternBuilder.mapButtons(MenuParserImpl.getInstance().parseButtonSlots(cfg, "cancel", menuSlotsMap),
                new ConfirmAccessButton.Builder().setConfirm(false));

        return new MenuConfirmAccess(identifier, menuParseResult, action);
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
            this.cachedTitleArgs = new Object[]{this.targetPlayer.getName(), this.island.getOwner().getName()};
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
