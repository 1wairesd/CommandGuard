package com.wairesdindustries.commandguard.spigot.utils;

import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Utility for extracting permission nodes from a Bukkit player.
 */
public final class PermissionUtils {

    private PermissionUtils() {}

    /**
     * Returns a list of all active permission nodes for the given player.
     *
     * @param player the player
     * @return list of permission strings
     */
    public static List<String> getPermissions(Player player) {
        Set<PermissionAttachmentInfo> pai = player.getEffectivePermissions();
        List<String> permissions = new ArrayList<>(pai.size());
        for (PermissionAttachmentInfo p : pai) {
            if (p.getValue()) {
                permissions.add(p.getPermission());
            }
        }
        return permissions;
    }
}
