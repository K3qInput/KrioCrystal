package java.kiro.crystalelo.core.stats;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.data.PlayerData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Manages player statistics and leaderboards
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class StatsManager {

    private final CrystalEloPlugin plugin;
    private final Logger logger;

    public StatsManager(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    /**
     * Get player statistics
     * 
     * @param uuid Player UUID
     * @return PlayerData or null if not found
     */
    public PlayerData getPlayerStats(@NotNull UUID uuid) {
        return plugin.getDatabaseManager().getAllPlayerData().get(uuid);
    }

    /**
     * Get player statistics by name
     * 
     * @param name Player name
     * @return PlayerData or null if not found
     */
    public PlayerData getPlayerStats(@NotNull String name) {
        return plugin.getDatabaseManager().getAllPlayerData().values().stream()
            .filter(data -> data.getName().equalsIgnoreCase(name))
            .findFirst()
            .orElse(null);
    }

    /**
     * Get Elo leaderboard
     * 
     * @param limit Number of players to return
     * @return List of PlayerData sorted by Elo
     */
    @NotNull
    public List<PlayerData> getEloLeaderboard(int limit) {
        return plugin.getDatabaseManager().getAllPlayerData().values().stream()
            .sorted((a, b) -> Integer.compare(b.getElo(), a.getElo()))
            .limit(limit)
            .collect(Collectors.toList());
    }

    /**
     * Get wins leaderboard
     * 
     * @param limit Number of players to return
     * @return List of PlayerData sorted by wins
     */
    @NotNull
    public List<PlayerData> getWinsLeaderboard(int limit) {
        return plugin.getDatabaseManager().getAllPlayerData().values().stream()
            .sorted((a, b) -> Integer.compare(b.getWins(), a.getWins()))
            .limit(limit)
            .collect(Collectors.toList());
    }

    /**
     * Get win rate leaderboard
     * 
     * @param limit Number of players to return
     * @return List of PlayerData sorted by win rate
     */
    @NotNull
    public List<PlayerData> getWinRateLeaderboard(int limit) {
        return plugin.getDatabaseManager().getAllPlayerData().values().stream()
            .filter(data -> data.getMatchesPlayed() >= 10) // Minimum matches for win rate ranking
            .sorted((a, b) -> Double.compare(b.getWinRate(), a.getWinRate()))
            .limit(limit)
            .collect(Collectors.toList());
    }

    /**
     * Update player statistics after a match
     * 
     * @param player Player to update
     * @param won True if player won
     * @param draw True if match was a draw
     * @param eloChange Elo change amount
     * @param matchDuration Match duration in milliseconds
     */
    public void updatePlayerStats(@NotNull Player player, boolean won, boolean draw, int eloChange, long matchDuration) {
        PlayerData playerData = plugin.getDatabaseManager().loadPlayerData(player.getUniqueId(), player.getName());
        if (playerData != null) {
            if (won) {
                playerData.addWin();
                playerData.setFastestWin(matchDuration);
            } else if (draw) {
                playerData.addDraw();
            } else {
                playerData.addLoss();
            }
            
            playerData.setElo(playerData.getElo() + eloChange);
            playerData.setLongestMatch(matchDuration);
            playerData.updateLastPlayed();
            
            plugin.getDatabaseManager().savePlayerData(playerData);
        }
    }

    /**
     * Load all statistics from database
     */
    public void loadStats() {
        logger.info("Loading player statistics...");
        // Statistics are loaded on-demand via DatabaseManager
        logger.info("Statistics loaded successfully!");
    }

    /**
     * Save all statistics to database
     */
    public void saveAllStats() {
        logger.info("Saving all player statistics...");
        plugin.getDatabaseManager().saveAllPlayerData();
        logger.info("All statistics saved!");
    }

    /**
     * Get player's rank by Elo
     * 
     * @param uuid Player UUID
     * @return Player's rank (1-based), or -1 if not found
     */
    public int getPlayerEloRank(@NotNull UUID uuid) {
        List<PlayerData> leaderboard = getEloLeaderboard(Integer.MAX_VALUE);
        for (int i = 0; i < leaderboard.size(); i++) {
            if (leaderboard.get(i).getUuid().equals(uuid)) {
                return i + 1;
            }
        }
        return -1;
    }

    /**
     * Get total number of registered players
     * 
     * @return Total player count
     */
    public int getTotalPlayers() {
        return plugin.getDatabaseManager().getAllPlayerData().size();
    }
}