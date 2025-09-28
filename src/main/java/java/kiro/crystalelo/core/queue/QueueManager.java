package java.kiro.crystalelo.core.queue;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.data.PlayerData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Logger;

/**
 * Manages player matchmaking queue and matching logic
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class QueueManager {

    private final CrystalEloPlugin plugin;
    private final Logger logger;
    private final Queue<QueueEntry> queue;

    public QueueManager(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.queue = new ConcurrentLinkedQueue<>();
    }

    /**
     * Add a player to the queue
     * 
     * @param player Player to add
     */
    public void addToQueue(@NotNull Player player) {
        PlayerData playerData = plugin.getDatabaseManager().loadPlayerData(player.getUniqueId(), player.getName());
        if (playerData != null) {
            QueueEntry entry = new QueueEntry(player, playerData, System.currentTimeMillis());
            queue.offer(entry);
            playerData.setInQueue(true);
            
            plugin.getMessageUtils().sendSuccessMessage(player, "You have been added to the queue!");
            logger.info(player.getName() + " joined the queue (Elo: " + playerData.getElo() + ")");
        }
    }

    /**
     * Remove a player from the queue
     * 
     * @param player Player to remove
     */
    public void removeFromQueue(@NotNull Player player) {
        queue.removeIf(entry -> entry.getPlayer().equals(player));
        
        PlayerData playerData = plugin.getDatabaseManager().loadPlayerData(player.getUniqueId(), player.getName());
        if (playerData != null) {
            playerData.setInQueue(false);
        }
        
        plugin.getMessageUtils().sendInfoMessage(player, "You have been removed from the queue.");
        logger.info(player.getName() + " left the queue");
    }

    /**
     * Start the queue processing task
     */
    public void startQueueTask() {
        // TODO: Implement queue processing task
        logger.info("Queue processing task started");
    }

    /**
     * Shutdown the queue manager
     */
    public void shutdown() {
        queue.clear();
        logger.info("Queue manager shutdown complete");
    }

    /**
     * Get current queue size
     * 
     * @return Number of players in queue
     */
    public int getQueueSize() {
        return queue.size();
    }

    /**
     * Check if a player is in queue
     * 
     * @param player Player to check
     * @return True if player is in queue
     */
    public boolean isInQueue(@NotNull Player player) {
        return queue.stream().anyMatch(entry -> entry.getPlayer().equals(player));
    }

    /**
     * Queue entry class
     */
    private static class QueueEntry {
        private final Player player;
        private final PlayerData playerData;
        private final long joinTime;

        public QueueEntry(@NotNull Player player, @NotNull PlayerData playerData, long joinTime) {
            this.player = player;
            this.playerData = playerData;
            this.joinTime = joinTime;
        }

        @NotNull
        public Player getPlayer() {
            return player;
        }

        @NotNull
        public PlayerData getPlayerData() {
            return playerData;
        }

        public long getJoinTime() {
            return joinTime;
        }
    }
}