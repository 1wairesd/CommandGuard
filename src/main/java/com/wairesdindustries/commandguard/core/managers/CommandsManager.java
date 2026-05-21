package com.wairesdindustries.commandguard.core.managers;

import com.wairesdindustries.commandguard.core.model.ConfigStructure;
import com.wairesdindustries.commandguard.core.model.CustomCommandGroup;
import com.wairesdindustries.commandguard.core.model.TabCommandList;
import com.wairesdindustries.commandguard.core.model.internal.UseCommandResult;
import org.simpleyaml.configuration.file.YamlFile;

import java.util.*;

public class CommandsManager {

    private ConfigStructure configStructure;

    private Map<String, TabCommandList> tabCommandsMap;
    private Map<String, List<String>> customCommandActionsMap;
    private List<String> lowercaseCommandsCache;

    public CommandsManager(YamlFile config) {
        load(config);
    }

    public void load(YamlFile config) {
        List<String> commands = config.getStringList("commands");
        List<String> blockedCommandDefaultActions = config.getStringList("blocked_command_default_actions");

        List<TabCommandList> tabCommands = new ArrayList<>();
        tabCommandsMap = new HashMap<>(); // Инициализируем кэш таб-комплитов

        for (String key : config.getConfigurationSection("tab").getKeys(false)) {
            String path = "tab." + key;
            List<String> tab = config.getStringList(path + ".commands");
            int priority = config.getInt(path + ".priority");
            String extendTabName = config.getString(path + ".extends");
            List<String> servers = config.getStringList(path + ".servers"); // empty list if not set

            TabCommandList tcl = new TabCommandList(key, priority, tab, extendTabName, servers);
            tabCommands.add(tcl);
            tabCommandsMap.put(key, tcl);
        }

        boolean useCommandsAsWhitelist = config.getBoolean("use_commands_as_whitelist");

        List<CustomCommandGroup> customCommandGroupList = new ArrayList<>();
        customCommandActionsMap = new HashMap<>();

        if (config.contains("custom_commands_actions")) {
            for (String key : config.getConfigurationSection("custom_commands_actions").getKeys(false)) {
                String path = "custom_commands_actions." + key;
                List<String> commandsList = config.getStringList(path + ".commands");
                List<String> actionsList = config.getStringList(path + ".actions");

                customCommandGroupList.add(new CustomCommandGroup(commandsList, actionsList));

                for (String cmd : commandsList) {
                    customCommandActionsMap.put(cmd, actionsList);
                }
            }
        }

        boolean blockColonCommands = config.getBoolean("block_colon_commands");

        configStructure = new ConfigStructure(commands, blockedCommandDefaultActions, tabCommands,
                useCommandsAsWhitelist, customCommandGroupList, blockColonCommands);

        lowercaseCommandsCache = new ArrayList<>(commands.size());
        for (String cmd : commands) {
            lowercaseCommandsCache.add(cmd.toLowerCase());
        }
    }

    public List<String> getBlockCommandDefaultActions() {
        return configStructure.getBlockedCommandActions();
    }

    /**
     * Returns the allowed tab-complete commands for a player based on their permissions.
     * No server filtering — used on backend where server context is implicit.
     */
    public List<String> getTabCommands(List<String> permissions) {
        return getTabCommands(permissions, null);
    }

    /**
     * Returns the allowed tab-complete commands for a player based on their permissions
     * and the server they are currently on.
     *
     * Groups with the same highest priority are merged together.
     * Groups with a servers restriction only apply when the player is on that server.
     *
     * @param permissions list of permission nodes the player has
     * @param serverName  current server name, or null to skip server filtering
     */
    public List<String> getTabCommands(List<String> permissions, String serverName) {
        Set<String> permSet = new HashSet<>(permissions);

        List<TabCommandList> tabCommandLists = configStructure.getTabCommandList();
        List<TabCommandList> matched = new ArrayList<>();
        TabCommandList defaultTab = null;
        int highestPriority = -1;

        for (TabCommandList t : tabCommandLists) {
            if (t.getName().equals("default")) {
                defaultTab = t;
                continue;
            }
            if (!permSet.contains(t.getPermission())) continue;
            if (serverName != null && !t.appliesToServer(serverName)) continue;

            if (t.getPriority() > highestPriority) {
                highestPriority = t.getPriority();
                matched.clear();
                matched.add(t);
            } else if (t.getPriority() == highestPriority) {
                // Same priority — merge
                matched.add(t);
            }
        }

        if (!matched.isEmpty()) {
            Set<String> resultSet = new LinkedHashSet<>();
            for (TabCommandList t : matched) {
                resultSet.addAll(t.getCommands());
                if (t.getExtendTabName() != null) {
                    internalGetExtendsTabCommands(t.getExtendTabName(), resultSet, 0);
                }
            }
            return new ArrayList<>(resultSet);
        }

        return defaultTab != null ? defaultTab.getCommands() : new ArrayList<>();
    }

    /**
     * Returns the name of the group(s) that would be applied to a player.
     * Useful for /ecb check.
     */
    public List<String> getActiveGroupNames(List<String> permissions, String serverName) {
        Set<String> permSet = new HashSet<>(permissions);
        List<TabCommandList> tabCommandLists = configStructure.getTabCommandList();
        List<String> names = new ArrayList<>();
        int highestPriority = -1;

        for (TabCommandList t : tabCommandLists) {
            if (t.getName().equals("default")) continue;
            if (!permSet.contains(t.getPermission())) continue;
            if (serverName != null && !t.appliesToServer(serverName)) continue;

            if (t.getPriority() > highestPriority) {
                highestPriority = t.getPriority();
                names.clear();
                names.add(t.getName());
            } else if (t.getPriority() == highestPriority) {
                names.add(t.getName());
            }
        }

        if (names.isEmpty()) names.add("default");
        return names;
    }

    public List<String> getExtendsTabCommands(String name, List<String> result, int depth) {
        Set<String> resultSet = new LinkedHashSet<>(result);
        internalGetExtendsTabCommands(name, resultSet, depth);
        result.clear();
        result.addAll(resultSet);
        return result;
    }

    private void internalGetExtendsTabCommands(String name, Set<String> resultSet, int depth) {
        if (depth >= 30) return; // prevent infinite recursion

        TabCommandList tab = tabCommandsMap.get(name); // Быстрый поиск за O(1)
        if (tab == null) return;

        resultSet.addAll(tab.getCommands());
        if (tab.getExtendTabName() != null) {
            internalGetExtendsTabCommands(tab.getExtendTabName(), resultSet, depth + 1);
        }
    }

    public TabCommandList getTabCommandListByName(String name, List<TabCommandList> list) {
        for (TabCommandList t : list) {
            if (t.getName().equals(name)) return t;
        }
        return null;
    }

    public UseCommandResult useCommand(String command) {
        String lowerCommand = command.toLowerCase().trim().replaceAll(" +", " ");

        if (configStructure.isBlockColonCommands()) {
            int spaceIndex = lowerCommand.indexOf(' ');
            String baseCmd = spaceIndex == -1 ? lowerCommand : lowerCommand.substring(0, spaceIndex);
            if (baseCmd.indexOf(':') != -1) {
                return new UseCommandResult(false, baseCmd);
            }
        }

        List<String> originalCommands = configStructure.getCommands();
        for (int i = 0; i < lowercaseCommandsCache.size(); i++) {
            String blockedLower = lowercaseCommandsCache.get(i);

            if (lowerCommand.equals(blockedLower) || lowerCommand.startsWith(blockedLower + " ")) {
                String originalCommand = originalCommands.get(i);
                if (configStructure.isUseCommandsAsWhitelist()) {
                    return new UseCommandResult(true, originalCommand);
                }
                return new UseCommandResult(false, originalCommand);
            }
        }

        if (configStructure.isUseCommandsAsWhitelist()) {
            int spaceIndex = lowerCommand.indexOf(' ');
            String baseCmd = spaceIndex == -1 ? lowerCommand : lowerCommand.substring(0, spaceIndex);
            return new UseCommandResult(false, baseCmd);
        }
        return new UseCommandResult(true, null);
    }

    public List<String> getActionsForCustomCommand(String command) {
        return customCommandActionsMap.get(command);
    }

    public ConfigStructure getConfigStructure() {
        return configStructure;
    }
}