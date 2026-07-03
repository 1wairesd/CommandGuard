package com.wairesdindustries.commandguard.common.managers;

import com.wairesdindustries.commandguard.api.data.TabGroup;
import com.wairesdindustries.commandguard.api.data.UseCommandResult;
import com.wairesdindustries.commandguard.api.manager.CommandManager;
import com.wairesdindustries.commandguard.common.CGCore;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.simpleyaml.configuration.file.YamlFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implements {@link CommandManager}. Handles command blocking, whitelist/blacklist
 * logic, and custom per-command action groups.
 */
public class CommandManagerImpl implements CommandManager {

    private final CGCore core;

    // ---- state reloaded on every load() call ----
    private List<String> commands = new ArrayList<>();
    private List<String> blockedCommandDefaultActions = new ArrayList<>();
    private Map<String, List<String>> customCommandActionsMap = new HashMap<>();
    private List<String> lowercaseCommandsCache = new ArrayList<>();
    private boolean useCommandsAsWhitelist = false;
    private boolean blockColonCommands = false;

    public CommandManagerImpl(CGCore core) {
        this.core = core;
    }

    /**
     * Loads / reloads all command state from the given config.
     *
     * @param config the loaded YAML config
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
    }

    private static final java.util.regex.Pattern MULTI_SPACE = java.util.regex.Pattern.compile(" +");

    @Override
    @NotNull
    public UseCommandResult useCommand(@NotNull String command) {
        String lowerCommand = MULTI_SPACE.matcher(command.toLowerCase().trim()).replaceAll(" ");

        if (blockColonCommands) {
            int spaceIndex = lowerCommand.indexOf(' ');
            String baseCmd = spaceIndex == -1 ? lowerCommand : lowerCommand.substring(0, spaceIndex);
            if (baseCmd.indexOf(':') != -1) {
                return new UseCommandResult(false, baseCmd);
            }
        }

        for (int i = 0; i < lowercaseCommandsCache.size(); i++) {
            String blockedLower = lowercaseCommandsCache.get(i);
            if (lowerCommand.equals(blockedLower) || lowerCommand.startsWith(blockedLower + " ")) {
                String original = commands.get(i);
                if (useCommandsAsWhitelist) {
                    return new UseCommandResult(true, original);
                }
                return new UseCommandResult(false, original);
            }
        }

        if (useCommandsAsWhitelist) {
            int spaceIndex = lowerCommand.indexOf(' ');
            String baseCmd = spaceIndex == -1 ? lowerCommand : lowerCommand.substring(0, spaceIndex);
            return new UseCommandResult(false, baseCmd);
        }
        return new UseCommandResult(true, null);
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
    public void reload() {
        load(core.getConfig());
    }
}
