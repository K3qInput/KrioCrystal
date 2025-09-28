package java.kiro.crystalelo.core.elo;

/**
 * Represents the result of a match for Elo calculations
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public enum MatchResult {
    
    /**
     * Player 1 won the match
     */
    WIN(1.0, 0.0),
    
    /**
     * Player 1 lost the match (Player 2 won)
     */
    LOSS(0.0, 1.0),
    
    /**
     * The match was a draw
     */
    DRAW(0.5, 0.5);

    private final double player1Score;
    private final double player2Score;

    MatchResult(double player1Score, double player2Score) {
        this.player1Score = player1Score;
        this.player2Score = player2Score;
    }

    /**
     * Get the score for player 1 in this result
     * 
     * @return Player 1's score (0.0 = loss, 0.5 = draw, 1.0 = win)
     */
    public double getPlayer1Score() {
        return player1Score;
    }

    /**
     * Get the score for player 2 in this result
     * 
     * @return Player 2's score (0.0 = loss, 0.5 = draw, 1.0 = win)
     */
    public double getPlayer2Score() {
        return player2Score;
    }

    /**
     * Get the reverse of this result (from player 2's perspective)
     * 
     * @return Reversed match result
     */
    public MatchResult reverse() {
        switch (this) {
            case WIN:
                return LOSS;
            case LOSS:
                return WIN;
            case DRAW:
            default:
                return DRAW;
        }
    }

    /**
     * Check if this result represents a decisive outcome (not a draw)
     * 
     * @return True if the match had a winner and loser
     */
    public boolean isDecisive() {
        return this != DRAW;
    }

    /**
     * Get a human-readable description of this result
     * 
     * @return Formatted result description
     */
    public String getDescription() {
        switch (this) {
            case WIN:
                return "Victory";
            case LOSS:
                return "Defeat";
            case DRAW:
                return "Draw";
            default:
                return "Unknown";
        }
    }
}