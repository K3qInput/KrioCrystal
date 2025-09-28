package java.kiro.crystalelo;

import java.kiro.crystalelo.api.PlaceholderAPIHook;
import java.kiro.crystalelo.commands.CommandManager;
import java.kiro.crystalelo.config.ConfigManager;
import java.kiro.crystalelo.core.arena.ArenaManager;
import java.kiro.crystalelo.core.elo.EloManager;
import java.kiro.crystalelo.core.match.MatchManager;
import java.kiro.crystalelo.core.queue.QueueManager;
import java.kiro.crystalelo.core.season.SeasonManager;
import java.kiro.crystalelo.core.spectator.SpectatorManager;
import java.kiro.crystalelo.core.stats.StatsManager;
import java.kiro.crystalelo.database.DatabaseManager;
import java.kiro.crystalelo.discord.DiscordManager;
import java.kiro.crystalelo.gui.GuiManager;
import java.kiro.crystalelo.listeners.ListenerManager;
import java.kiro.crystalelo.utils.MessageUtils;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.logging.Logger;

/**
 * Main plugin class for CrystalElo
 * Professional Crystal PvP Elo Rating and Matchmaking System
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CrystalEloPlugin extends JavaPlugin {

    private static CrystalEloPlugin instance;
    private Logger pluginLogger;

    // Core managers
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private EloManager eloManager;
    private QueueManager queueManager;
    private MatchManager matchManager;
    private ArenaManager arenaManager;
    private StatsManager statsManager;
    private SeasonManager seasonManager;
    private SpectatorManager spectatorManager;

    // GUI and UI
    private GuiManager guiManager;
    private MessageUtils messageUtils;

    // External integrations
    private DiscordManager discordManager;
    private PlaceholderAPIHook placeholderAPIHook;

    // Internal managers
    private CommandManager commandManager;
    private ListenerManager listenerManager;

    @Override
    public void onLoad() {
        instance = this;
        pluginLogger = getLogger();
        
        pluginLogger.info("Loading CrystalElo v" + getDescription().getVersion() + "...");
    }

    @Override
    public void onEnable() {
        long startTime = System.currentTimeMillis();
        
        try {
            // Initialize core components
            initializeCore();
            
            // Initialize managers
            initializeManagers();
            
            // Initialize external integrations
            initializeIntegrations();
            
            // Register commands and listeners
            registerCommandsAndListeners();
            
            // Post-initialization tasks
            postInitialization();
            
            long loadTime = System.currentTimeMillis() - startTime;
            pluginLogger.info("CrystalElo v" + getDescription().getVersion() + " has been enabled successfully! (" + loadTime + "ms)");
            
        } catch (Exception e) {
            pluginLogger.severe("Failed to enable CrystalElo: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        pluginLogger.info("Disabling CrystalElo v" + getDescription().getVersion() + "...");
        
        try {
            // Shutdown components in reverse order
            shutdownIntegrations();
            shutdownManagers();
            shutdownCore();
            
            pluginLogger.info("CrystalElo has been disabled successfully!");
            
        } catch (Exception e) {
            pluginLogger.severe("Error occurred while disabling CrystalElo: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Initialize core components
     */
    private void initializeCore() {
        pluginLogger.info("Initializing core components...");
        
        // Configuration manager (must be first)
        configManager = new ConfigManager(this);
        configManager.loadConfigurations();
        
        // Message utilities
        messageUtils = new MessageUtils(this);
        
        // Database manager
        databaseManager = new DatabaseManager(this);
        databaseManager.initialize();
    }

    /**
     * Initialize all managers
     */
    private void initializeManagers() {
        pluginLogger.info("Initializing managers...");
        
        // Core gameplay managers
        eloManager = new EloManager(this);
        statsManager = new StatsManager(this);
        seasonManager = new SeasonManager(this);
        arenaManager = new ArenaManager(this);
        queueManager = new QueueManager(this);
        matchManager = new MatchManager(this);
        spectatorManager = new SpectatorManager(this);
        
        // UI managers
        guiManager = new GuiManager(this);
        
        // Internal managers
        listenerManager = new ListenerManager(this);
        commandManager = new CommandManager(this);
    }

    /**
     * Initialize external integrations
     */
    private void initializeIntegrations() {
        pluginLogger.info("Initializing external integrations...");
        
        // Discord integration
        discordManager = new DiscordManager(this);
        discordManager.initialize();
        
        // PlaceholderAPI integration
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            placeholderAPIHook = new PlaceholderAPIHook(this);
            placeholderAPIHook.register();
            pluginLogger.info("PlaceholderAPI integration enabled!");
        }
    }

    /**
     * Register commands and listeners
     */
    private void registerCommandsAndListeners() {
        pluginLogger.info("Registering commands and listeners...");
        
        commandManager.registerCommands();
        listenerManager.registerListeners();
    }

    /**
     * Post-initialization tasks
     */
    private void postInitialization() {
        // Load existing data
        statsManager.loadStats();
        seasonManager.loadCurrentSeason();
        
        // Start scheduled tasks
        seasonManager.startSeasonTask();
        queueManager.startQueueTask();
        arenaManager.startMaintenanceTask();
        
        // Send startup notification to Discord
        if (discordManager.isEnabled()) {
            discordManager.sendStartupNotification();
        }
    }

    /**
     * Shutdown external integrations
     */
    private void shutdownIntegrations() {
        if (placeholderAPIHook != null) {
            placeholderAPIHook.unregister();
        }
        
        if (discordManager != null) {
            discordManager.shutdown();
        }
    }

    /**
     * Shutdown all managers
     */
    private void shutdownManagers() {
        // Cancel all matches in progress
        if (matchManager != null) {
            matchManager.shutdown();
        }
        
        // Clear queue
        if (queueManager != null) {
            queueManager.shutdown();
        }
        
        // Close all GUIs
        if (guiManager != null) {
            guiManager.shutdown();
        }
        
        // Save all statistics
        if (statsManager != null) {
            statsManager.saveAllStats();
        }
        
        // Clean up arenas
        if (arenaManager != null) {
            arenaManager.shutdown();
        }
        
        // Save season data
        if (seasonManager != null) {
            seasonManager.saveCurrentSeason();
        }
    }

    /**
     * Shutdown core components
     */
    private void shutdownCore() {
        // Close database connections
        if (databaseManager != null) {
            databaseManager.shutdown();
        }
    }

    // Getters for managers
    @NotNull
    public static CrystalEloPlugin getInstance() {
        return instance;
    }

    @NotNull
    public ConfigManager getConfigManager() {
        return configManager;
    }

    @NotNull
    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    @NotNull
    public EloManager getEloManager() {
        return eloManager;
    }

    @NotNull
    public QueueManager getQueueManager() {
        return queueManager;
    }

    @NotNull
    public MatchManager getMatchManager() {
        return matchManager;
    }

    @NotNull
    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    @NotNull
    public StatsManager getStatsManager() {
        return statsManager;
    }

    @NotNull
    public SeasonManager getSeasonManager() {
        return seasonManager;
    }

    @NotNull
    public SpectatorManager getSpectatorManager() {
        return spectatorManager;
    }

    @NotNull
    public GuiManager getGuiManager() {
        return guiManager;
    }

    @NotNull
    public MessageUtils getMessageUtils() {
        return messageUtils;
    }

    @NotNull
    public DiscordManager getDiscordManager() {
        return discordManager;
    }

    public PlaceholderAPIHook getPlaceholderAPIHook() {
        return placeholderAPIHook;
    }

    @NotNull
    public CommandManager getCommandManager() {
        return commandManager;
    }

    @NotNull
    public ListenerManager getListenerManager() {
        return listenerManager;
    }
}