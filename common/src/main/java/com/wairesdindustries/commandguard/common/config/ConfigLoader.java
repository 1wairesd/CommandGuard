package com.wairesdindustries.commandguard.common.config;

import org.simpleyaml.configuration.file.YamlFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads and saves a YAML configuration file, extracting the bundled default if missing.
 */
public class ConfigLoader {

    private final Path dataDirectory;
    private final String resourceName;
    private final String fileName;
    private final Logger logger;
    private YamlFile yamlFile;

    /**
     * @param dataDirectory the plugin data folder
     * @param resourceName  classpath resource to copy as default (e.g. {@code "config.yml"})
     * @param fileName      the target file name on disk (usually same as resourceName)
     * @param logger        platform logger for error reporting
     */
    public ConfigLoader(Path dataDirectory, String resourceName, String fileName, Logger logger) {
        this.dataDirectory = dataDirectory;
        this.resourceName = resourceName;
        this.fileName = fileName;
        this.logger = logger;
    }

    /**
     * Loads the config, extracting the default from the classpath if it does not exist yet.
     */
    public void load() {
        extractIfMissing();
        String path = dataDirectory + File.separator + fileName;
        yamlFile = new YamlFile(path);
        try {
            if (!yamlFile.exists()) {
                yamlFile.createOrLoad();
            }
            yamlFile.load();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to load config file: " + fileName, e);
        }
    }

    /**
     * Saves the current in-memory state and reloads from disk.
     */
    public void save() {
        if (yamlFile == null) return;
        try {
            yamlFile.save();
            yamlFile.load();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to save config file: " + fileName, e);
        }
    }

    private void extractIfMissing() {
        File dir = dataDirectory.toFile();
        if (!dir.exists()) dir.mkdirs();

        File target = new File(dir, fileName);
        if (target.exists()) return;

        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourceName)) {
            if (in != null) {
                Files.copy(in, target.toPath());
            } else {
                logger.warning("Bundled resource not found: " + resourceName);
            }
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to extract default config: " + resourceName, e);
        }
    }

    /** Returns the loaded {@link YamlFile}. Call {@link #load()} first. */
    public YamlFile getConfig() {
        return yamlFile;
    }
}
