package java.kiro.crystalelo.gui;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.data.PlayerData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.logging.Logger;

/**
 * Manages GUI interfaces and menus
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class GuiManager {

    private final CrystalEloPlugin plugin;
    private final Logger logger;

    public GuiManager(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    /**
     * Open the queue GUI for a player
     * 
     * @param player Player to open GUI for
     */
    public void openQueueGui(@NotNull Player player) {
        // TODO: Implement queue GUI
        plugin.getMessageUtils().sendInfoMessage(player, "Queue GUI would open here");
        logger.info("Queue GUI opened for " + player.getName());
    }

    /**
     * Open the stats GUI for a player
     * 
     * @param player Player to open GUI for
     * @param targetData Player data to display
     */
    public void openStatsGui(@NotNull Player player, @NotNull PlayerData targetData) {
        // TODO: Implement stats GUI
        plugin.getMessageUtils().sendInfoMessage(player, "Stats GUI for " + targetData.getName() + " would open here");
        logger.info("Stats GUI opened for " + player.getName() + " (viewing " + targetData.getName() + ")");
    }

    /**
     * Open the leaderboard GUI for a player
     * 
     * @param player Player to open GUI for
     * @param page Page number to display
     */
    public void openLeaderboardGui(@NotNull Player player, int page) {
        // TODO: Implement leaderboard GUI
        plugin.getMessageUtils().sendInfoMessage(player, "Leaderboard GUI (page " + page + ") would open here");
        logger.info("Leaderboard GUI opened for " + player.getName() + " (page " + page + ")");
    }

    /**
     * Close all GUIs for a player
     * 
     * @param player Player to close GUIs for
     */
    public void closeAllGuis(@NotNull Player player) {
        player.closeInventory();
        logger.info("Closed all GUIs for " + player.getName());
    }

    /**
     * Shutdown the GUI manager
     */
    public void shutdown() {
        // TODO: Close all open GUIs
        logger.info("GUI manager shutdown complete");
    }
}