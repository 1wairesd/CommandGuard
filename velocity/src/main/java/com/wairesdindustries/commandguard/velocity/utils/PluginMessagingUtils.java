package com.wairesdindustries.commandguard.velocity.utils;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.wairesdindustries.commandguard.api.data.GlobalVariables;

import java.util.List;

/**
 * Sends plugin messages from the Velocity proxy to backend servers.
 */
public final class PluginMessagingUtils {

    public static final MinecraftChannelIdentifier IDENTIFIER =
            MinecraftChannelIdentifier.from(GlobalVariables.CHANNEL);

    private PluginMessagingUtils() {}

    /**
     * Sends an action string to the backend for server-side execution.
     *
     * @param player     the player whose backend server receives the message
     * @param subChannel the sub-channel (e.g. {@link GlobalVariables#ACTIONS_SUB_CHANNEL})
     * @param data       the payload string
     */
    public static void sendMessage(Player player, String subChannel, String data) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF(subChannel);
        out.writeUTF(data);
        player.getCurrentServer().ifPresent(s -> s.sendPluginMessage(IDENTIFIER, out.toByteArray()));
    }

    /**
     * Pushes the allowed tab-complete list to the backend via {@code TabSync}.
     *
     * @param player          the player
     * @param allowedCommands list of allowed command strings
     */
    public static void sendTabSync(Player player, List<String> allowedCommands) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF(GlobalVariables.TAB_SYNC_SUB_CHANNEL);
        out.writeUTF(player.getUniqueId().toString());
        out.writeUTF(String.join(",", allowedCommands));
        player.getCurrentServer().ifPresent(s -> s.sendPluginMessage(IDENTIFIER, out.toByteArray()));
    }
}
