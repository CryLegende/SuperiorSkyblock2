package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.IIslandMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;

public class OpenAddPlayerButton<V extends MenuView<V, ?>> extends AbstractMenuViewButton<V> {

    private OpenAddPlayerButton(AbstractMenuTemplateButton<V> templateButton, V menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<V> context) {
        if (!(menuView instanceof IIslandMenuView))
            return;

        Menus.MENU_ADD_PLAYER.createView(menuView.getInventoryViewer(),
                new IslandViewArgs(((IIslandMenuView) menuView).getIsland()), menuView);
    }

    public static class Builder<V extends MenuView<V, ?>> extends AbstractMenuTemplateButton.AbstractBuilder<V> {

        @Override
        public MenuTemplateButton<V> build() {
            return new MenuTemplateButtonImpl<>(this, OpenAddPlayerButton.class, OpenAddPlayerButton::new);
        }

    }

}
