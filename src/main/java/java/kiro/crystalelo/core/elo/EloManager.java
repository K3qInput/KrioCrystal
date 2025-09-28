package java.kiro.crystalelo.core.elo;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.core.elo.calculators.EloCalculator;
import java.kiro.crystalelo.core.elo.calculators.GlickoCalculator;
import java.kiro.crystalelo.core.elo.calculators.KFactorScaledCalculator;
import java.kiro.crystalelo.core.elo.calculators.StandardEloCalculator;
import java.kiro.crystalelo.data.PlayerData;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Manages Elo rating calculations and updates
 * Supports multiple calculation methods and anti-abuse protection
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class EloManager {

    private final CrystalEloPlugin plugin;
    private final Logger logger;
    
    private EloCalculator calculator;
    
    // Anti-abuse tracking
    private final Map<String, Integer> abuseTracker;
    private final Map<String, Long> abuseResetTracker;

    public EloManager(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.abuseTracker = new ConcurrentHashMap<>();
        this.abuseResetTracker = new ConcurrentHashMap<>();
        
        initializeCalculator();
    }

    /**
     * Initialize the appropriate Elo calculator based on configuration
     */
    private void initializeCalculator() {
        String formulaType = plugin.getConfigManager().getMainConfig()
            .getString("elo.formula-type", "standard").toLowerCase();
        
        switch (formulaType) {
            case "glicko":
                calculator = new GlickoCalculator(plugin);
                logger.info("Using Glicko rating calculator");
                break;
            case "k-factor-scaled":
                calculator = new KFactorScaledCalculator(plugin);
                logger.info("Using K-factor scaled calculator");
                break;
            case "standard":
            default:
                calculator = new StandardEloCalculator(plugin);
                logger.info("Using standard Elo calculator");
                break;
        }
    }

    /**
     * Calculate new Elo ratings after a match
     * 
     * @param winnerData Winner's player data
     * @param loserData Loser's player data
     * @return EloResult containing the new ratings and changes
     */
    @NotNull
    public EloResult calculateMatch(@NotNull PlayerData winnerData, @NotNull PlayerData loserData) {
        return calculateMatch(winnerData, loserData, MatchResult.WIN);
    }

    /**
     * Calculate new Elo ratings for a draw
     * 
     * @param player1Data First player's data
     * @param player2Data Second player's data
     * @return EloResult containing the new ratings and changes
     */
    @NotNull
    public EloResult calculateDraw(@NotNull PlayerData player1Data, @NotNull PlayerData player2Data) {
        return calculateMatch(player1Data, player2Data, MatchResult.DRAW);
    }

    /**
     * Calculate new Elo ratings with anti-abuse protection
     * 
     * @param player1Data First player's data
     * @param player2Data Second player's data
     * @param result Match result
     * @return EloResult containing the new ratings and changes
     */
    @NotNull
    private EloResult calculateMatch(@NotNull PlayerData player1Data, @NotNull PlayerData player2Data, 
                                   @NotNull MatchResult result) {
        
        // Check for anti-abuse measures
        double abuseMultiplier = getAbuseMultiplier(player1Data.getUuid(), player2Data.getUuid());
        
        // Calculate base Elo changes
        EloResult baseResult = calculator.calculate(player1Data, player2Data, result);
        
        // Apply anti-abuse reduction if necessary
        if (abuseMultiplier < 1.0) {
            logger.info("Applying anti-abuse reduction (" + abuseMultiplier + ") to match between " +
                       player1Data.getName() + " and " + player2Data.getName());
            
            int reducedPlayer1Change = (int) (baseResult.getPlayer1Change() * abuseMultiplier);
            int reducedPlayer2Change = (int) (baseResult.getPlayer2Change() * abuseMultiplier);
            
            return new EloResult(
                player1Data.getElo() + reducedPlayer1Change,
                player2Data.getElo() + reducedPlayer2Change,
                reducedPlayer1Change,
                reducedPlayer2Change,
                result,
                true
            );
        }
        
        // Track this match for anti-abuse
        trackMatch(player1Data.getUuid(), player2Data.getUuid());
        
        return baseResult;
    }

    /**
     * Get the abuse multiplier for two players
     * 
     * @param player1 First player UUID
     * @param player2 Second player UUID
     * @return Multiplier to apply to Elo changes (1.0 = no reduction)
     */
    private double getAbuseMultiplier(@NotNull UUID player1, @NotNull UUID player2) {
        if (!plugin.getConfigManager().isAntiAbuseEnabled()) {
            return 1.0;
        }
        
        String matchKey = createMatchKey(player1, player2);
        int matchCount = abuseTracker.getOrDefault(matchKey, 0);
        int maxMatches = plugin.getConfigManager().getSamePlayerMatchLimit();
        
        if (matchCount >= maxMatches) {
            return plugin.getConfigManager().getEloReductionFactor();
        }
        
        return 1.0;
    }

    /**
     * Track a match between two players for anti-abuse
     * 
     * @param player1 First player UUID
     * @param player2 Second player UUID
     */
    private void trackMatch(@NotNull UUID player1, @NotNull UUID player2) {
        if (!plugin.getConfigManager().isAntiAbuseEnabled()) {
            return;
        }
        
        String matchKey = createMatchKey(player1, player2);
        int currentCount = abuseTracker.getOrDefault(matchKey, 0);
        abuseTracker.put(matchKey, currentCount + 1);
        
        // Track when we last updated this pair for reset purposes
        abuseResetTracker.put(matchKey, System.currentTimeMillis());
    }

    /**
     * Create a consistent key for tracking matches between two players
     * 
     * @param player1 First player UUID
     * @param player2 Second player UUID
     * @return Match key string
     */
    @NotNull
    private String createMatchKey(@NotNull UUID player1, @NotNull UUID player2) {
        // Always put the lexicographically smaller UUID first for consistency
        if (player1.compareTo(player2) < 0) {
            return player1.toString() + ":" + player2.toString();
        } else {
            return player2.toString() + ":" + player1.toString();
        }
    }

    /**
     * Clean up old abuse tracking data
     */
    public void cleanupAbuseData() {
        if (!plugin.getConfigManager().isAntiAbuseEnabled()) {
            return;
        }
        
        long resetInterval = plugin.getConfigManager().getMainConfig()
            .getLong("anti-abuse.reset-interval-hours", 24) * 60 * 60 * 1000;
        
        long currentTime = System.currentTimeMillis();
        
        abuseResetTracker.entrySet().removeIf(entry -> {
            if (currentTime - entry.getValue() > resetInterval) {
                abuseTracker.remove(entry.getKey());
                return true;
            }
            return false;
        });
    }

    /**
     * Get the current Elo calculator
     * 
     * @return Current EloCalculator instance
     */
    @NotNull
    public EloCalculator getCalculator() {
        return calculator;
    }

    /**
     * Reload the Elo calculator based on updated configuration
     */
    public void reloadCalculator() {
        initializeCalculator();
    }

    /**
     * Validate an Elo rating against configured bounds
     * 
     * @param elo Elo rating to validate
     * @return Validated Elo rating within bounds
     */
    public int validateElo(int elo) {
        int min = plugin.getConfigManager().getMinimumElo();
        int max = plugin.getConfigManager().getMaximumElo();
        
        return Math.max(min, Math.min(max, elo));
    }

    /**
     * Get match count between two players (for anti-abuse)
     * 
     * @param player1 First player UUID
     * @param player2 Second player UUID
     * @return Number of matches between the players
     */
    public int getMatchCount(@NotNull UUID player1, @NotNull UUID player2) {
        String matchKey = createMatchKey(player1, player2);
        return abuseTracker.getOrDefault(matchKey, 0);
    }

    /**
     * Reset abuse tracking for two players
     * 
     * @param player1 First player UUID
     * @param player2 Second player UUID
     */
    public void resetAbuseTracking(@NotNull UUID player1, @NotNull UUID player2) {
        String matchKey = createMatchKey(player1, player2);
        abuseTracker.remove(matchKey);
        abuseResetTracker.remove(matchKey);
    }

    /**
     * Clear all abuse tracking data
     */
    public void clearAllAbuseData() {
        abuseTracker.clear();
        abuseResetTracker.clear();
        logger.info("Cleared all anti-abuse tracking data");
    }
}