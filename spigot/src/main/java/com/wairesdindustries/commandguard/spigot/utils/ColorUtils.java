package com.wairesdindustries.commandguard.spigot.utils;

import net.md_5.bungee.api.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility for translating color codes in messages.
 *
 * <p>Supports hex colors ({@code #RRGGBB}) and legacy {@code &} codes.</p>
 */
public final class ColorUtils {

    private static final Pattern HEX_PATTERN = Pattern.compile("#[a-fA-F0-9]{6}");

    private ColorUtils() {}

    /**
     * Translates hex color codes and {@code &} color codes in the given string.
     *
     * @param text input string
     * @return colored string using Bukkit/BungeeCord color codes
     */
    public static String colorize(String text) {
        Matcher match = HEX_PATTERN.matcher(text);
        while (match.find()) {
            String hex = text.substring(match.start(), match.end());
            text = text.replace(hex, ChatColor.of(hex) + "");
            match = HEX_PATTERN.matcher(text);
        }
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
