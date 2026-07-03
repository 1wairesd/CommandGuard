package com.wairesdindustries.commandguard.common.config;

import org.simpleyaml.configuration.file.YamlFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Backfills new config keys into existing user config files without overwriting
 * any existing user values.
 *
 * <p>Each platform calls the relevant {@code migrate*()} method on startup.</p>
 */
public class ConfigMigrator {

    private final Path dataDirectory;
    private final String fileName;
    private final Logger logger;

    public ConfigMigrator(Path dataDirectory, String fileName, Logger logger) {
        this.dataDirectory = dataDirectory;
        this.fileName = fileName;
        this.logger = logger;
    }

    /**
     * Runs migrations common to all platforms (spigot + velocity).
     *
     * @param config the already-loaded config to patch
     */
    public void migrateCommon(YamlFile config) {
        boolean changed = false;

        changed |= ensureKey(config, "block_colon_commands", false);
        changed |= ensureKey(config, "tab_sync_delay", 500);
        changed |= ensureCustomCommandsExample(config);
        changed |= ensureBlockedActionsDefault(config);

        if (changed) save(config);
    }

    /**
     * Runs migrations for backend (Spigot) only.
     *
     * @param config the already-loaded config to patch
     */
    public void migrateBackend(YamlFile config) {
        boolean changed = false;

        changed |= ensureKey(config, "legacy_support", false);
        changed |= ensureKey(config, "update_notify", true);
        changed |= ensureKey(config, "is_network", false);

        if (changed) save(config);
    }

    /**
     * Runs migrations for proxy (Velocity) only.
     *
     * @param config the already-loaded config to patch
     */
    public void migrateProxy(YamlFile config) {
        boolean changed = false;

        changed |= ensureKey(config, "is_network", false);
        changed |= ensureKey(config, "update_notify", true);

        if (changed) save(config);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private boolean ensureKey(YamlFile config, String key, Object defaultValue) {
        if (configContainsKey(key)) return false;
        config.set(key, defaultValue);
        return true;
    }

    private boolean ensureCustomCommandsExample(YamlFile config) {
        if (configContainsKey("custom_commands_actions")) return false;
        List<String> cmds = new ArrayList<>();
        cmds.add("/bungee");
        config.set("custom_commands_actions.example1.commands", cmds);
        List<String> actions = new ArrayList<>();
        actions.add("message: &8[&b&lCG&8] &cYou can't see the version!");
        config.set("custom_commands_actions.example1.actions", actions);
        return true;
    }

    private boolean ensureBlockedActionsDefault(YamlFile config) {
        if (configContainsKey("blocked_command_default_actions")) return false;
        List<String> list = new ArrayList<>();
        list.add("message: &8[&b&lCG&8] &cYou don't have permissions to use that command.");
        list.add("playsound: BLOCK_NOTE_BLOCK_PLING;10;0.1");
        list.add("title: 20;40;20;&cWhat are you doing?;&7Don't use that command!");
        config.set("blocked_command_default_actions", list);
        return true;
    }

    private boolean configContainsKey(String key) {
        Path configPath = Paths.get(dataDirectory.toString(), fileName);
        try {
            String text = new String(Files.readAllBytes(configPath));
            return text.contains(key + ":");
        } catch (IOException e) {
            logger.log(Level.WARNING, "Could not read config for migration check", e);
            return true; // assume exists to avoid overwriting
        }
    }

    private void save(YamlFile config) {
        try {
            config.save();
            config.load();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to save config after migration", e);
        }
    }
}
