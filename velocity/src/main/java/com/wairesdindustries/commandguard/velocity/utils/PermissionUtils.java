package com.wairesdindustries.commandguard.velocity.utils;

import com.velocitypowered.api.proxy.Player;
import com.wairesdindustries.commandguard.api.CGAPI;

import java.util.ArrayList;
import java.util.List;

/**
 * Extracts CommandGuard tab-group permissions from a Velocity player.
 *
 * <p>Uses {@link com.wairesdindustries.commandguard.api.manager.TabGroupManager#getAllGroupPermissions()}
 * so there is no direct dependency on internal implementation classes.</p>
 */
public final class PermissionUtils {

    private PermissionUtils() {}

    /**
     * Returns the list of CommandGuard tab-group permissions the player has.
     *
     * @param player the Velocity player
     * @param api    the CGAPI instance
     * @return list of permission strings like {@code "commandguard.tab.vip"}
     */
    public static List<String> getPermissions(Player player, CGAPI api) {
        List<String> result = new ArrayList<>();
        for (String perm : api.getTabGroupManager().getAllGroupPermissions()) {
            if (player.hasPermission(perm)) {
                result.add(perm);
            }
        }
        return result;
    }
}
