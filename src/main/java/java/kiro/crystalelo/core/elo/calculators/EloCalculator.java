package java.kiro.crystalelo.core.elo.calculators;

import java.kiro.crystalelo.core.elo.EloResult;
import java.kiro.crystalelo.core.elo.MatchResult;
import java.kiro.crystalelo.data.PlayerData;
import org.jetbrains.annotations.NotNull;

/**
 * Interface for Elo rating calculation algorithms
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public interface EloCalculator {

    /**
     * Calculate new Elo ratings based on match result
     * 
     * @param player1Data First player's data
     * @param player2Data Second player's data
     * @param result Match result from player1's perspective
     * @return EloResult containing new ratings and changes
     */
    @NotNull
    EloResult calculate(@NotNull PlayerData player1Data, @NotNull PlayerData player2Data, @NotNull MatchResult result);

    /**
     * Get the name of this calculator
     * 
     * @return Calculator name
     */
    @NotNull
    String getName();

    /**
     * Get a description of this calculator
     * 
     * @return Calculator description
     */
    @NotNull
    String getDescription();

    /**
     * Calculate expected score for player1 against player2
     * 
     * @param player1Elo Player 1's Elo rating
     * @param player2Elo Player 2's Elo rating
     * @return Expected score (0.0 to 1.0)
     */
    default double calculateExpectedScore(int player1Elo, int player2Elo) {
        return 1.0 / (1.0 + Math.pow(10.0, (player2Elo - player1Elo) / 400.0));
    }
}