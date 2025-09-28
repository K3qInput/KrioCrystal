package java.kiro.crystalelo.core.elo.calculators;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.core.elo.EloResult;
import java.kiro.crystalelo.core.elo.MatchResult;
import java.kiro.crystalelo.data.PlayerData;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * K-factor scaled Elo calculator
 * Uses different K-factors based on player rating levels
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class KFactorScaledCalculator implements EloCalculator {

    private final CrystalEloPlugin plugin;

    // K-factor thresholds
    private final int highRatingThreshold = 2000;
    private final int mediumRatingThreshold = 1200;

    public KFactorScaledCalculator(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    @NotNull
    public EloResult calculate(@NotNull PlayerData player1Data, @NotNull PlayerData player2Data, @NotNull MatchResult result) {
        int player1Elo = player1Data.getElo();
        int player2Elo = player2Data.getElo();
        
        // Calculate expected scores
        double expectedScore1 = calculateExpectedScore(player1Elo, player2Elo);
        double expectedScore2 = calculateExpectedScore(player2Elo, player1Elo);
        
        // Get actual scores from match result
        double actualScore1 = result.getPlayer1Score();
        double actualScore2 = result.getPlayer2Score();
        
        // Get K-factors based on ratings
        int kFactor1 = getKFactorForRating(player1Elo);
        int kFactor2 = getKFactorForRating(player2Elo);
        
        // Calculate rating changes
        int change1 = (int) Math.round(kFactor1 * (actualScore1 - expectedScore1));
        int change2 = (int) Math.round(kFactor2 * (actualScore2 - expectedScore2));
        
        // Calculate new ratings
        int newRating1 = plugin.getEloManager().validateElo(player1Elo + change1);
        int newRating2 = plugin.getEloManager().validateElo(player2Elo + change2);
        
        // Adjust changes based on validation
        change1 = newRating1 - player1Elo;
        change2 = newRating2 - player2Elo;
        
        return new EloResult(newRating1, newRating2, change1, change2, result);
    }

    /**
     * Get K-factor based on player rating
     * Higher rated players have lower K-factors for more stable ratings
     * 
     * @param rating Player's current rating
     * @return Appropriate K-factor
     */
    private int getKFactorForRating(int rating) {
        ConfigurationSection scaling = plugin.getConfigManager().getMainConfig()
            .getConfigurationSection("elo.k-factor-scaling");
        
        if (scaling == null || !scaling.getBoolean("enabled", false)) {
            return plugin.getConfigManager().getKFactor();
        }
        
        if (rating >= highRatingThreshold) {
            return scaling.getInt("high-rating", 16);
        } else if (rating >= mediumRatingThreshold) {
            return scaling.getInt("medium-rating", 24);
        } else {
            return scaling.getInt("low-rating", 32);
        }
    }

    @Override
    @NotNull
    public String getName() {
        return "K-Factor Scaled";
    }

    @Override
    @NotNull
    public String getDescription() {
        return "Elo system with K-factor scaling based on rating levels";
    }
}