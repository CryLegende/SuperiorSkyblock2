package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.Menu;
import com.bgsoftware.superiorskyblock.api.menu.layout.MenuLayout;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.SequentialListBuilder;
import com.bgsoftware.superiorskyblock.core.menu.AbstractPagedMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.MenuSlotsMap;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.AddPlayerChatInputButton;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.AddPlayerPagedObjectButton;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractPagedMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IIslandMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public class MenuAddPlayer extends AbstractPagedMenu<MenuAddPlayer.View, IslandViewArgs, SuperiorPlayer> {

    public static final String DIALOG_ERROR_UNKNOWN_PLAYER = "unknown-player";
    public static final String DIALOG_ERROR_EMPTY = "empty";

    private static final TextInputDialog.Texts DEFAULT_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fAdd a Friend"),
            Collections.singletonList("&7Write the name of the player, he keeps his access even when offline."),
            "&fPlayer name",
            "&a&lAdd as a Friend",
            "&c&lCancel",
            DIALOG_ERROR_UNKNOWN_PLAYER, "&cNo player is called &e{0}&c.",
            DIALOG_ERROR_EMPTY, "&cWrite the name of a player.");

    private final Set<String> cancelWords;
    private final long chatInputTimeoutTicks;
    private final TextInputDialog.Texts dialogTexts;

    private MenuAddPlayer(MenuParseResult<View> parseResult, YamlConfiguration cfg) {
        super(MenuIdentifiers.MENU_ADD_PLAYER, parseResult, false);
        List<String> cancelWords = cfg.isList("chat-input-cancel-words") ?
                cfg.getStringList("chat-input-cancel-words") : Collections.singletonList("cancel");
        this.cancelWords = cancelWords.stream()
                .map(cancelWord -> cancelWord.toLowerCase(Locale.ENGLISH))
                .collect(Collectors.toSet());
        this.chatInputTimeoutTicks = Math.max(1, cfg.getInt("chat-input-timeout", 60)) * 20L;
        this.dialogTexts = TextInputDialog.Texts.parse(getDialogSection(cfg), DEFAULT_DIALOG_TEXTS);
    }

    @Override
    protected View createViewInternal(SuperiorPlayer superiorPlayer, IslandViewArgs args,
                                      @Nullable MenuView<?, ?> previousMenuView) {
        return new View(superiorPlayer, previousMenuView, this, args);
    }

    public void refreshViews(Island island) {
        refreshViews(view -> view.island.equals(island));
    }

    public boolean isCancelWord(String message) {
        return this.cancelWords.contains(message.trim().toLowerCase(Locale.ENGLISH));
    }

    public long getChatInputTimeoutTicks() {
        return chatInputTimeoutTicks;
    }

    public TextInputDialog.Texts getDialogTexts() {
        return dialogTexts;
    }

    /**
     * The dialog section of the chat-input item, where the texts of the name dialog are.
     */
    @Nullable
    private static ConfigurationSection getDialogSection(YamlConfiguration cfg) {
        for (char itemChar : cfg.getString("chat-input", "").toCharArray()) {
            ConfigurationSection dialogSection = cfg.getConfigurationSection("items." + itemChar + ".dialog");
            if (dialogSection != null)
                return dialogSection;
        }
        return null;
    }

    @Nullable
    public static MenuAddPlayer createInstance() {
        MenuParseResult<View> menuParseResult = MenuParserImpl.getInstance().loadMenu("add-player.yml",
                null, new AddPlayerPagedObjectButton.Builder());

        if (menuParseResult == null)
            return null;

        MenuSlotsMap menuSlotsMap = menuParseResult.getPatternSlots();
        YamlConfiguration cfg = menuParseResult.getConfig();
        MenuLayout.Builder<View> patternBuilder = menuParseResult.getLayoutBuilder();

        patternBuilder.mapButtons(MenuParserImpl.getInstance().parseButtonSlots(cfg, "chat-input", menuSlotsMap),
                new AddPlayerChatInputButton.Builder());

        return new MenuAddPlayer(menuParseResult, cfg);
    }

    public static class View extends AbstractPagedMenuView<MenuAddPlayer.View, IslandViewArgs, SuperiorPlayer> implements IIslandMenuView {

        private final Island island;

        View(SuperiorPlayer inventoryViewer, @Nullable MenuView<?, ?> previousMenuView,
             Menu<View, IslandViewArgs> menu, IslandViewArgs args) {
            super(inventoryViewer, previousMenuView, menu);
            this.island = args.getIsland();
            this.cachedTitleArgs = new Object[]{this.island.getOwner().getName()};
        }

        @Override
        public Island getIsland() {
            return this.island;
        }

        @Override
        protected List<SuperiorPlayer> requestObjects() {
            boolean hideVanished = SuperiorSkyblockPlugin.getPlugin().getSettings().isTabCompleteHideVanished();
            // Players standing on the island that have no access yet.
            return new SequentialListBuilder<SuperiorPlayer>()
                    .filter(superiorPlayer -> (!hideVanished || superiorPlayer.isShownAsOnline()) &&
                            !island.isMember(superiorPlayer) && !island.isCoop(superiorPlayer) &&
                            !island.isBanned(superiorPlayer))
                    .build(island.getAllPlayersInside());
        }

    }

}
