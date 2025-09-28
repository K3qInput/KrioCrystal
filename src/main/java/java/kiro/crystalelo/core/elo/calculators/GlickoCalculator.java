package java.kiro.crystalelo.core.elo.calculators;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.core.elo.EloResult;
import java.kiro.crystalelo.core.elo.MatchResult;
import java.kiro.crystalelo.data.PlayerData;
import org.jetbrains.annotations.NotNull;

/**
 * Glicko-style rating calculator
 * A more sophisticated rating system that accounts for rating reliability
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class GlickoCalculator implements EloCalculator {

    private final CrystalEloPlugin plugin;
    
    // Glicko constants
    private static final double Q = Math.log(10) / 400.0;
    private static final double DEFAULT_DEVIATION = 350.0;
    private static final double MIN_DEVIATION = 30.0;
    private static final double MAX_DEVIATION = 350.0;

    public GlickoCalculator(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    @NotNull
    public EloResult calculate(@NotNull PlayerData player1Data, @NotNull PlayerData player2Data, @NotNull MatchResult result) {
        int player1Elo = player1Data.getElo();
        int player2Elo = player2Data.getElo();
        
        // For simplified Glicko implementation, we'll use rating deviation based on match count
        double rd1 = getRatingDeviation(player1Data);
        double rd2 = getRatingDeviation(player2Data);
        
        // Calculate g(rd) function
        double g1 = calculateG(rd2);
        double g2 = calculateG(rd1);
        
        // Calculate expected scores
        double expectedScore1 = 1.0 / (1.0 + Math.pow(10, -g1 * (player1Elo - player2Elo) / 400.0));
        double expectedScore2 = 1.0 / (1.0 + Math.pow(10, -g2 * (player2Elo - player1Elo) / 400.0));
        
        // Get actual scores
        double actualScore1 = result.getPlayer1Score();
        double actualScore2 = result.getPlayer2Score();
        
        // Calculate d^2 values
        double d2_1 = 1.0 / (Q * Q * g1 * g1 * expectedScore1 * (1 - expectedScore1));
        double d2_2 = 1.0 / (Q * Q * g2 * g2 * expectedScore2 * (1 - expectedScore2));
        
        // Calculate rating changes
        double change1 = (Q / (1/rd1/rd1 + 1/d2_1)) * g1 * (actualScore1 - expectedScore1);
        double change2 = (Q / (1/rd2/rd2 + 1/d2_2)) * g2 * (actualScore2 - expectedScore2);
        
        // Convert to integer changes
        int intChange1 = (int) Math.round(change1);
        int intChange2 = (int) Math.round(change2);
        
        // Calculate new ratings
        int newRating1 = plugin.getEloManager().validateElo(player1Elo + intChange1);
        int newRating2 = plugin.getEloManager().validateElo(player2Elo + intChange2);
        
        // Adjust changes based on validation
        intChange1 = newRating1 - player1Elo;
        intChange2 = newRating2 - player2Elo;
        
        return new EloResult(newRating1, newRating2, intChange1, intChange2, result);
    }

    /**
     * Calculate the g(RD) function for Glicko
     * 
     * @param rd Rating deviation
     * @return g(RD) value
     */
    private double calculateG(double rd) {
        return 1.0 / Math.sqrt(1.0 + 3.0 * Q * Q * rd * rd / (Math.PI * Math.PI));
    }

    /**
     * Get rating deviation based on player's match history
     * More matches = lower deviation (more reliable rating)
     * 
     * @param playerData Player's data
     * @return Rating deviation
     */
    private double getRatingDeviation(@NotNull PlayerData playerData) {
        int matches = playerData.getMatchesPlayed();
        
        if (matches == 0) {
            return DEFAULT_DEVIATION;
        }
        
        // Decrease deviation as matches increase
        double deviation = DEFAULT_DEVIATION * Math.exp(-matches / 30.0);
        return Math.max(MIN_DEVIATION, Math.min(MAX_DEVIATION, deviation));
    }

    @Override
    @NotNull
    public String getName() {
        return "Glicko";
    }

    @Override
    @NotNull
    public String getDescription() {
        return "Glicko rating system with rating deviation consideration";
    }
}