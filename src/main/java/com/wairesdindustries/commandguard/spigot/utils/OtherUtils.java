package com.wairesdindustries.commandguard.spigot.utils;

import com.wairesdindustries.commandguard.spigot.CommandGuard;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class OtherUtils {

    public static boolean serverIsNew() {
        return CommandGuard.serverVersion
                .serverVersionGreaterEqualThan(CommandGuard.serverVersion, ServerVersion.v1_16_R1);
    }

    public static boolean serverIsLegacy() {
        return !CommandGuard.serverVersion
                .serverVersionGreaterEqualThan(CommandGuard.serverVersion, ServerVersion.v1_13_R1);
    }

    public static List<String> getPlayerPermissionsList(Player player) {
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
