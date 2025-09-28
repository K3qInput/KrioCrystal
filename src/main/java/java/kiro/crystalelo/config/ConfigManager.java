package java.kiro.crystalelo.config;

import java.kiro.crystalelo.CrystalEloPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

/**
 * Manages all configuration files for the plugin
 * Handles loading, saving, and accessing configuration values
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ConfigManager {

    private final CrystalEloPlugin plugin;
    private final Logger logger;
    
    // Configuration files
    private FileConfiguration mainConfig;
    private FileConfiguration messagesConfig;
    private FileConfiguration arenasConfig;
    private FileConfiguration statisticsConfig;

    // File objects
    private File messagesFile;
    private File arenasFile;
    private File statisticsFile;

    public ConfigManager(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    /**
     * Load all configuration files
     */
    public void loadConfigurations() {
        logger.info("Loading configuration files...");
        
        // Save default config.yml
        plugin.saveDefaultConfig();
        mainConfig = plugin.getConfig();
        
        // Load custom config files
        loadMessagesConfig();
        loadArenasConfig();
        loadStatisticsConfig();
        
        // Set default values if not present
        setDefaultValues();
        
        logger.info("Configuration files loaded successfully!");
    }

    /**
     * Reload all configuration files
     */
    public void reloadConfigurations() {
        logger.info("Reloading configuration files...");
        
        plugin.reloadConfig();
        mainConfig = plugin.getConfig();
        
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
        arenasConfig = YamlConfiguration.loadConfiguration(arenasFile);
        statisticsConfig = YamlConfiguration.loadConfiguration(statisticsFile);
        
        logger.info("Configuration files reloaded successfully!");
    }

    /**
     * Load messages configuration
     */
    private void loadMessagesConfig() {
        messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
    }

    /**
     * Load arenas configuration
     */
    private void loadArenasConfig() {
        arenasFile = new File(plugin.getDataFolder(), "arenas.yml");
        if (!arenasFile.exists()) {
            plugin.saveResource("arenas.yml", false);
        }
        arenasConfig = YamlConfiguration.loadConfiguration(arenasFile);
    }

    /**
     * Load statistics configuration
     */
    private void loadStatisticsConfig() {
        statisticsFile = new File(plugin.getDataFolder(), "statistics.yml");
        if (!statisticsFile.exists()) {
            try {
                statisticsFile.createNewFile();
            } catch (IOException e) {
                logger.severe("Could not create statistics.yml: " + e.getMessage());
            }
        }
        statisticsConfig = YamlConfiguration.loadConfiguration(statisticsFile);
    }

    /**
     * Set default configuration values
     */
    private void setDefaultValues() {
        // Main config defaults
        if (!mainConfig.contains("elo.default-rating")) {
            mainConfig.set("elo.default-rating", 1000);
        }
        if (!mainConfig.contains("elo.k-factor")) {
            mainConfig.set("elo.k-factor", 32);
        }
        if (!mainConfig.contains("elo.minimum-rating")) {
            mainConfig.set("elo.minimum-rating", 0);
        }
        if (!mainConfig.contains("elo.maximum-rating")) {
            mainConfig.set("elo.maximum-rating", 3000);
        }
        
        // Queue settings
        if (!mainConfig.contains("queue.max-wait-time")) {
            mainConfig.set("queue.max-wait-time", 300); // 5 minutes
        }
        if (!mainConfig.contains("queue.elo-range-initial")) {
            mainConfig.set("queue.elo-range-initial", 50);
        }
        if (!mainConfig.contains("queue.elo-range-expansion")) {
            mainConfig.set("queue.elo-range-expansion", 25);
        }
        if (!mainConfig.contains("queue.expansion-interval")) {
            mainConfig.set("queue.expansion-interval", 30); // 30 seconds
        }
        
        // Match settings
        if (!mainConfig.contains("match.countdown-duration")) {
            mainConfig.set("match.countdown-duration", 5);
        }
        if (!mainConfig.contains("match.max-duration")) {
            mainConfig.set("match.max-duration", 600); // 10 minutes
        }
        if (!mainConfig.contains("match.draw-cooldown")) {
            mainConfig.set("match.draw-cooldown", 30);
        }
        
        // Arena settings
        if (!mainConfig.contains("arena.world-border-size")) {
            mainConfig.set("arena.world-border-size", 100);
        }
        if (!mainConfig.contains("arena.spawn-radius")) {
            mainConfig.set("arena.spawn-radius", 20);
        }
        if (!mainConfig.contains("arena.cleanup-delay")) {
            mainConfig.set("arena.cleanup-delay", 60); // 1 minute
        }
        
        // Season settings
        if (!mainConfig.contains("season.enabled")) {
            mainConfig.set("season.enabled", true);
        }
        if (!mainConfig.contains("season.duration-days")) {
            mainConfig.set("season.duration-days", 30);
        }
        if (!mainConfig.contains("season.reset-rewards.enabled")) {
            mainConfig.set("season.reset-rewards.enabled", true);
        }
        
        // Discord settings
        if (!mainConfig.contains("discord.enabled")) {
            mainConfig.set("discord.enabled", false);
        }
        if (!mainConfig.contains("discord.webhook-url")) {
            mainConfig.set("discord.webhook-url", "");
        }
        if (!mainConfig.contains("discord.match-results")) {
            mainConfig.set("discord.match-results", true);
        }
        if (!mainConfig.contains("discord.leaderboard-updates")) {
            mainConfig.set("discord.leaderboard-updates", false);
        }
        if (!mainConfig.contains("discord.milestones")) {
            mainConfig.set("discord.milestones", true);
        }
        
        // Anti-abuse settings
        if (!mainConfig.contains("anti-abuse.enabled")) {
            mainConfig.set("anti-abuse.enabled", true);
        }
        if (!mainConfig.contains("anti-abuse.same-player-matches")) {
            mainConfig.set("anti-abuse.same-player-matches", 3);
        }
        if (!mainConfig.contains("anti-abuse.elo-reduction-factor")) {
            mainConfig.set("anti-abuse.elo-reduction-factor", 0.5);
        }
        if (!mainConfig.contains("anti-abuse.reset-interval-hours")) {
            mainConfig.set("anti-abuse.reset-interval-hours", 24);
        }
        
        // Database settings
        if (!mainConfig.contains("database.type")) {
            mainConfig.set("database.type", "sqlite");
        }
        if (!mainConfig.contains("database.sqlite.file")) {
            mainConfig.set("database.sqlite.file", "crystalelo.db");
        }
        
        plugin.saveConfig();
    }

    /**
     * Save configuration file
     */
    public void saveConfig(@NotNull String configName) {
        try {
            switch (configName.toLowerCase()) {
                case "messages":
                    messagesConfig.save(messagesFile);
                    break;
                case "arenas":
                    arenasConfig.save(arenasFile);
                    break;
                case "statistics":
                    statisticsConfig.save(statisticsFile);
                    break;
                default:
                    plugin.saveConfig();
                    break;
            }
        } catch (IOException e) {
            logger.severe("Could not save " + configName + ".yml: " + e.getMessage());
        }
    }

    // Getter methods for configuration access
    @NotNull
    public FileConfiguration getMainConfig() {
        return mainConfig;
    }

    @NotNull
    public FileConfiguration getMessagesConfig() {
        return messagesConfig;
    }

    @NotNull
    public FileConfiguration getArenasConfig() {
        return arenasConfig;
    }

    @NotNull
    public FileConfiguration getStatisticsConfig() {
        return statisticsConfig;
    }

    // Convenience methods for common config values
    public int getDefaultElo() {
        return mainConfig.getInt("elo.default-rating", 1000);
    }

    public int getKFactor() {
        return mainConfig.getInt("elo.k-factor", 32);
    }

    public int getMinimumElo() {
        return mainConfig.getInt("elo.minimum-rating", 0);
    }

    public int getMaximumElo() {
        return mainConfig.getInt("elo.maximum-rating", 3000);
    }

    public int getMaxWaitTime() {
        return mainConfig.getInt("queue.max-wait-time", 300);
    }

    public int getInitialEloRange() {
        return mainConfig.getInt("queue.elo-range-initial", 50);
    }

    public int getEloRangeExpansion() {
        return mainConfig.getInt("queue.elo-range-expansion", 25);
    }

    public int getExpansionInterval() {
        return mainConfig.getInt("queue.expansion-interval", 30);
    }

    public int getCountdownDuration() {
        return mainConfig.getInt("match.countdown-duration", 5);
    }

    public int getMaxMatchDuration() {
        return mainConfig.getInt("match.max-duration", 600);
    }

    public boolean isDiscordEnabled() {
        return mainConfig.getBoolean("discord.enabled", false);
    }

    public String getDiscordWebhookUrl() {
        return mainConfig.getString("discord.webhook-url", "");
    }

    public boolean isAntiAbuseEnabled() {
        return mainConfig.getBoolean("anti-abuse.enabled", true);
    }

    public int getSamePlayerMatchLimit() {
        return mainConfig.getInt("anti-abuse.same-player-matches", 3);
    }

    public double getEloReductionFactor() {
        return mainConfig.getDouble("anti-abuse.elo-reduction-factor", 0.5);
    }

    public boolean isSeasonEnabled() {
        return mainConfig.getBoolean("season.enabled", true);
    }

    public int getSeasonDurationDays() {
        return mainConfig.getInt("season.duration-days", 30);
    }
}