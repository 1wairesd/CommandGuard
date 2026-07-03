package com.wairesdindustries.commandguard.velocity.utils;

import com.velocitypowered.api.proxy.Player;
import com.wairesdindustries.commandguard.api.data.GlobalVariables;

import java.util.List;

/**
 * Executes action strings on Velocity.
 *
 * <p>{@code message:} actions are handled directly. All other actions
 * (title, sound, etc.) are forwarded to the backend via plugin messaging.</p>
 */
public final class ActionExecutor {

    private ActionExecutor() {}

    public static void executeActions(List<String> actions, Player player) {
        for (String action : actions) {
            executeAction(action, player);
        }
    }

    public static void executeAction(String action, Player player) {
        if (action.startsWith("message: ")) {
            String msg = action.substring("message: ".length());
            player.sendMessage(ColorUtils.colorize(msg));
        } else {
            // Delegate to backend (title, sound, potion, console_command, etc.)
            PluginMessagingUtils.sendMessage(player, GlobalVariables.ACTIONS_SUB_CHANNEL, action);
        }
    }
}
