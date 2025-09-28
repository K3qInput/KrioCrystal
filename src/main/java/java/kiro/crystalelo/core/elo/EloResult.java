package java.kiro.crystalelo.core.elo;

import org.jetbrains.annotations.NotNull;

/**
 * Represents the result of an Elo calculation
 * Contains new ratings and changes for both players
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class EloResult {

    private final int player1NewRating;
    private final int player2NewRating;
    private final int player1Change;
    private final int player2Change;
    private final MatchResult matchResult;
    private final boolean abuseReductionApplied;

    public EloResult(int player1NewRating, int player2NewRating, 
                    int player1Change, int player2Change,
                    @NotNull MatchResult matchResult) {
        this(player1NewRating, player2NewRating, player1Change, player2Change, matchResult, false);
    }

    public EloResult(int player1NewRating, int player2NewRating, 
                    int player1Change, int player2Change,
                    @NotNull MatchResult matchResult, boolean abuseReductionApplied) {
        this.player1NewRating = player1NewRating;
        this.player2NewRating = player2NewRating;
        this.player1Change = player1Change;
        this.player2Change = player2Change;
        this.matchResult = matchResult;
        this.abuseReductionApplied = abuseReductionApplied;
    }

    /**
     * Get the new rating for player 1
     * 
     * @return Player 1's new rating
     */
    public int getPlayer1NewRating() {
        return player1NewRating;
    }

    /**
     * Get the new rating for player 2
     * 
     * @return Player 2's new rating
     */
    public int getPlayer2NewRating() {
        return player2NewRating;
    }

    /**
     * Get the rating change for player 1
     * 
     * @return Player 1's rating change (can be negative)
     */
    public int getPlayer1Change() {
        return player1Change;
    }

    /**
     * Get the rating change for player 2
     * 
     * @return Player 2's rating change (can be negative)
     */
    public int getPlayer2Change() {
        return player2Change;
    }

    /**
     * Get the match result that produced this Elo result
     * 
     * @return Match result
     */
    @NotNull
    public MatchResult getMatchResult() {
        return matchResult;
    }

    /**
     * Check if anti-abuse reduction was applied to this result
     * 
     * @return True if abuse reduction was applied
     */
    public boolean isAbuseReductionApplied() {
        return abuseReductionApplied;
    }

    /**
     * Get a formatted string representation of the changes
     * 
     * @return Formatted change string
     */
    @NotNull
    public String getFormattedChanges() {
        StringBuilder sb = new StringBuilder();
        
        sb.append("Player 1: ");
        if (player1Change >= 0) {
            sb.append("+");
        }
        sb.append(player1Change);
        
        sb.append(" | Player 2: ");
        if (player2Change >= 0) {
            sb.append("+");
        }
        sb.append(player2Change);
        
        if (abuseReductionApplied) {
            sb.append(" (Reduced)");
        }
        
        return sb.toString();
    }

    @Override
    public String toString() {
        return "EloResult{" +
                "player1NewRating=" + player1NewRating +
                ", player2NewRating=" + player2NewRating +
                ", player1Change=" + player1Change +
                ", player2Change=" + player2Change +
                ", matchResult=" + matchResult +
                ", abuseReductionApplied=" + abuseReductionApplied +
                '}';
    }
}