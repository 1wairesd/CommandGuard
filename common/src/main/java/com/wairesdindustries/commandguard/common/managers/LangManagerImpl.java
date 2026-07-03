package com.wairesdindustries.commandguard.common.managers;

import org.simpleyaml.configuration.file.YamlFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads language files from the plugin data folder, falling back to {@code en_EN}
 * if the requested locale is not found.
 *
 * <p>Bundled files ({@code en_EN.yml}, {@code ru_RU.yml}) are extracted to disk
 * on first load.</p>
 */
public class LangManagerImpl {

    private static final String[] BUNDLED_LANGS = {"en_EN", "ru_RU"};
    private static final String FALLBACK = "en_EN";

    private final Path dataDirectory;
    private final Logger logger;
    private YamlFile lang;

    public LangManagerImpl(Path dataDirectory, Logger logger) {
        this.dataDirectory = dataDirectory;
        this.logger = logger;
    }

    /**
     * Loads the given locale. Extracts bundled lang files to disk first.
     *
     * @param langCode locale code (e.g. {@code "en_EN"}, {@code "ru_RU"})
     */
    public void load(String langCode) {
        File langDir = new File(dataDirectory.toFile(), "lang");
        if (!langDir.exists()) langDir.mkdirs();

        for (String code : BUNDLED_LANGS) {
            extractIfMissing(langDir, code + ".yml");
        }

        File langFile = new File(langDir, langCode + ".yml");
        if (!langFile.exists()) {
            logger.warning("Lang file not found for '" + langCode + "', falling back to " + FALLBACK);
            langFile = new File(langDir, FALLBACK + ".yml");
        }

        lang = new YamlFile(langFile.getAbsolutePath());
        try {
            lang.loadWithComments();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to load lang file: " + langFile.getName(), e);
        }
    }

    /**
     * Returns a localised string with {@code %key%} placeholders replaced.
     * {@code %prefix%} is always substituted automatically.
     *
     * @param key          the lang key (dotted path, e.g. {@code "cmd.reload.success"})
     * @param replacements alternating key-value pairs (key, value, key, value, ...)
     * @return the formatted string
     */
    public String get(String key, Object... replacements) {
        String value = lang != null ? lang.getString(key, key) : key;
        value = value.replace("%prefix%", getPrefix());
        if (replacements.length % 2 != 0) return value;
        for (int i = 0; i < replacements.length; i += 2) {
            value = value.replace("%" + replacements[i] + "%", String.valueOf(replacements[i + 1]));
        }
        return value;
    }

    /**
     * Returns the plugin prefix defined in the lang file.
     *
     * @return the prefix string (legacy {@code &} format)
     */
    public String getPrefix() {
        return lang != null
                ? lang.getString("prefix", "&8[&cCommand&fGuard&8]")
                : "&8[&cCommand&fGuard&8]";
    }

    private void extractIfMissing(File langDir, String fileName) {
        File target = new File(langDir, fileName);
        if (target.exists()) return;
        String resourcePath = "lang/" + fileName;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (in != null) {
                Files.copy(in, target.toPath());
            } else {
                logger.warning("Bundled lang resource not found: " + resourcePath);
            }
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to extract lang file: " + fileName, e);
        }
    }
}
