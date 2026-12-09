package com.bgsoftware.superiorskyblock.island.role;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.handlers.RolesManager;
import com.bgsoftware.superiorskyblock.api.island.PlayerRole;
import com.bgsoftware.superiorskyblock.core.Manager;
import com.bgsoftware.superiorskyblock.core.errors.ManagerLoadException;
import com.bgsoftware.superiorskyblock.island.role.container.RolesContainer;
import com.google.common.base.Preconditions;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;

public class RolesManagerImpl extends Manager implements RolesManager {

    // Weights of the special roles: guest < coop < friend < first role of the ladder (weight 0).
    private static final int GUEST_ROLE_INDEX = -3;
    private static final int COOP_ROLE_INDEX = -2;
    private static final int FRIEND_ROLE_INDEX = -1;
    // Ids of the special roles. Islands store role permissions by id, so the ids of guest and coop
    // must stay the ones they had before the friend role existed.
    private static final int GUEST_ROLE_ID = -2;
    private static final int COOP_ROLE_ID = -1;
    private static final int FRIEND_ROLE_ID = -3;
    private final RolesContainer rolesContainer;
    private int lastRole = Integer.MIN_VALUE;

    public RolesManagerImpl(SuperiorSkyblockPlugin plugin, RolesContainer rolesContainer) {
        super(plugin);
        this.rolesContainer = rolesContainer;
    }

    @Override
    public void loadData() throws ManagerLoadException {
        this.rolesContainer.clearRoles();

        ConfigurationSection rolesSection = plugin.getSettings().getIslandRoles().getSection();

        ConfigurationSection guestSection = rolesSection.getConfigurationSection("guest");

        if (guestSection == null)
            throw new ManagerLoadException("Missing \"guest\" section for island roles", ManagerLoadException.ErrorLevel.SERVER_SHUTDOWN);

        ConfigurationSection coopSection = rolesSection.getConfigurationSection("coop");

        if (coopSection == null)
            throw new ManagerLoadException("Missing \"coop\" section for island roles", ManagerLoadException.ErrorLevel.SERVER_SHUTDOWN);

        SPlayerRole guestsRole = loadSpecialRole(guestSection, null, GUEST_ROLE_INDEX, GUEST_ROLE_ID, null);
        SPlayerRole coopRole = loadSpecialRole(coopSection, null, COOP_ROLE_INDEX, COOP_ROLE_ID, guestsRole);
        // The friend role is optional in the config.
        SPlayerRole friendRole = loadSpecialRole(rolesSection.getConfigurationSection("friend"), "Friend",
                FRIEND_ROLE_INDEX, FRIEND_ROLE_ID, coopRole);

        ConfigurationSection laddersSection = rolesSection.getConfigurationSection("ladder");

        if (laddersSection == null)
            throw new ManagerLoadException("Missing \"ladder\" section for island roles", ManagerLoadException.ErrorLevel.SERVER_SHUTDOWN);

        List<ConfigurationSection> rolesByWeight = new LinkedList<>();
        for (String roleSectionName : laddersSection.getKeys(false))
            rolesByWeight.add(laddersSection.getConfigurationSection(roleSectionName));
        rolesByWeight.sort(Comparator.comparingInt(o -> o.getInt("weight", -1)));

        SPlayerRole previousRole = friendRole;
        for (ConfigurationSection roleSection : rolesByWeight)
            previousRole = loadRole(roleSection, previousRole.getWeight() + 1, previousRole);

        SPlayerRole.refreshRoles();
    }

    @Override
    @Nullable
    public PlayerRole getPlayerRole(int index) {
        return this.rolesContainer.getPlayerRole(index);
    }

    @Override
    @Nullable
    public PlayerRole getPlayerRoleFromId(int id) {
        return this.rolesContainer.getPlayerRoleFromId(id);
    }

    @Override
    public PlayerRole getPlayerRole(String name) {
        Preconditions.checkNotNull(name, "name parameter cannot be null.");
        return this.rolesContainer.getPlayerRole(name);
    }

    @Override
    public PlayerRole getDefaultRole() {
        return getPlayerRole(0);
    }

    @Override
    public PlayerRole getLastRole() {
        return getPlayerRole(lastRole);
    }

    @Override
    public PlayerRole getGuestRole() {
        return getPlayerRole(GUEST_ROLE_INDEX);
    }

    @Override
    public PlayerRole getCoopRole() {
        return getPlayerRole(COOP_ROLE_INDEX);
    }

    @Override
    public PlayerRole getFriendRole() {
        return getPlayerRole(FRIEND_ROLE_INDEX);
    }

    @Override
    public List<PlayerRole> getRoles() {
        return this.rolesContainer.getRoles();
    }

    private SPlayerRole loadSpecialRole(@Nullable ConfigurationSection section, @Nullable String defaultName,
                                        int weight, int defaultId, SPlayerRole previousRole) {
        // Special roles have fixed weights, a configured weight is ignored.
        int id = section == null ? defaultId : section.getInt("id", defaultId);
        String name = section == null ? defaultName : section.getString("name", defaultName);
        String displayName = section == null ? null : section.getString("display-name");
        List<String> permissions = section == null ? Collections.emptyList() : section.getStringList("permissions");

        SPlayerRole playerRole = new SPlayerRole(name, displayName, id, weight, permissions, previousRole);

        this.rolesContainer.addPlayerRole(playerRole);

        if (weight > lastRole)
            lastRole = weight;

        return playerRole;
    }

    private SPlayerRole loadRole(ConfigurationSection section, int expectedWeight, SPlayerRole previousRole) throws ManagerLoadException {
        int weight = section.getInt("weight", expectedWeight);

        if (weight != expectedWeight)
            throw new ManagerLoadException("The role \"" + section.getName() + "\" has an unexpected weight: " +
                    weight + ", expected: " + expectedWeight, ManagerLoadException.ErrorLevel.SERVER_SHUTDOWN);

        int id = section.getInt("id", weight);
        String name = section.getString("name");
        String displayName = section.getString("display-name");

        SPlayerRole playerRole = new SPlayerRole(name, displayName, id, weight, section.getStringList("permissions"), previousRole);

        this.rolesContainer.addPlayerRole(playerRole);

        if (weight > lastRole)
            lastRole = weight;

        return playerRole;
    }

}
