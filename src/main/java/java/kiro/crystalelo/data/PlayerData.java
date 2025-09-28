package java.kiro.crystalelo.data;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Represents a player's data including Elo rating and statistics
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class PlayerData {

    private final UUID uuid;
    private final String name;
    private int elo;
    private int wins;
    private int losses;
    private int draws;
    private int matchesPlayed;
    private double averageWaitTime;
    private long longestMatch;
    private long fastestWin;
    private int currentStreak;
    private int bestStreak;
    private long lastPlayed;
    private boolean inQueue;
    private boolean inMatch;

    public PlayerData(@NotNull UUID uuid, @NotNull String name) {
        this.uuid = uuid;
        this.name = name;
        this.elo = 1000; // Default Elo
        this.wins = 0;
        this.losses = 0;
        this.draws = 0;
        this.matchesPlayed = 0;
        this.averageWaitTime = 0.0;
        this.longestMatch = 0;
        this.fastestWin = 0;
        this.currentStreak = 0;
        this.bestStreak = 0;
        this.lastPlayed = System.currentTimeMillis();
        this.inQueue = false;
        this.inMatch = false;
    }

    public PlayerData(@NotNull UUID uuid, @NotNull String name, int elo, int wins, int losses, int draws) {
        this(uuid, name);
        this.elo = elo;
        this.wins = wins;
        this.losses = losses;
        this.draws = draws;
        this.matchesPlayed = wins + losses + draws;
    }

    @NotNull
    public UUID getUuid() {
        return uuid;
    }

    @NotNull
    public String getName() {
        return name;
    }

    public int getElo() {
        return elo;
    }

    public void setElo(int elo) {
        this.elo = elo;
    }

    public int getWins() {
        return wins;
    }

    public void setWins(int wins) {
        this.wins = wins;
        updateMatchesPlayed();
    }

    public void addWin() {
        this.wins++;
        this.currentStreak = Math.max(0, currentStreak) + 1;
        this.bestStreak = Math.max(bestStreak, currentStreak);
        updateMatchesPlayed();
    }

    public int getLosses() {
        return losses;
    }

    public void setLosses(int losses) {
        this.losses = losses;
        updateMatchesPlayed();
    }

    public void addLoss() {
        this.losses++;
        this.currentStreak = Math.min(0, currentStreak) - 1;
        updateMatchesPlayed();
    }

    public int getDraws() {
        return draws;
    }

    public void setDraws(int draws) {
        this.draws = draws;
        updateMatchesPlayed();
    }

    public void addDraw() {
        this.draws++;
        this.currentStreak = 0;
        updateMatchesPlayed();
    }

    public int getMatchesPlayed() {
        return matchesPlayed;
    }

    private void updateMatchesPlayed() {
        this.matchesPlayed = wins + losses + draws;
    }

    public double getWinRate() {
        if (matchesPlayed == 0) return 0.0;
        return (double) wins / matchesPlayed;
    }

    public double getAverageWaitTime() {
        return averageWaitTime;
    }

    public void setAverageWaitTime(double averageWaitTime) {
        this.averageWaitTime = averageWaitTime;
    }

    public long getLongestMatch() {
        return longestMatch;
    }

    public void setLongestMatch(long longestMatch) {
        this.longestMatch = Math.max(this.longestMatch, longestMatch);
    }

    public long getFastestWin() {
        return fastestWin;
    }

    public void setFastestWin(long fastestWin) {
        if (this.fastestWin == 0 || fastestWin < this.fastestWin) {
            this.fastestWin = fastestWin;
        }
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public void setCurrentStreak(int currentStreak) {
        this.currentStreak = currentStreak;
    }

    public int getBestStreak() {
        return bestStreak;
    }

    public void setBestStreak(int bestStreak) {
        this.bestStreak = bestStreak;
    }

    public long getLastPlayed() {
        return lastPlayed;
    }

    public void setLastPlayed(long lastPlayed) {
        this.lastPlayed = lastPlayed;
    }

    public void updateLastPlayed() {
        this.lastPlayed = System.currentTimeMillis();
    }

    public boolean isInQueue() {
        return inQueue;
    }

    public void setInQueue(boolean inQueue) {
        this.inQueue = inQueue;
    }

    public boolean isInMatch() {
        return inMatch;
    }

    public void setInMatch(boolean inMatch) {
        this.inMatch = inMatch;
    }

    public boolean isActive() {
        return inQueue || inMatch;
    }

    /**
     * Check if player is inactive (hasn't played in X days)
     */
    public boolean isInactive(int days) {
        long daysInMs = days * 24L * 60L * 60L * 1000L;
        return (System.currentTimeMillis() - lastPlayed) > daysInMs;
    }

    @Override
    public String toString() {
        return "PlayerData{" +
                "uuid=" + uuid +
                ", name='" + name + '\'' +
                ", elo=" + elo +
                ", wins=" + wins +
                ", losses=" + losses +
                ", draws=" + draws +
                ", winRate=" + String.format("%.2f", getWinRate() * 100) + "%" +
                '}';
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PlayerData that = (PlayerData) obj;
        return uuid.equals(that.uuid);
    }

    @Override
    public int hashCode() {
        return uuid.hashCode();
    }
}