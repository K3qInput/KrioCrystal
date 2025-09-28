package java.kiro.crystalelo.api;

import java.kiro.crystalelo.CrystalEloPlugin;
import java.kiro.crystalelo.data.PlayerData;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * PlaceholderAPI integration for CrystalElo
 * Provides placeholders for stats and leaderboards
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class PlaceholderAPIHook extends PlaceholderExpansion {

    private final CrystalEloPlugin plugin;

    public PlaceholderAPIHook(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    @NotNull
    public String getIdentifier() {
        return "crystalelo";
    }

    @Override
    @NotNull
    public String getAuthor() {
        return "kiro.java";
    }

    @Override
    @NotNull
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    @Nullable
    public String onPlaceholderRequest(@Nullable Player player, @NotNull String params) {
        if (player == null) return null;

        PlayerData playerData = plugin.getStatsManager().getPlayerStats(player.getUniqueId());
        if (playerData == null) return "N/A";

        switch (params.toLowerCase()) {
            case "elo":
                return String.valueOf(playerData.getElo());
            case "wins":
                return String.valueOf(playerData.getWins());
            case "losses":
                return String.valueOf(playerData.getLosses());
            case "draws":
                return String.valueOf(playerData.getDraws());
            case "matches":
                return String.valueOf(playerData.getMatchesPlayed());
            case "winrate":
                return String.format("%.2f", playerData.getWinRate() * 100);
            case "rank":
                int rank = plugin.getStatsManager().getPlayerEloRank(player.getUniqueId());
                return rank > 0 ? String.valueOf(rank) : "Unranked";
            case "streak":
                return String.valueOf(playerData.getCurrentStreak());
            case "beststreak":
                return String.valueOf(playerData.getBestStreak());
            default:
                // Handle leaderboard placeholders
                if (params.startsWith("top_") && params.contains("_")) {
                    return handleLeaderboardPlaceholder(params);
                }
                return null;
        }
    }

    /**
     * Handle leaderboard placeholders like "top_elo_1_name"
     * 
     * @param params Placeholder parameters
     * @return Placeholder value or null
     */
    @Nullable
    private String handleLeaderboardPlaceholder(@NotNull String params) {
        String[] parts = params.split("_");
        if (parts.length < 4) return null;

        try {
            String type = parts[1]; // elo, wins, winrate
            int position = Integer.parseInt(parts[2]) - 1; // Convert to 0-based index
            String field = parts[3]; // name, elo, wins, etc.

            var leaderboard = switch (type.toLowerCase()) {
                case "elo" -> plugin.getStatsManager().getEloLeaderboard(position + 1);
                case "wins" -> plugin.getStatsManager().getWinsLeaderboard(position + 1);
                case "winrate" -> plugin.getStatsManager().getWinRateLeaderboard(position + 1);
                default -> null;
            };

            if (leaderboard == null || position >= leaderboard.size()) {
                return "N/A";
            }

            PlayerData playerData = leaderboard.get(position);
            return switch (field.toLowerCase()) {
                case "name" -> playerData.getName();
                case "elo" -> String.valueOf(playerData.getElo());
                case "wins" -> String.valueOf(playerData.getWins());
                case "losses" -> String.valueOf(playerData.getLosses());
                case "winrate" -> String.format("%.2f", playerData.getWinRate() * 100);
                case "matches" -> String.valueOf(playerData.getMatchesPlayed());
                default -> "N/A";
            };

        } catch (NumberFormatException e) {
            return null;
        }
    }
}