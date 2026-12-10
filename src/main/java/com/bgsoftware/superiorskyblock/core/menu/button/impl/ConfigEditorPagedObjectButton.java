package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.config.CommentedConfiguration;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.PagedMenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractPagedMenuButton;
import com.bgsoftware.superiorskyblock.core.menu.button.PagedMenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialog;
import com.bgsoftware.superiorskyblock.core.menu.dialog.TextInputDialogs;
import com.bgsoftware.superiorskyblock.core.menu.impl.internal.MenuConfigEditor;
import com.bgsoftware.superiorskyblock.player.chat.PlayerChat;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ConfigEditorPagedObjectButton extends AbstractPagedMenuButton<MenuConfigEditor.View, ItemStack> {

    public static final String DIALOG_ERROR_INVALID_NUMBER = "invalid-number";

    private static final int VALUE_MAX_LENGTH = 1000;
    private static final int LIST_MIN_LINES = 20;

    // The texts of the config editor are in config.yml (text-input-dialogs.config-editor), {0} is the path edited.
    private static final TextInputDialog.Texts DEFAULT_VALUE_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fConfig Editor"),
            Collections.singletonList("&7New value of &e{0}&7."),
            "&fValue", "&a&lSave", "&c&lCancel",
            DIALOG_ERROR_INVALID_NUMBER, "&c{0} is not a valid number.");
    private static final TextInputDialog.Texts DEFAULT_LIST_DIALOG_TEXTS = TextInputDialog.Texts.of(
            Arrays.asList("&7&l\u00AB &a&lSkyHand &8&l\u00BB", "&fConfig Editor"),
            Collections.singletonList("&7Values of &e{0}&7, one per line."),
            "&fValues", "&a&lSave", "&c&lCancel",
            DIALOG_ERROR_INVALID_NUMBER, "&c{0} is not a valid number.");

    private ConfigEditorPagedObjectButton(MenuTemplateButton<MenuConfigEditor.View> templateButton, MenuConfigEditor.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<MenuConfigEditor.View> context) {
        MenuConfigEditor.View currentView = getView();
        SuperiorPlayer inventoryViewer = currentView.getInventoryViewer();
        Player player = inventoryViewer.asPlayer();

        if (player == null)
            return;

        try {
            String sectionPath = currentView.getPathSlots().get((currentView.getCurrentPage() - 1) * 36 +
                    context.getClickedSlot());

            if (sectionPath == null)
                return;

            String viewPath = currentView.getPath();
            String fullPath = viewPath.isEmpty() ? sectionPath : viewPath + "." + sectionPath;

            CommentedConfiguration config = Menus.MENU_CONFIG_EDITOR.getConfig();

            if (config.isConfigurationSection(fullPath)) {
                currentView.setPreviousMove(false);
                currentView.closeView();
                currentView.getMenu().createView(inventoryViewer, new MenuConfigEditor.Args(fullPath), currentView);
            } else if (config.isBoolean(fullPath)) {
                Menus.MENU_CONFIG_EDITOR.updateConfig(player, fullPath, !config.getBoolean(fullPath));
                currentView.refreshView();
            } else {
                currentView.closeView();

                TextInputDialogs.ask(player, () -> createValueDialog(currentView, config, player, fullPath),
                        () -> listenChatInput(currentView, config, player, fullPath));
            }
        } catch (Exception ignored) {
        }
    }

    private void listenChatInput(MenuConfigEditor.View currentView, CommentedConfiguration config, Player player,
                                 String fullPath) {
        PlayerChat.listen(player, message -> onPlayerChat(currentView, config, player, message, fullPath));

        player.sendMessage("" + ChatColor.YELLOW + ChatColor.BOLD + "SuperiorSkyblock" + ChatColor.GRAY + " Please enter a new value (-cancel to cancel):");

        if (config.isList(fullPath)) {
            player.sendMessage("" + ChatColor.YELLOW + ChatColor.BOLD + "SuperiorSkyblock" + ChatColor.GRAY + " If you enter a value that is already in the list, it will be removed.");
        }
    }

    /**
     * The value of a path is written in a dialog, with its current value in the field. The whole list is written
     * for a list, one value per line.
     */
    private TextInputDialog createValueDialog(MenuConfigEditor.View currentView, CommentedConfiguration config,
                                              Player player, String path) {
        boolean list = config.isList(path);
        String initial = list ? String.join("\n", config.getStringList(path)) : String.valueOf(config.get(path, ""));

        ConfigurationSection dialogsSection = plugin.getSettings().getTextInputDialogsSection();
        TextInputDialog.Texts texts = list ?
                TextInputDialog.Texts.parse(dialogsSection == null ? null :
                        dialogsSection.getConfigurationSection("config-editor.list"), DEFAULT_LIST_DIALOG_TEXTS) :
                TextInputDialog.Texts.parse(dialogsSection == null ? null :
                        dialogsSection.getConfigurationSection("config-editor.value"), DEFAULT_VALUE_DIALOG_TEXTS);
        texts = texts.format(path);
        TextInputDialog.Texts finalTexts = texts;

        TextInputDialog.Callback callback = new TextInputDialog.Callback() {

            @Override
            public String check(Player player, String text) {
                if (!list && (config.isInt(path) || config.isDouble(path)) && parseNumber(config, path, text) == null) {
                    player.sendMessage(ChatColor.RED + "Please specify a valid number");
                    return finalTexts.getError(DIALOG_ERROR_INVALID_NUMBER, text);
                }
                return null;
            }

            @Override
            public void onSubmit(Player player, String text) {
                if (list) {
                    List<String> values = new ArrayList<>();
                    for (String line : text.split("\r?\n")) {
                        if (!line.trim().isEmpty())
                            values.add(line);
                    }
                    Menus.MENU_CONFIG_EDITOR.updateConfig(player, path, values);
                } else {
                    Number number = parseNumber(config, path, text);
                    Menus.MENU_CONFIG_EDITOR.updateConfig(player, path, number != null ? number : text);
                }
                currentView.refreshView();
            }

            @Override
            public void onCancel(Player player) {
                currentView.refreshView();
            }

        };

        return list ?
                new TextInputDialog(texts, null, initial, Math.max(VALUE_MAX_LENGTH, initial.length() + 1000),
                        Math.max(LIST_MIN_LINES, initial.split("\n", -1).length + 5), callback) :
                new TextInputDialog(texts, null, initial, Math.max(VALUE_MAX_LENGTH, initial.length()), callback);
    }

    /**
     * The number the text is for an integer or a decimal value, null when it is not one. Any text for other values.
     */
    @Nullable
    private static Number parseNumber(CommentedConfiguration config, String path, String text) {
        try {
            if (config.isInt(path))
                return Integer.valueOf(text.trim());
            if (config.isDouble(path))
                return Double.valueOf(text.trim());
        } catch (IllegalArgumentException ex) {
            return null;
        }
        return null;
    }

    @Override
    public ItemStack modifyViewItem(ItemBuilder itemBuilder) {
        return pagedObject;
    }

    private boolean onPlayerChat(MenuView<?, ?> lastView, CommentedConfiguration config, Player player, Object message, String path) {
        if (!message.toString().equalsIgnoreCase("-cancel")) {
            if (config.isList(path)) {
                List<String> list = config.getStringList(path);

                if (list.contains(message.toString())) {
                    list.remove(message.toString());
                    player.sendMessage("" + ChatColor.YELLOW + ChatColor.BOLD + "SuperiorSkyblock" + ChatColor.GRAY + " Removed the value " + message + " from " + path);
                } else {
                    list.add(message.toString());
                    player.sendMessage("" + ChatColor.YELLOW + ChatColor.BOLD + "SuperiorSkyblock" + ChatColor.GRAY + " Added the value " + message + " to " + path);
                }

                config.set(path, list);
            } else {
                boolean valid = true;
                if (config.isInt(path)) {
                    try {
                        message = Integer.valueOf(message.toString());
                    } catch (IllegalArgumentException ex) {
                        player.sendMessage(ChatColor.RED + "Please specify a valid number");
                        valid = false;
                    }
                } else if (config.isDouble(path)) {
                    try {
                        message = Double.valueOf(message.toString());
                    } catch (IllegalArgumentException ex) {
                        player.sendMessage(ChatColor.RED + "Please specify a valid number");
                        valid = false;
                    }
                }

                if (valid) {
                    config.set(path, message);
                    Menus.MENU_CONFIG_EDITOR.updateConfig(player, path, message);
                }
            }
        }

        PlayerChat.remove(player);

        lastView.refreshView();

        return true;
    }

    public static class Builder extends PagedMenuTemplateButtonImpl.AbstractBuilder<MenuConfigEditor.View, ItemStack> {

        @Override
        public PagedMenuTemplateButton<MenuConfigEditor.View, ItemStack> build() {
            return new PagedMenuTemplateButtonImpl<>(this, ConfigEditorPagedObjectButton.class,
                    ConfigEditorPagedObjectButton::new);
        }

    }

}
