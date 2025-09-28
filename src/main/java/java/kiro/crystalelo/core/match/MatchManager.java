package java.kiro.crystalelo.core.match;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.data.PlayerData;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Manages active matches and match flow
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MatchManager {

    private final CrystalEloPlugin plugin;
    private final Logger logger;
    private final Map<UUID, Match> activeMatches;

    public MatchManager(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.activeMatches = new ConcurrentHashMap<>();
    }

    /**
     * Start a match between two players
     * 
     * @param player1 First player
     * @param player2 Second player
     */
    public void startMatch(@NotNull Player player1, @NotNull Player player2) {
        PlayerData data1 = plugin.getDatabaseManager().loadPlayerData(player1.getUniqueId(), player1.getName());
        PlayerData data2 = plugin.getDatabaseManager().loadPlayerData(player2.getUniqueId(), player2.getName());
        
        if (data1 != null && data2 != null) {
            Match match = new Match(player1, player2, data1, data2);
            activeMatches.put(player1.getUniqueId(), match);
            activeMatches.put(player2.getUniqueId(), match);
            
            data1.setInMatch(true);
            data2.setInMatch(true);
            
            logger.info("Match started: " + player1.getName() + " vs " + player2.getName());
        }
    }

    /**
     * End a match
     * 
     * @param match Match to end
     * @param winner Winning player (null for draw)
     */
    public void endMatch(@NotNull Match match, Player winner) {
        activeMatches.remove(match.getPlayer1().getUniqueId());
        activeMatches.remove(match.getPlayer2().getUniqueId());
        
        match.getPlayerData1().setInMatch(false);
        match.getPlayerData2().setInMatch(false);
        
        logger.info("Match ended: " + match.getPlayer1().getName() + " vs " + match.getPlayer2().getName() + 
                   (winner != null ? " (Winner: " + winner.getName() + ")" : " (Draw)"));
    }

    /**
     * Get the match a player is currently in
     * 
     * @param player Player to check
     * @return Match or null if not in a match
     */
    public Match getMatch(@NotNull Player player) {
        return activeMatches.get(player.getUniqueId());
    }

    /**
     * Check if a player is in a match
     * 
     * @param player Player to check
     * @return True if player is in a match
     */
    public boolean isInMatch(@NotNull Player player) {
        return activeMatches.containsKey(player.getUniqueId());
    }

    /**
     * Shutdown the match manager
     */
    public void shutdown() {
        // End all active matches
        activeMatches.values().forEach(match -> {
            match.getPlayerData1().setInMatch(false);
            match.getPlayerData2().setInMatch(false);
        });
        activeMatches.clear();
        logger.info("Match manager shutdown complete");
    }

    /**
     * Get number of active matches
     * 
     * @return Number of active matches
     */
    public int getActiveMatchCount() {
        return activeMatches.size() / 2; // Divide by 2 since each match has 2 entries
    }

    /**
     * Match class representing an active match
     */
    public static class Match {
        private final Player player1;
        private final Player player2;
        private final PlayerData playerData1;
        private final PlayerData playerData2;
        private final long startTime;

        public Match(@NotNull Player player1, @NotNull Player player2, 
                    @NotNull PlayerData playerData1, @NotNull PlayerData playerData2) {
            this.player1 = player1;
            this.player2 = player2;
            this.playerData1 = playerData1;
            this.playerData2 = playerData2;
            this.startTime = System.currentTimeMillis();
        }

        @NotNull
        public Player getPlayer1() {
            return player1;
        }

        @NotNull
        public Player getPlayer2() {
            return player2;
        }

        @NotNull
        public PlayerData getPlayerData1() {
            return playerData1;
        }

        @NotNull
        public PlayerData getPlayerData2() {
            return playerData2;
        }

        public long getStartTime() {
            return startTime;
        }

        public long getDuration() {
            return System.currentTimeMillis() - startTime;
        }
    }
}