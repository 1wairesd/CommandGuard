package com.wairovel.commandguard.common.config;

import org.simpleyaml.configuration.file.YamlFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Backfills missing config keys into existing user config files.
 *
 * <p>Inspired by LuckPerms' approach: each key is read with a hardcoded default,
 * so missing keys never cause errors. This migrator only writes to disk when
 * a truly required key is absent (e.g. after a plugin update adds a new feature).</p>
 *
 * <p>Optional sections like {@code world_commands} are intentionally NOT added
 * automatically — users add them when they need them. The feature works without
 * the section being present (falls back to global rules).</p>
 */
public class ConfigMigrator {

    private final Logger logger;

    public ConfigMigrator(Logger logger) {
        this.logger = logger;
    }

    /**
     * Runs migrations common to all platforms (spigot + velocity).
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
     * Runs migrations for the Spigot backend.
     */
    public void migrateBackend(YamlFile config) {
        boolean changed = false;

        changed |= ensureKey(config, "legacy_support", false);
        changed |= ensureKey(config, "update_notify", true);
        changed |= ensureKey(config, "is_network", false);

        if (changed) save(config);
    }

    /**
     * Runs migrations for the Velocity proxy.
     */
    public void migrateProxy(YamlFile config) {
        boolean changed = false;

        changed |= ensureKey(config, "is_network", false);
        changed |= ensureKey(config, "update_notify", true);

        if (changed) save(config);
    }

    // -------------------------------------------------------------------------

    private boolean ensureKey(YamlFile config, String key, Object defaultValue) {
        if (config.contains(key)) return false;
        config.set(key, defaultValue);
        return true;
    }

    private boolean ensureCustomCommandsExample(YamlFile config) {
        if (config.contains("custom_commands_actions")) return false;
        List<String> cmds = new ArrayList<>();
        cmds.add("/bungee");
        config.set("custom_commands_actions.example1.commands", cmds);
        List<String> actions = new ArrayList<>();
        actions.add("message: &8[&b&lCG&8] &cYou can't see the version!");
        config.set("custom_commands_actions.example1.actions", actions);
        return true;
    }

    private boolean ensureBlockedActionsDefault(YamlFile config) {
        if (config.contains("blocked_command_default_actions")) return false;
        List<String> list = new ArrayList<>();
        list.add("message: &8[&b&lCG&8] &cYou don't have permissions to use that command.");
        list.add("playsound: BLOCK_NOTE_BLOCK_PLING;10;0.1");
        list.add("title: 20;40;20;&cWhat are you doing?;&7Don't use that command!");
        config.set("blocked_command_default_actions", list);
        return true;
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
