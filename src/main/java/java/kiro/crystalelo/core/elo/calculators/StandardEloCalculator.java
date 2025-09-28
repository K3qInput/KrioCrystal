package java.kiro.crystalelo.core.elo.calculators;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.core.elo.EloResult;
import java.kiro.crystalelo.core.elo.MatchResult;
import java.kiro.crystalelo.data.PlayerData;
import org.jetbrains.annotations.NotNull;

/**
 * Standard Elo rating calculator implementation
 * Uses the classic Elo formula with configurable K-factor
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class StandardEloCalculator implements EloCalculator {

    private final CrystalEloPlugin plugin;

    public StandardEloCalculator(@NotNull CrystalEloPlugin plugin) {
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
        
        // Get K-factor from configuration
        int kFactor = plugin.getConfigManager().getKFactor();
        
        // Calculate rating changes
        int change1 = (int) Math.round(kFactor * (actualScore1 - expectedScore1));
        int change2 = (int) Math.round(kFactor * (actualScore2 - expectedScore2));
        
        // Calculate new ratings
        int newRating1 = plugin.getEloManager().validateElo(player1Elo + change1);
        int newRating2 = plugin.getEloManager().validateElo(player2Elo + change2);
        
        // Adjust changes based on validation
        change1 = newRating1 - player1Elo;
        change2 = newRating2 - player2Elo;
        
        return new EloResult(newRating1, newRating2, change1, change2, result);
    }

    @Override
    @NotNull
    public String getName() {
        return "Standard Elo";
    }

    @Override
    @NotNull
    public String getDescription() {
        return "Classic Elo rating system with fixed K-factor";
    }
}