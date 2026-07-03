package com.wairesdindustries.commandguard.velocity.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * Converts legacy {@code &}-color strings to Adventure {@link Component}s.
 */
public final class ColorUtils {

    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.legacyAmpersand();

    private ColorUtils() {}

    /**
     * Deserializes a legacy {@code &}-color string into an Adventure component.
     *
     * @param text input string with {@code &} color codes
     * @return the corresponding Adventure component
     */
    public static Component colorize(String text) {
        return LEGACY.deserialize(text);
    }
}
