package java.kiro.crystalelo.core.queue;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.data.PlayerData;
import java.kiro.crystalelo.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Manages player matchmaking queue and Elo-based matching logic
 * Features: Priority queue for high-rated players, dynamic Elo range expansion,
 * wait time estimation, anti-timeout measures, and comprehensive queue statistics
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class QueueManager {

    private final CrystalEloPlugin plugin;
    private final Logger logger;
    private final Queue<QueueEntry> normalQueue;
    private final Queue<QueueEntry> priorityQueue;
    private final Map<UUID, Long> lastMatchTime;
    private final Map<UUID, Integer> waitTimeUpdates;
    private BukkitTask queueTask;
    private BukkitTask updateTask;
    
    // Configuration values
    private final int maxWaitTime;
    private final int initialEloRange;
    private final int eloRangeExpansion;
    private final int expansionInterval;
    private final boolean showWaitTimes;
    private final boolean priorityQueueEnabled;
    private final int priorityQueueMinElo;

    public QueueManager(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.normalQueue = new ConcurrentLinkedQueue<>();
        this.priorityQueue = new ConcurrentLinkedQueue<>();
        this.lastMatchTime = new ConcurrentHashMap<>();
        this.waitTimeUpdates = new ConcurrentHashMap<>();
        
        // Load configuration
        this.maxWaitTime = plugin.getConfigManager().getMaxWaitTime();
        this.initialEloRange = plugin.getConfigManager().getInitialEloRange();
        this.eloRangeExpansion = plugin.getConfigManager().getEloRangeExpansion();
        this.expansionInterval = plugin.getConfigManager().getExpansionInterval();
        this.showWaitTimes = plugin.getConfigManager().getMainConfig().getBoolean("queue.show-wait-times", true);
        this.priorityQueueEnabled = plugin.getConfigManager().getMainConfig().getBoolean("queue.priority-queue.enabled", true);
        this.priorityQueueMinElo = plugin.getConfigManager().getMainConfig().getInt("queue.priority-queue.minimum-elo", 2000);
        
        logger.info("Queue Manager initialized with Elo-based matchmaking");
    }

    /**
     * Add a player to the queue
     * 
     * @param player Player to add
     * @return True if successfully added, false if already in queue or in match
     */
    public boolean addToQueue(@NotNull Player player) {
        if (isInQueue(player)) {
            String message = plugin.getConfigManager().getMessagesConfig().getString("queue.already_in_queue", "§cYou are already in the queue!");
            plugin.getMessageUtils().sendMessage(player, message);
            return false;
        }
        
        PlayerData playerData = plugin.getDatabaseManager().loadPlayerData(player.getUniqueId(), player.getName());
        if (playerData == null) {
            String message = plugin.getConfigManager().getMessagesConfig().getString("errors.database", "§cDatabase error occurred!");
            plugin.getMessageUtils().sendMessage(player, message);
            return false;
        }
        
        if (playerData.isInMatch()) {
            plugin.getMessageUtils().sendMessage(player, "§cYou are already in a match!");
            return false;
        }
        
        QueueEntry entry = new QueueEntry(player, playerData, System.currentTimeMillis());
        
        // Determine which queue to use
        if (priorityQueueEnabled && playerData.getElo() >= priorityQueueMinElo) {
            priorityQueue.offer(entry);
            logger.info(player.getName() + " joined PRIORITY queue (Elo: " + playerData.getElo() + ")");
        } else {
            normalQueue.offer(entry);
            logger.info(player.getName() + " joined queue (Elo: " + playerData.getElo() + ")");
        }
        
        playerData.setInQueue(true);
        plugin.getDatabaseManager().savePlayerData(playerData);
        
        // Send queue joined message
        String joinMessage = plugin.getConfigManager().getMessagesConfig().getString("queue.joined", "§aYou have joined the queue!");
        plugin.getMessageUtils().sendMessage(player, joinMessage);
        
        // Send estimated wait time if enabled
        if (showWaitTimes) {
            int estimatedWait = calculateEstimatedWaitTime(playerData.getElo());
            String waitMessage = plugin.getConfigManager().getMessagesConfig().getString("queue.estimated_wait", "§bEstimated wait time: {time} seconds")
                .replace("{time}", String.valueOf(estimatedWait));
            plugin.getMessageUtils().sendMessage(player, waitMessage);
        }
        
        return true;
    }

    /**
     * Remove a player from the queue
     * 
     * @param player Player to remove
     * @return True if player was in queue and removed
     */
    public boolean removeFromQueue(@NotNull Player player) {
        boolean removedFromNormal = normalQueue.removeIf(entry -> entry.getPlayer().getUniqueId().equals(player.getUniqueId()));
        boolean removedFromPriority = priorityQueue.removeIf(entry -> entry.getPlayer().getUniqueId().equals(player.getUniqueId()));
        
        if (removedFromNormal || removedFromPriority) {
            PlayerData playerData = plugin.getDatabaseManager().loadPlayerData(player.getUniqueId(), player.getName());
            if (playerData != null) {
                playerData.setInQueue(false);
                plugin.getDatabaseManager().savePlayerData(playerData);
            }
            
            waitTimeUpdates.remove(player.getUniqueId());
            String leftMessage = plugin.getConfigManager().getMessagesConfig().getString("queue.left", "§bYou have left the queue.");
            plugin.getMessageUtils().sendMessage(player, leftMessage);
            logger.info(player.getName() + " left the queue");
            return true;
        }
        
        String notInQueueMessage = plugin.getConfigManager().getMessagesConfig().getString("queue.not_in_queue", "§cYou are not in the queue!");
        plugin.getMessageUtils().sendMessage(player, notInQueueMessage);
        return false;
    }

    /**
     * Start the queue processing task
     */
    public void startQueueTask() {
        // Main queue processing task - runs every 2 seconds
        queueTask = new BukkitRunnable() {
            @Override
            public void run() {
                try {
                    processQueue();
                    cleanupDisconnectedPlayers();
                    handleQueueTimeouts();
                } catch (Exception e) {
                    logger.severe("Error in queue processing task: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }.runTaskTimerAsynchronously(plugin, 0L, 40L); // 2 seconds
        
        // Wait time update task - runs every 10 seconds
        if (showWaitTimes) {
            updateTask = new BukkitRunnable() {
                @Override
                public void run() {
                    updateWaitTimes();
                }
            }.runTaskTimerAsynchronously(plugin, 0L, 200L); // 10 seconds
        }
        
        logger.info("Queue processing task started (Elo-based matchmaking active)");
    }

    /**
     * Shutdown the queue manager
     */
    public void shutdown() {
        if (queueTask != null) {
            queueTask.cancel();
        }
        if (updateTask != null) {
            updateTask.cancel();
        }
        
        // Clear all queues
        normalQueue.clear();
        priorityQueue.clear();
        lastMatchTime.clear();
        waitTimeUpdates.clear();
        
        logger.info("Queue manager shutdown complete");
    }

    /**
     * Get current total queue size
     * 
     * @return Number of players in all queues
     */
    public int getQueueSize() {
        return normalQueue.size() + priorityQueue.size();
    }
    
    /**
     * Get normal queue size
     * 
     * @return Number of players in normal queue
     */
    public int getNormalQueueSize() {
        return normalQueue.size();
    }
    
    /**
     * Get priority queue size
     * 
     * @return Number of players in priority queue
     */
    public int getPriorityQueueSize() {
        return priorityQueue.size();
    }

    /**
     * Check if a player is in queue
     * 
     * @param player Player to check
     * @return True if player is in queue
     */
    public boolean isInQueue(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        return normalQueue.stream().anyMatch(entry -> entry.getPlayer().getUniqueId().equals(uuid)) ||
               priorityQueue.stream().anyMatch(entry -> entry.getPlayer().getUniqueId().equals(uuid));
    }
    
    /**
     * Get queue entry for a player
     * 
     * @param player Player to find
     * @return Queue entry or null if not in queue
     */
    @Nullable
    public QueueEntry getQueueEntry(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        
        // Check priority queue first
        for (QueueEntry entry : priorityQueue) {
            if (entry.getPlayer().getUniqueId().equals(uuid)) {
                return entry;
            }
        }
        
        // Check normal queue
        for (QueueEntry entry : normalQueue) {
            if (entry.getPlayer().getUniqueId().equals(uuid)) {
                return entry;
            }
        }
        
        return null;
    }

    /**
     * Main queue processing method - finds and creates matches
     */
    private void processQueue() {
        // Process priority queue first
        if (!priorityQueue.isEmpty()) {
            processQueueType(priorityQueue, "priority");
        }
        
        // Process normal queue
        if (!normalQueue.isEmpty()) {
            processQueueType(normalQueue, "normal");
        }
    }
    
    /**
     * Process a specific queue type
     */
    private void processQueueType(Queue<QueueEntry> queue, String queueType) {
        List<QueueEntry> entries = new ArrayList<>(queue);
        
        for (int i = 0; i < entries.size() - 1; i++) {
            QueueEntry entry1 = entries.get(i);
            if (!entry1.getPlayer().isOnline()) continue;
            
            for (int j = i + 1; j < entries.size(); j++) {
                QueueEntry entry2 = entries.get(j);
                if (!entry2.getPlayer().isOnline()) continue;
                
                if (canMatch(entry1, entry2)) {
                    // Remove both players from queue
                    queue.remove(entry1);
                    queue.remove(entry2);
                    
                    // Create match
                    createMatch(entry1, entry2, queueType);
                    return; // Only process one match per cycle
                }
            }
        }
    }
    
    /**
     * Check if two players can be matched based on Elo and wait time
     */
    private boolean canMatch(@NotNull QueueEntry entry1, @NotNull QueueEntry entry2) {
        long currentTime = System.currentTimeMillis();
        long waitTime1 = currentTime - entry1.getJoinTime();
        long waitTime2 = currentTime - entry2.getJoinTime();
        
        int elo1 = entry1.getPlayerData().getElo();
        int elo2 = entry2.getPlayerData().getElo();
        
        // Calculate dynamic Elo range based on wait time
        int maxWaitTime = Math.max((int) (waitTime1 / 1000), (int) (waitTime2 / 1000));
        int eloRange = calculateEloRange(maxWaitTime);
        
        int eloDifference = Math.abs(elo1 - elo2);
        
        // Check if players are within acceptable Elo range
        return eloDifference <= eloRange;
    }
    
    /**
     * Calculate acceptable Elo range based on wait time
     */
    private int calculateEloRange(int waitTimeSeconds) {
        int expansions = waitTimeSeconds / expansionInterval;
        return initialEloRange + (expansions * eloRangeExpansion);
    }
    
    /**
     * Create a match between two players
     */
    private void createMatch(@NotNull QueueEntry entry1, @NotNull QueueEntry entry2, @NotNull String queueType) {
        Player player1 = entry1.getPlayer();
        Player player2 = entry2.getPlayer();
        
        // Update player data states
        entry1.getPlayerData().setInQueue(false);
        entry2.getPlayerData().setInQueue(false);
        entry1.getPlayerData().setInMatch(true);
        entry2.getPlayerData().setInMatch(true);
        
        // Record match time for both players
        long currentTime = System.currentTimeMillis();
        lastMatchTime.put(player1.getUniqueId(), currentTime);
        lastMatchTime.put(player2.getUniqueId(), currentTime);
        
        // Update wait time statistics
        updateWaitTimeStats(entry1, currentTime);
        updateWaitTimeStats(entry2, currentTime);
        
        // Remove from wait time updates
        waitTimeUpdates.remove(player1.getUniqueId());
        waitTimeUpdates.remove(player2.getUniqueId());
        
        // Send match found message
        String matchMessage = plugin.getConfigManager().getMessagesConfig().getString("queue.match_found", "§aMatch found! Preparing arena...");
        plugin.getMessageUtils().sendMessage(player1, matchMessage);
        plugin.getMessageUtils().sendMessage(player2, matchMessage);
        
        // Save player data
        plugin.getDatabaseManager().savePlayerData(entry1.getPlayerData());
        plugin.getDatabaseManager().savePlayerData(entry2.getPlayerData());
        
        logger.info("Match created from " + queueType + " queue: " + player1.getName() + 
                   " (" + entry1.getPlayerData().getElo() + ") vs " + player2.getName() + 
                   " (" + entry2.getPlayerData().getElo() + ")");
        
        // Start match on main thread
        Bukkit.getScheduler().runTask(plugin, () -> {
            plugin.getMatchManager().startMatch(player1, player2);
        });
    }
    
    /**
     * Update wait time statistics for a player
     */
    private void updateWaitTimeStats(@NotNull QueueEntry entry, long currentTime) {
        long waitTime = currentTime - entry.getJoinTime();
        double waitTimeSeconds = waitTime / 1000.0;
        
        PlayerData playerData = entry.getPlayerData();
        double currentAvg = playerData.getAverageWaitTime();
        int matches = playerData.getMatchesPlayed();
        
        // Calculate new average wait time
        if (matches == 0) {
            playerData.setAverageWaitTime(waitTimeSeconds);
        } else {
            double newAvg = ((currentAvg * matches) + waitTimeSeconds) / (matches + 1);
            playerData.setAverageWaitTime(newAvg);
        }
    }
    
    /**
     * Calculate estimated wait time for a player
     */
    private int calculateEstimatedWaitTime(int playerElo) {
        // Base estimate on queue size and Elo distribution
        int queueSize = getQueueSize();
        
        if (queueSize == 0) {
            return 30; // Base estimate when queue is empty
        }
        
        // Find players with similar Elo in queue
        long similarEloPlayers = getAllQueueEntries().stream()
            .mapToInt(entry -> entry.getPlayerData().getElo())
            .filter(elo -> Math.abs(elo - playerElo) <= initialEloRange)
            .count();
        
        if (similarEloPlayers > 1) {
            return 15 + (queueSize * 5); // Quick match likely
        } else {
            return 45 + (queueSize * 10); // May need to wait for range expansion
        }
    }
    
    /**
     * Get all queue entries from both queues
     */
    private List<QueueEntry> getAllQueueEntries() {
        List<QueueEntry> allEntries = new ArrayList<>();
        allEntries.addAll(priorityQueue);
        allEntries.addAll(normalQueue);
        return allEntries;
    }
    
    /**
     * Update wait time messages for queued players
     */
    private void updateWaitTimes() {
        long currentTime = System.currentTimeMillis();
        
        getAllQueueEntries().forEach(entry -> {
            Player player = entry.getPlayer();
            if (player.isOnline()) {
                long waitTime = (currentTime - entry.getJoinTime()) / 1000;
                int playersAhead = getPlayersAheadInQueue(entry);
                
                String updateMessage = plugin.getConfigManager().getMessagesConfig().getString("queue.wait_time_update", "§7Queue time: {time}s | Players ahead: {ahead}")
                    .replace("{time}", String.valueOf(waitTime))
                    .replace("{ahead}", String.valueOf(playersAhead));
                
                // Only send update every 30 seconds to avoid spam
                UUID uuid = player.getUniqueId();
                int updateCount = waitTimeUpdates.getOrDefault(uuid, 0);
                if (updateCount % 3 == 0) { // Every 3rd update (30 seconds)
                    plugin.getMessageUtils().sendMessage(player, updateMessage);
                }
                waitTimeUpdates.put(uuid, updateCount + 1);
            }
        });
    }
    
    /**
     * Get number of players ahead in queue
     */
    private int getPlayersAheadInQueue(@NotNull QueueEntry targetEntry) {
        int ahead = 0;
        
        // Check priority queue first
        for (QueueEntry entry : priorityQueue) {
            if (entry.equals(targetEntry)) {
                return ahead;
            }
            if (entry.getJoinTime() < targetEntry.getJoinTime()) {
                ahead++;
            }
        }
        
        // If not in priority queue, check normal queue
        for (QueueEntry entry : normalQueue) {
            if (entry.equals(targetEntry)) {
                return ahead;
            }
            if (entry.getJoinTime() < targetEntry.getJoinTime()) {
                ahead++;
            }
        }
        
        return ahead;
    }
    
    /**
     * Remove disconnected players from queue
     */
    private void cleanupDisconnectedPlayers() {
        normalQueue.removeIf(entry -> !entry.getPlayer().isOnline());
        priorityQueue.removeIf(entry -> !entry.getPlayer().isOnline());
    }
    
    /**
     * Handle queue timeouts for players who have waited too long
     */
    private void handleQueueTimeouts() {
        long currentTime = System.currentTimeMillis();
        long maxWaitMs = maxWaitTime * 1000L;
        
        // Check normal queue timeouts
        normalQueue.removeIf(entry -> {
            if ((currentTime - entry.getJoinTime()) > maxWaitMs) {
                Player player = entry.getPlayer();
                if (player.isOnline()) {
                    String timeoutMessage = "§eYou have been removed from the queue due to timeout. Please try again.";
                    plugin.getMessageUtils().sendMessage(player, timeoutMessage);
                    
                    // Update player data
                    PlayerData playerData = entry.getPlayerData();
                    playerData.setInQueue(false);
                    plugin.getDatabaseManager().savePlayerData(playerData);
                }
                logger.info("Player " + entry.getPlayer().getName() + " timed out from queue");
                return true;
            }
            return false;
        });
        
        // Priority queue players get extended timeout
        long priorityMaxWaitMs = maxWaitMs * 2;
        priorityQueue.removeIf(entry -> {
            if ((currentTime - entry.getJoinTime()) > priorityMaxWaitMs) {
                Player player = entry.getPlayer();
                if (player.isOnline()) {
                    String timeoutMessage = "§eYou have been removed from the priority queue due to timeout. Please try again.";
                    plugin.getMessageUtils().sendMessage(player, timeoutMessage);
                    
                    // Update player data
                    PlayerData playerData = entry.getPlayerData();
                    playerData.setInQueue(false);
                    plugin.getDatabaseManager().savePlayerData(playerData);
                }
                logger.info("Player " + entry.getPlayer().getName() + " timed out from priority queue");
                return true;
            }
            return false;
        });
    }
    
    /**
     * Get queue information for a player
     */
    @Nullable
    public QueueInfo getQueueInfo(@NotNull Player player) {
        QueueEntry entry = getQueueEntry(player);
        if (entry == null) {
            return null;
        }
        
        long waitTime = entry.getWaitTime() / 1000;
        int position = getPlayersAheadInQueue(entry) + 1;
        int estimatedTime = calculateEstimatedWaitTime(entry.getPlayerData().getElo());
        boolean isPriority = priorityQueue.contains(entry);
        
        return new QueueInfo(position, waitTime, estimatedTime, isPriority);
    }

    /**
     * Queue entry class
     */
    public static class QueueEntry {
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
        
        public long getWaitTime() {
            return System.currentTimeMillis() - joinTime;
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            QueueEntry that = (QueueEntry) obj;
            return player.getUniqueId().equals(that.player.getUniqueId());
        }
        
        @Override
        public int hashCode() {
            return player.getUniqueId().hashCode();
        }
    }
    
    /**
     * Queue information class
     */
    public static class QueueInfo {
        private final int position;
        private final long currentWaitTime;
        private final int estimatedWaitTime;
        private final boolean isPriorityQueue;
        
        public QueueInfo(int position, long currentWaitTime, int estimatedWaitTime, boolean isPriorityQueue) {
            this.position = position;
            this.currentWaitTime = currentWaitTime;
            this.estimatedWaitTime = estimatedWaitTime;
            this.isPriorityQueue = isPriorityQueue;
        }
        
        public int getPosition() { return position; }
        public long getCurrentWaitTime() { return currentWaitTime; }
        public int getEstimatedWaitTime() { return estimatedWaitTime; }
        public boolean isPriorityQueue() { return isPriorityQueue; }
    }
}