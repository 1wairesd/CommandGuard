package com.wairesdindustries.commandguard.common.managers;

import com.wairesdindustries.commandguard.api.data.TabGroup;
import com.wairesdindustries.commandguard.api.manager.TabGroupManager;
import com.wairesdindustries.commandguard.common.CGCore;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.simpleyaml.configuration.file.YamlFile;

import java.util.*;

/**
 * Implements {@link TabGroupManager}. Handles priority-based tab group resolution
 * with inheritance ({@code extends}) and per-server filtering ({@code servers}).
 */
public class TabGroupManagerImpl implements TabGroupManager {

    private final CGCore core;

    // ---- state reloaded on every load() call ----
    private List<TabGroup> tabGroups = new ArrayList<>();
    private Map<String, TabGroup> tabGroupsMap = new HashMap<>();
    private List<String> allGroupPermissions = new ArrayList<>(); // cached

    public TabGroupManagerImpl(CGCore core) {
        this.core = core;
    }

    /**
     * Loads / reloads tab group state from the given config.
     *
     * @param config the loaded YAML config
     */
    public void load(YamlFile config) {
        tabGroups = new ArrayList<>();
        tabGroupsMap = new HashMap<>();

        if (!config.contains("tab")) return;

        for (String key : config.getConfigurationSection("tab").getKeys(false)) {
            String path = "tab." + key;
            List<String> cmds = config.getStringList(path + ".commands");
            int priority = config.getInt(path + ".priority", 0);
            String extendsName = config.getString(path + ".extends");
            List<String> servers = config.getStringList(path + ".servers");

            TabGroup group = new TabGroup(key, priority, cmds, extendsName, servers);
            tabGroups.add(group);
            tabGroupsMap.put(key, group);
        }

        // rebuild permissions cache
        allGroupPermissions = new ArrayList<>(tabGroups.size());
        for (TabGroup g : tabGroups) {
            allGroupPermissions.add(g.getPermission());
        }
    }

    @Override
    @NotNull
    public List<String> getTabCommands(@NotNull List<String> permissions) {
        return getTabCommands(permissions, null);
    }

    @Override
    @NotNull
    public List<String> getTabCommands(@NotNull List<String> permissions, @Nullable String serverName) {
        Set<String> permSet = new HashSet<>(permissions);

        List<TabGroup> matched = new ArrayList<>();
        TabGroup defaultGroup = null;
        int highestPriority = -1;

        for (TabGroup group : tabGroups) {
            if (group.getName().equals("default")) {
                defaultGroup = group;
                continue;
            }
            if (!permSet.contains(group.getPermission())) continue;
            if (serverName != null && !group.appliesToServer(serverName)) continue;

            if (group.getPriority() > highestPriority) {
                highestPriority = group.getPriority();
                matched.clear();
                matched.add(group);
            } else if (group.getPriority() == highestPriority) {
                matched.add(group);
            }
        }

        if (!matched.isEmpty()) {
            Set<String> resultSet = new LinkedHashSet<>();
            for (TabGroup g : matched) {
                resultSet.addAll(g.getCommands());
                if (g.getExtendsGroup() != null) {
                    collectExtends(g.getExtendsGroup(), resultSet, 0);
                }
            }
            return new ArrayList<>(resultSet);
        }

        return defaultGroup != null ? defaultGroup.getCommands() : new ArrayList<>();
    }

    @Override
    @NotNull
    public List<String> getActiveGroupNames(@NotNull List<String> permissions, @Nullable String serverName) {
        Set<String> permSet = new HashSet<>(permissions);
        List<String> names = new ArrayList<>();
        int highestPriority = -1;

        for (TabGroup group : tabGroups) {
            if (group.getName().equals("default")) continue;
            if (!permSet.contains(group.getPermission())) continue;
            if (serverName != null && !group.appliesToServer(serverName)) continue;

            if (group.getPriority() > highestPriority) {
                highestPriority = group.getPriority();
                names.clear();
                names.add(group.getName());
            } else if (group.getPriority() == highestPriority) {
                names.add(group.getName());
            }
        }

        if (names.isEmpty()) names.add("default");
        return names;
    }

    @Override
    @NotNull
    public List<String> getAllGroupPermissions() {
        return allGroupPermissions;
    }

    @Override
    public void reload() {
        load(core.getConfig());
    }

    // -------------------------------------------------------------------------

    private void collectExtends(String name, Set<String> resultSet, int depth) {
        if (depth >= 30) return; // guard against infinite inheritance cycles
        TabGroup group = tabGroupsMap.get(name);
        if (group == null) return;
        resultSet.addAll(group.getCommands());
        if (group.getExtendsGroup() != null) {
            collectExtends(group.getExtendsGroup(), resultSet, depth + 1);
        }
    }
}
