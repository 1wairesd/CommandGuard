package com.wairesdindustries.commandguard.spigot.utils;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Executes action strings on behalf of a player.
 *
 * <p>Supported action prefixes:</p>
 * <ul>
 *   <li>{@code message: <text>}</li>
 *   <li>{@code console_command: <cmd>} — runs command as console, {@code %player%} replaced</li>
 *   <li>{@code title: <fadeIn>;<stay>;<fadeOut>;<title>;<subtitle>}</li>
 *   <li>{@code playsound: <sound>;<volume>;<pitch>}</li>
 *   <li>{@code give_potion_effect: <type>;<duration>;<amplifier>}</li>
 * </ul>
 */
public final class ActionExecutor {

    private final Logger logger;

    public ActionExecutor(Logger logger) {
        this.logger = logger;
    }

    public void executeActions(List<String> actions, Player player) {
        for (String action : actions) {
            executeAction(action, player);
        }
    }

    public void executeAction(String action, Player player) {
        try {
            if (action.startsWith("message: ")) {
                String message = action.substring("message: ".length());
                player.sendMessage(ColorUtils.colorize(message));

            } else if (action.startsWith("console_command: ")) {
                String cmd = action.substring("console_command: ".length())
                        .replace("%player%", player.getName());
                ConsoleCommandSender console = Bukkit.getConsoleSender();
                Bukkit.dispatchCommand(console, cmd);

            } else if (action.startsWith("title: ")) {
                String[] parts = action.substring("title: ".length()).split(";", 5);
                if (parts.length < 5) return;
                int fadeIn  = Integer.parseInt(parts[0].trim());
                int stay    = Integer.parseInt(parts[1].trim());
                int fadeOut = Integer.parseInt(parts[2].trim());
                String title    = "none".equals(parts[3].trim()) ? "" : ColorUtils.colorize(parts[3].trim());
                String subtitle = "none".equals(parts[4].trim()) ? "" : ColorUtils.colorize(parts[4].trim());
                player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);

            } else if (action.startsWith("playsound: ")) {
                String[] parts = action.substring("playsound: ".length()).split(";", 3);
                if (parts.length < 3) return;
                Sound sound = Sound.valueOf(parts[0].trim().toUpperCase());
                float volume = Float.parseFloat(parts[1].trim());
                float pitch  = Float.parseFloat(parts[2].trim());
                player.playSound(player.getLocation(), sound, volume, pitch);

            } else if (action.startsWith("give_potion_effect: ")) {
                String[] parts = action.substring("give_potion_effect: ".length()).split(";", 3);
                if (parts.length < 3) return;
                PotionEffectType type = PotionEffectType.getByName(parts[0].trim());
                if (type == null) return;
                int duration  = Integer.parseInt(parts[1].trim());
                int amplifier = Integer.parseInt(parts[2].trim()) - 1;
                player.addPotionEffect(new PotionEffect(type, duration, amplifier));
            }
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to execute action: " + action, e);
        }
    }
}
