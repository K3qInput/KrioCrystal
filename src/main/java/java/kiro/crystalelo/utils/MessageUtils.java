package java.kiro.crystalelo.utils;

import java.kiro.crystalelo.CrystalEloPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Utility class for handling messages and text formatting
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MessageUtils {

    private final CrystalEloPlugin plugin;
    private final MiniMessage miniMessage;

    public MessageUtils(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }

    /**
     * Send a formatted message to a player
     * 
     * @param player Player to send message to
     * @param message Message to send
     */
    public void sendMessage(@NotNull Player player, @NotNull String message) {
        player.sendMessage(formatMessage(message));
    }

    /**
     * Format a message string into a Component
     * 
     * @param message Message to format
     * @return Formatted Component
     */
    @NotNull
    public Component formatMessage(@NotNull String message) {
        return miniMessage.deserialize(message);
    }

    /**
     * Send an error message to a player
     * 
     * @param player Player to send message to
     * @param message Error message to send
     */
    public void sendErrorMessage(@NotNull Player player, @NotNull String message) {
        Component errorMessage = Component.text("Error: ", NamedTextColor.RED, TextDecoration.BOLD)
                .append(Component.text(message, NamedTextColor.RED));
        player.sendMessage(errorMessage);
    }

    /**
     * Send a success message to a player
     * 
     * @param player Player to send message to
     * @param message Success message to send
     */
    public void sendSuccessMessage(@NotNull Player player, @NotNull String message) {
        Component successMessage = Component.text("✓ ", NamedTextColor.GREEN, TextDecoration.BOLD)
                .append(Component.text(message, NamedTextColor.GREEN));
        player.sendMessage(successMessage);
    }

    /**
     * Send a warning message to a player
     * 
     * @param player Player to send message to
     * @param message Warning message to send
     */
    public void sendWarningMessage(@NotNull Player player, @NotNull String message) {
        Component warningMessage = Component.text("⚠ ", NamedTextColor.YELLOW, TextDecoration.BOLD)
                .append(Component.text(message, NamedTextColor.YELLOW));
        player.sendMessage(warningMessage);
    }

    /**
     * Send an info message to a player
     * 
     * @param player Player to send message to
     * @param message Info message to send
     */
    public void sendInfoMessage(@NotNull Player player, @NotNull String message) {
        Component infoMessage = Component.text("ℹ ", NamedTextColor.BLUE, TextDecoration.BOLD)
                .append(Component.text(message, NamedTextColor.BLUE));
        player.sendMessage(infoMessage);
    }

    /**
     * Get a message from the messages config
     * 
     * @param key Message key
     * @return Formatted message
     */
    @NotNull
    public String getMessage(@NotNull String key) {
        return plugin.getConfigManager().getMessagesConfig().getString(key, key);
    }

    /**
     * Get a message from the messages config with placeholders
     * 
     * @param key Message key
     * @param placeholders Placeholder replacements
     * @return Formatted message with placeholders replaced
     */
    @NotNull
    public String getMessage(@NotNull String key, @NotNull String... placeholders) {
        String message = getMessage(key);
        
        for (int i = 0; i < placeholders.length; i += 2) {
            if (i + 1 < placeholders.length) {
                message = message.replace("{" + placeholders[i] + "}", placeholders[i + 1]);
            }
        }
        
        return message;
    }
}