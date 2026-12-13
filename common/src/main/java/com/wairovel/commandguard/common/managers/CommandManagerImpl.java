package com.wairovel.commandguard.common.managers;

import com.wairovel.commandguard.api.data.UseCommandResult;
import com.wairovel.commandguard.api.manager.CommandManager;
import com.wairovel.commandguard.common.CGCore;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.simpleyaml.configuration.file.YamlFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Implements {@link CommandManager}. Handles command blocking, whitelist/blacklist
 * logic, custom per-command action groups, and per-world overrides.
 */
public class CommandManagerImpl implements CommandManager {

    private static final Pattern MULTI_SPACE = Pattern.compile(" +");

    private final CGCore core;

    // ---- global state reloaded on every load() call ----
    private List<String> commands = new ArrayList<>();
    private List<String> blockedCommandDefaultActions = new ArrayList<>();
    private Map<String, List<String>> customCommandActionsMap = new HashMap<>();
    private List<String> lowercaseCommandsCache = new ArrayList<>();
    private boolean useCommandsAsWhitelist = false;
    private boolean blockColonCommands = false;

    // ---- per-world overrides: worldName -> WorldRules ----
    private Map<String, WorldRules> worldRulesMap = new HashMap<>();

    public CommandManagerImpl(CGCore core) {
        this.core = core;
    }

    /**
     * Loads / reloads all command state from the given config.
     */
    public void load(YamlFile config) {
        commands = config.getStringList("commands");
        blockedCommandDefaultActions = config.getStringList("blocked_command_default_actions");
        useCommandsAsWhitelist = config.getBoolean("use_commands_as_whitelist", false);
        blockColonCommands = config.getBoolean("block_colon_commands", false);

        customCommandActionsMap = new HashMap<>();
        if (config.contains("custom_commands_actions")) {
            for (String key : config.getConfigurationSection("custom_commands_actions").getKeys(false)) {
                String path = "custom_commands_actions." + key;
                List<String> cmdList = config.getStringList(path + ".commands");
                List<String> actionList = config.getStringList(path + ".actions");
                for (String cmd : cmdList) {
                    customCommandActionsMap.put(cmd, actionList);
                }
            }
        }

        lowercaseCommandsCache = new ArrayList<>(commands.size());
        for (String cmd : commands) {
            lowercaseCommandsCache.add(cmd.toLowerCase());
        }

        // Load per-world overrides
        worldRulesMap = new HashMap<>();
        if (config.contains("world_commands") && config.getConfigurationSection("world_commands") != null) {
            for (String key : config.getConfigurationSection("world_commands").getKeys(false)) {
                String path = "world_commands." + key;
                List<String> worldCmds = config.getStringList(path + ".commands");
                boolean worldWhitelist = config.getBoolean(path + ".use_commands_as_whitelist",
                        useCommandsAsWhitelist);
                List<String> worldActions = config.contains(path + ".blocked_command_actions")
                        ? config.getStringList(path + ".blocked_command_actions")
                        : null; // null = fall back to global
                WorldRules rules = new WorldRules(worldCmds, worldWhitelist, worldActions);

                // Optional "worlds" list: one rule set for several worlds (a world group).
                // Without it the section key itself is the world name.
                List<String> worlds = config.getStringList(path + ".worlds");
                if (worlds.isEmpty()) worlds = List.of(key);
                for (String world : worlds) {
                    worldRulesMap.put(world.toLowerCase(), rules);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // CommandManager interface
    // -------------------------------------------------------------------------

    @Override
    @NotNull
    public UseCommandResult useCommand(@NotNull String command) {
        return useCommand(command, null);
    }

    @Override
    @NotNull
    public UseCommandResult useCommand(@NotNull String command, @Nullable String worldName) {
        String lowerCommand = MULTI_SPACE.matcher(command.toLowerCase().trim()).replaceAll(" ");

        if (blockColonCommands) {
            int spaceIndex = lowerCommand.indexOf(' ');
            String baseCmd = spaceIndex == -1 ? lowerCommand : lowerCommand.substring(0, spaceIndex);
            if (baseCmd.indexOf(':') != -1) {
                return new UseCommandResult(false, baseCmd);
            }
        }

        // Use per-world rules if configured for this world
        if (worldName != null) {
            WorldRules worldRules = worldRulesMap.get(worldName.toLowerCase());
            if (worldRules != null) {
                return checkAgainstRules(lowerCommand, worldRules.commands, worldRules.lowercaseCache,
                        worldRules.useWhitelist);
            }
        }

        // Fall back to global rules
        return checkAgainstRules(lowerCommand, commands, lowercaseCommandsCache, useCommandsAsWhitelist);
    }

    @Override
    @NotNull
    public List<String> getBlockCommandDefaultActions() {
        return blockedCommandDefaultActions;
    }

    @Override
    @Nullable
    public List<String> getActionsForCommand(@NotNull String command) {
        return customCommandActionsMap.get(command);
    }

    @Override
    @Nullable
    public List<String> getBlockCommandActionsForWorld(@Nullable String worldName) {
        if (worldName == null) return null;
        WorldRules rules = worldRulesMap.get(worldName.toLowerCase());
        return rules != null ? rules.blockedActions : null;
    }

    @Override
    public void reload() {
        load(core.getConfig());
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private UseCommandResult checkAgainstRules(String lowerCommand, List<String> originalCmds,
                                               List<String> lowerCache, boolean whitelist) {
        for (int i = 0; i < lowerCache.size(); i++) {
            String blockedLower = lowerCache.get(i);
            if (lowerCommand.equals(blockedLower) || lowerCommand.startsWith(blockedLower + " ")) {
                String original = originalCmds.get(i);
                return new UseCommandResult(whitelist, original); // whitelist=true → allowed
            }
        }
        // Not in list
        if (whitelist) {
            int spaceIndex = lowerCommand.indexOf(' ');
            String baseCmd = spaceIndex == -1 ? lowerCommand : lowerCommand.substring(0, spaceIndex);
            return new UseCommandResult(false, baseCmd);
        }
        return new UseCommandResult(true, null);
    }

    // -------------------------------------------------------------------------
    // Inner class for per-world rules
    // -------------------------------------------------------------------------

    private static class WorldRules {
        final List<String> commands;
        final List<String> lowercaseCache;
        final boolean useWhitelist;
        final List<String> blockedActions; // null = use global default

        WorldRules(List<String> commands, boolean useWhitelist, List<String> blockedActions) {
            this.commands = commands;
            this.useWhitelist = useWhitelist;
            this.blockedActions = blockedActions;
            this.lowercaseCache = new ArrayList<>(commands.size());
            for (String cmd : commands) {
                this.lowercaseCache.add(cmd.toLowerCase());
            }
        }
    }
}
