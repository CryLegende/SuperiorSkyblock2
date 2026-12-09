package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.layout.MenuLayout;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.AbstractMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.MenuSlotsMap;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.IslandPlayersButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.args.EmptyViewArgs;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import com.bgsoftware.superiorskyblock.core.menu.view.impl.IslandMenuView;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import org.bukkit.configuration.file.YamlConfiguration;

public class MenuIslandPlayers extends AbstractMenu<IslandMenuView, IslandViewArgs> {

    private MenuIslandPlayers(MenuParseResult<IslandMenuView> parseResult) {
        super(MenuIdentifiers.MENU_ISLAND_PLAYERS, parseResult);
    }

    @Override
    protected IslandMenuView createViewInternal(SuperiorPlayer superiorPlayer, IslandViewArgs args,
                                                @Nullable MenuView<?, ?> previousMenuView) {
        return new IslandMenuView(superiorPlayer, previousMenuView, this, args);
    }

    public void refreshViews(Island island) {
        refreshViews(view -> view.getIsland().equals(island));
    }

    /**
     * Open the island players menu of the island of a player.
     * Players without an island that have accesses on other islands get the menu of these accesses.
     */
    public static void openFor(SuperiorPlayer superiorPlayer) {
        Island island = superiorPlayer.getIsland();
        MenuView<?, ?> previousMenuView = superiorPlayer.getOpenedView();

        if (island != null) {
            Menus.MENU_ISLAND_PLAYERS.createView(superiorPlayer, new IslandViewArgs(island), previousMenuView);
        } else if (!superiorPlayer.getFriendIslands().isEmpty() || !superiorPlayer.getCoopIslands().isEmpty()) {
            Menus.MENU_MY_ACCESS.createView(superiorPlayer, EmptyViewArgs.INSTANCE, previousMenuView);
        } else {
            Message.INVALID_ISLAND.send(superiorPlayer);
        }
    }

    @Nullable
    public static MenuIslandPlayers createInstance() {
        MenuParseResult<IslandMenuView> menuParseResult = MenuParserImpl.getInstance().loadMenu("island-players.yml",
                null);

        if (menuParseResult == null) {
            return null;
        }

        MenuSlotsMap menuSlotsMap = menuParseResult.getPatternSlots();
        YamlConfiguration cfg = menuParseResult.getConfig();
        MenuLayout.Builder<IslandMenuView> patternBuilder = menuParseResult.getLayoutBuilder();

        for (IslandPlayersButton.Action action : IslandPlayersButton.Action.values()) {
            patternBuilder.mapButtons(MenuParserImpl.getInstance().parseButtonSlots(cfg, action.getConfigKey(), menuSlotsMap),
                    new IslandPlayersButton.Builder().setAction(action));
        }

        return new MenuIslandPlayers(menuParseResult);
    }

}
