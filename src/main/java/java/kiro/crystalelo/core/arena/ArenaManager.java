package java.kiro.crystalelo.core.arena;

import java.kiro.crystalelo.CrystalEloPlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;

/**
 * Comprehensive arena management system with synchronous world generation,
 * pre-generation, cleanup, and Crystal PvP kit integration.
 * All Bukkit API operations execute on the main thread for thread safety.
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ArenaManager {

    private final CrystalEloPlugin plugin;
    private final Logger logger;
    
    // Arena storage and management (thread-safe collections)
    private final Map<String, Arena> activeArenas;
    private final Queue<Arena> readyArenas;
    private final Set<String> generatingArenas;
    private final Map<UUID, String> playerArenaMap;
    
    // Configuration and templates
    private final ArenaTemplate arenaTemplate;
    private final CrystalPvPKit crystalPvPKit;
    
    // Tasks and management
    private BukkitTask maintenanceTask;
    private BukkitTask preGenerationTask;
    
    // Configuration values
    private final int preGenerateCount;
    private final boolean preGenerateEnabled;
    private final int cleanupDelay;
    private final int forceCleanup;
    private final boolean autoCleanup;
    private final int maxArenas;
    private final int chunkRadius;

    public ArenaManager(@NotNull CrystalEloPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        
        // Initialize thread-safe collections
        this.activeArenas = new ConcurrentHashMap<>();
        this.readyArenas = new ConcurrentLinkedQueue<>();
        this.generatingArenas = ConcurrentHashMap.newKeySet();
        this.playerArenaMap = new ConcurrentHashMap<>();
        
        // Load configuration and templates
        this.arenaTemplate = new ArenaTemplate(plugin.getConfigManager().getArenasConfig());
        this.crystalPvPKit = new CrystalPvPKit(plugin.getConfigManager().getMainConfig());
        
        // Load configuration values
        this.preGenerateCount = plugin.getConfigManager().getArenasConfig().getInt("management.pre_generate.count", 3);
        this.preGenerateEnabled = plugin.getConfigManager().getArenasConfig().getBoolean("management.pre_generate.enabled", true);
        this.cleanupDelay = plugin.getConfigManager().getArenasConfig().getInt("management.cleanup.delay", 60);
        this.forceCleanup = plugin.getConfigManager().getArenasConfig().getInt("management.cleanup.force_cleanup", 300);
        this.autoCleanup = plugin.getConfigManager().getArenasConfig().getBoolean("management.cleanup.auto_cleanup", true);
        this.maxArenas = plugin.getConfigManager().getArenasConfig().getInt("management.performance.max_arenas", 10);
        this.chunkRadius = plugin.getConfigManager().getArenasConfig().getInt("management.performance.chunk_radius", 2);
        
        logger.info("Arena Manager initialized with synchronous world generation for thread safety");
    }

    /**
     * Assert that we're on the main thread - critical for all Bukkit API operations
     */
    private void assertMainThread(@NotNull String methodName) {
        if (!Bukkit.isPrimaryThread()) {
            String error = methodName + " must be called on main thread only! Current thread: " + Thread.currentThread().getName();
            logger.severe(error);
            throw new IllegalStateException(error);
        }
    }

    /**
     * Create an arena for a match between two players
     * MUST be called on main thread only - completely synchronous
     */
    @NotNull
    public Arena createArena(@NotNull Player player1, @NotNull Player player2) {
        assertMainThread("createArena()");
        
        // Try to get a pre-generated arena first
        Arena readyArena = getReadyArena();
        if (readyArena != null) {
            logger.info("Using pre-generated arena for " + player1.getName() + " vs " + player2.getName());
            setupArenaForMatch(readyArena, player1, player2);
            return readyArena;
        }
        
        // Generate new arena if no ready arena available
        String arenaName = generateArenaName(player1, player2);
        logger.info("Creating new arena: " + arenaName + " for " + player1.getName() + " vs " + player2.getName());
        
        Arena arena = generateArenaSynchronous(arenaName, true);
        if (arena != null) {
            setupArenaForMatch(arena, player1, player2);
        }
        return arena;
    }

    /**
     * Generate a new arena synchronously on main thread
     * This method ALWAYS executes synchronously to ensure thread safety
     */
    @NotNull
    public Arena generateArena(@NotNull String arenaName, boolean forMatch) {
        assertMainThread("generateArena()");
        
        return generateArenaSynchronous(arenaName, forMatch);
    }

    /**
     * Generate arena synchronously - MUST be called on main thread only
     */
    @NotNull
    private Arena generateArenaSynchronous(@NotNull String arenaName, boolean forMatch) {
        assertMainThread("generateArenaSynchronous()");
        
        if (generatingArenas.contains(arenaName) || activeArenas.containsKey(arenaName)) {
            return null;
        }
        
        generatingArenas.add(arenaName);
        String worldName = generateWorldName(arenaName);
        Arena arena = new Arena(arenaName, worldName);
        arena.setState(Arena.ArenaState.GENERATING);
        
        if (!forMatch) {
            activeArenas.put(arenaName, arena);
        }
        
        try {
            // All Bukkit operations happen synchronously on main thread
            World world = generateWorld(worldName);
            configureArena(arena, world);
            finishArenaGeneration(arena, forMatch);
            return arena;
        } catch (Exception e) {
            logger.severe("Failed to generate arena " + arenaName + ": " + e.getMessage());
            cleanupFailedArena(arena);
            return null;
        }
    }

    /**
     * Generate the Bukkit world for an arena
     * MUST be called on main thread only
     */
    private World generateWorld(@NotNull String worldName) {
        assertMainThread("generateWorld()");
        WorldCreator creator = new WorldCreator(worldName);
        creator.environment(arenaTemplate.getEnvironment());
        creator.generateStructures(arenaTemplate.isGenerateStructures());
        
        if (arenaTemplate.getSeed() != 0) {
            creator.seed(arenaTemplate.getSeed());
        }
        
        // Set world type
        switch (arenaTemplate.getWorldType().toLowerCase()) {
            case "flat":
                creator.type(WorldType.FLAT);
                break;
            case "amplified":
                creator.type(WorldType.AMPLIFIED);
                break;
            case "large_biomes":
                creator.type(WorldType.LARGE_BIOMES);
                break;
            default:
                creator.type(WorldType.NORMAL);
                break;
        }
        
        World world = creator.createWorld();
        
        if (world == null) {
            throw new RuntimeException("Failed to create world: " + worldName);
        }
        
        // Set basic world properties
        world.setDifficulty(Difficulty.HARD);
        world.setSpawnFlags(false, false); // No monsters or animals
        world.setKeepSpawnInMemory(false);
        world.setAutoSave(false);
        
        return world;
    }

    /**
     * Configure an arena after world generation
     * MUST be called on main thread only
     */
    private void configureArena(@NotNull Arena arena, @NotNull World world) {
        assertMainThread("configureArena()");
        arena.setWorld(world);
        arena.setState(Arena.ArenaState.CONFIGURING);
        
        // Set world properties
        world.setTime(arenaTemplate.getTime());
        
        // Set weather
        switch (arenaTemplate.getWeather().toLowerCase()) {
            case "rain":
                world.setStorm(true);
                world.setThundering(false);
                break;
            case "thunder":
                world.setStorm(true);
                world.setThundering(true);
                break;
            default:
                world.setStorm(false);
                world.setThundering(false);
                break;
        }
        
        // Generate terrain
        generateTerrain(world);
        
        // Set up spawns
        setupSpawns(arena, world);
        
        // Set up world border
        setupWorldBorder(arena, world);
        
        // Generate arena features
        generateArenaFeatures(world);
        
        // Set arena bounds
        int borderSize = arenaTemplate.getBorderSize();
        arena.setArenaBounds(new BoundingBox(
            -borderSize/2, 0, -borderSize/2,
            borderSize/2, 256, borderSize/2
        ));
        
        logger.info("Configured arena: " + arena.getName());
    }

    /**
     * Generate terrain for the arena
     * MUST be called on main thread only
     */
    private void generateTerrain(@NotNull World world) {
        assertMainThread("generateTerrain()");
        int groundLevel = arenaTemplate.getGroundLevel();
        int thickness = arenaTemplate.getGroundThickness();
        int borderSize = arenaTemplate.getBorderSize();
        
        // Clear area and generate ground
        for (int x = -borderSize/2; x <= borderSize/2; x++) {
            for (int z = -borderSize/2; z <= borderSize/2; z++) {
                // Clear above ground
                for (int y = groundLevel + 1; y <= groundLevel + 50; y++) {
                    world.getBlockAt(x, y, z).setType(Material.AIR);
                }
                
                // Set ground layer
                for (int y = groundLevel - thickness + 1; y <= groundLevel; y++) {
                    world.getBlockAt(x, y, z).setType(arenaTemplate.getGroundMaterial());
                }
                
                // Fill below ground
                for (int y = 0; y < groundLevel - thickness + 1; y++) {
                    world.getBlockAt(x, y, z).setType(arenaTemplate.getFillMaterial());
                }
                
                // Create border
                if (x == -borderSize/2 || x == borderSize/2 || z == -borderSize/2 || z == borderSize/2) {
                    for (int y = groundLevel + 1; y <= groundLevel + 5; y++) {
                        world.getBlockAt(x, y, z).setType(arenaTemplate.getBorderMaterial());
                    }
                }
            }
        }
    }

    /**
     * Set up spawn points for the arena
     */
    private void setupSpawns(@NotNull Arena arena, @NotNull World world) {
        int spawnY = arenaTemplate.getSpawnY();
        int spawnDistance = arenaTemplate.getSpawnDistance();
        int platformSize = arenaTemplate.getPlatformSize();
        
        // Create spawn platforms
        Location spawn1 = new Location(world, -spawnDistance/2, spawnY, 0);
        Location spawn2 = new Location(world, spawnDistance/2, spawnY, 0);
        Location spectatorSpawn = new Location(world, 0, spawnY + 20, 0);
        
        // Generate spawn platforms
        for (Location spawn : Arrays.asList(spawn1, spawn2)) {
            for (int x = -platformSize; x <= platformSize; x++) {
                for (int z = -platformSize; z <= platformSize; z++) {
                    world.getBlockAt(spawn.getBlockX() + x, spawn.getBlockY() - 1, spawn.getBlockZ() + z)
                         .setType(arenaTemplate.getPlatformMaterial());
                }
            }
        }
        
        arena.setSpawn1(spawn1);
        arena.setSpawn2(spawn2);
        arena.setSpectatorSpawn(spectatorSpawn);
    }

    /**
     * Set up world border for the arena
     */
    private void setupWorldBorder(@NotNull Arena arena, @NotNull World world) {
        WorldBorder border = world.getWorldBorder();
        border.setCenter(arenaTemplate.getCenterX(), arenaTemplate.getCenterZ());
        border.setSize(arenaTemplate.getBorderSize());
        border.setDamageAmount(arenaTemplate.getBorderDamage());
        border.setWarningDistance(arenaTemplate.getWarningDistance());
        
        arena.setWorldBorder(border);
    }

    /**
     * Generate arena features (crystals, pillars, walls)
     */
    private void generateArenaFeatures(@NotNull World world) {
        // Generate crystal spawns
        if (arenaTemplate.isCrystalSpawnsEnabled()) {
            for (ArenaTemplate.CrystalSpawn crystalSpawn : arenaTemplate.getCrystalSpawns()) {
                Location loc = new Location(world, crystalSpawn.getX(), crystalSpawn.getY(), crystalSpawn.getZ());
                world.spawnEntity(loc, org.bukkit.entity.EntityType.ENDER_CRYSTAL);
            }
        }
        
        // Generate cover structures
        if (arenaTemplate.isCoverStructuresEnabled()) {
            // Generate pillars
            for (ArenaTemplate.Pillar pillar : arenaTemplate.getPillars()) {
                for (int y = arenaTemplate.getGroundLevel() + 1; y <= arenaTemplate.getGroundLevel() + pillar.getHeight(); y++) {
                    world.getBlockAt(pillar.getX(), y, pillar.getZ()).setType(Material.OBSIDIAN);
                }
            }
            
            // Generate walls
            for (ArenaTemplate.Wall wall : arenaTemplate.getWalls()) {
                int startX = wall.getStartX();
                int startZ = wall.getStartZ();
                int endX = wall.getEndX();
                int endZ = wall.getEndZ();
                
                for (int x = Math.min(startX, endX); x <= Math.max(startX, endX); x++) {
                    for (int z = Math.min(startZ, endZ); z <= Math.max(startZ, endZ); z++) {
                        for (int y = arenaTemplate.getGroundLevel() + 1; y <= arenaTemplate.getGroundLevel() + wall.getHeight(); y++) {
                            world.getBlockAt(x, y, z).setType(Material.OBSIDIAN);
                        }
                    }
                }
            }
        }
    }

    /**
     * Finish arena generation and add to appropriate collections
     */
    private void finishArenaGeneration(@NotNull Arena arena, boolean forMatch) {
        generatingArenas.remove(arena.getName());
        arena.setState(Arena.ArenaState.READY);
        
        if (forMatch) {
            activeArenas.put(arena.getName(), arena);
        } else {
            readyArenas.offer(arena);
        }
        
        logger.info("Arena generation completed: " + arena.getName());
    }

    /**
     * Setup arena for a specific match
     */
    private void setupArenaForMatch(@NotNull Arena arena, @NotNull Player player1, @NotNull Player player2) {
        arena.setState(Arena.ArenaState.IN_USE);
        arena.addPlayer(player1);
        arena.addPlayer(player2);
        arena.setMatchId(UUID.randomUUID().toString());
        arena.setMatchStartTime(System.currentTimeMillis());
        
        // Map players to arena
        playerArenaMap.put(player1.getUniqueId(), arena.getName());
        playerArenaMap.put(player2.getUniqueId(), arena.getName());
        
        // Add to active arenas if not already there
        activeArenas.put(arena.getName(), arena);
        
        // Teleport players to spawns
        arena.teleportToSpawn1(player1);
        arena.teleportToSpawn2(player2);
        
        // Give Crystal PvP kits
        crystalPvPKit.giveKit(player1);
        crystalPvPKit.giveKit(player2);
        
        logger.info("Set up arena " + arena.getName() + " for match between " + player1.getName() + " and " + player2.getName());
    }

    /**
     * Get a ready arena from the pre-generated pool
     */
    @Nullable
    private Arena getReadyArena() {
        return readyArenas.poll();
    }

    /**
     * Clean up an arena after a match
     */
    public void cleanupArena(@NotNull Arena arena) {
        assertMainThread("cleanupArena()");
        arena.setState(Arena.ArenaState.CLEANING);
        arena.setBeingCleaned(true);
        
        logger.info("Starting cleanup for arena: " + arena.getName());
        
        // Remove players from arena mapping
        for (UUID playerId : arena.getPlayers()) {
            playerArenaMap.remove(playerId);
        }
        for (UUID spectatorId : arena.getSpectators()) {
            playerArenaMap.remove(spectatorId);
        }
        
        // Clear arena data
        arena.clearAllParticipants();
        
        // Schedule delayed cleanup
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            finishArenaCleanup(arena);
        }, cleanupDelay * 20L); // Convert seconds to ticks
    }

    /**
     * Finish arena cleanup and decide whether to reuse or delete
     */
    private void finishArenaCleanup(@NotNull Arena arena) {
        try {
            World world = arena.getWorld();
            if (world != null) {
                // Clear entities
                world.getEntities().forEach(entity -> {
                    if (entity.getType() != org.bukkit.entity.EntityType.PLAYER) {
                        entity.remove();
                    }
                });
                
                // Reset arena for reuse
                resetArenaForReuse(arena);
                
                // Add back to ready pool if under limit
                if (readyArenas.size() < preGenerateCount) {
                    arena.setState(Arena.ArenaState.READY);
                    arena.setBeingCleaned(false);
                    readyArenas.offer(arena);
                    logger.info("Arena " + arena.getName() + " cleaned and ready for reuse");
                    return;
                }
            }
            
            // Delete arena if not needed
            deleteArena(arena);
            
        } catch (Exception e) {
            logger.severe("Error during arena cleanup: " + e.getMessage());
            deleteArena(arena);
        }
    }

    /**
     * Reset arena for reuse
     */
    private void resetArenaForReuse(@NotNull Arena arena) {
        if (arena.getWorld() != null) {
            // Regenerate terrain and features
            generateTerrain(arena.getWorld());
            generateArenaFeatures(arena.getWorld());
            
            // Reset world properties
            arena.getWorld().setTime(arenaTemplate.getTime());
            arena.getWorld().setStorm(false);
            arena.getWorld().setThundering(false);
        }
    }

    /**
     * Delete an arena and its world
     */
    public void deleteArena(@NotNull Arena arena) {
        assertMainThread("deleteArena()");
        String arenaName = arena.getName();
        
        try {
            // Remove from collections
            activeArenas.remove(arenaName);
            readyArenas.remove(arena);
            
            // Unload and delete world
            World world = arena.getWorld();
            if (world != null) {
                // Teleport any remaining players
                world.getPlayers().forEach(player -> {
                    player.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
                });
                
                // Unload world
                Bukkit.unloadWorld(world, false);
                
                // Delete world folder
                deleteWorldFolder(world.getWorldFolder());
            }
            
            logger.info("Deleted arena: " + arenaName);
            
        } catch (Exception e) {
            logger.severe("Error deleting arena " + arenaName + ": " + e.getMessage());
        }
    }

    /**
     * Delete world folder recursively
     */
    private void deleteWorldFolder(@NotNull File worldFolder) {
        if (worldFolder.exists()) {
            File[] files = worldFolder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteWorldFolder(file);
                    } else {
                        file.delete();
                    }
                }
            }
            worldFolder.delete();
        }
    }

    /**
     * Clean up failed arena generation
     */
    private void cleanupFailedArena(@NotNull Arena arena) {
        generatingArenas.remove(arena.getName());
        arena.setState(Arena.ArenaState.ERROR);
        deleteArena(arena);
    }

    /**
     * Start arena maintenance tasks
     */
    public void startMaintenanceTask() {
        // Main maintenance task - runs every 30 seconds
        maintenanceTask = new BukkitRunnable() {
            @Override
            public void run() {
                try {
                    performMaintenance();
                } catch (Exception e) {
                    logger.severe("Error in arena maintenance task: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }.runTaskTimer(plugin, 0L, 600L); // 30 seconds
        
        // Pre-generation task - runs every 60 seconds
        if (preGenerateEnabled) {
            preGenerationTask = new BukkitRunnable() {
                @Override
                public void run() {
                    try {
                        maintainPreGeneratedArenas();
                    } catch (Exception e) {
                        logger.severe("Error in pre-generation task: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            }.runTaskTimer(plugin, 100L, 1200L); // 60 seconds
        }
        
        logger.info("Arena maintenance tasks started");
    }

    /**
     * Perform regular arena maintenance
     */
    private void performMaintenance() {
        assertMainThread("performMaintenance()");
        long currentTime = System.currentTimeMillis();
        
        // Force cleanup old arenas
        List<Arena> toCleanup = new ArrayList<>();
        for (Arena arena : activeArenas.values()) {
            if (arena.isEmpty() && !arena.isBeingCleaned()) {
                long idleTime = currentTime - arena.getLastUsed();
                if (idleTime > (forceCleanup * 1000L)) {
                    toCleanup.add(arena);
                }
            }
        }
        
        for (Arena arena : toCleanup) {
            logger.info("Force cleaning up idle arena: " + arena.getName());
            cleanupArena(arena);
        }
        
        // Log statistics
        logger.info("Arena Statistics - Active: " + activeArenas.size() + 
                   ", Ready: " + readyArenas.size() + 
                   ", Generating: " + generatingArenas.size());
    }

    /**
     * Maintain pre-generated arena pool
     */
    private void maintainPreGeneratedArenas() {
        assertMainThread("maintainPreGeneratedArenas()");
        
        int needed = preGenerateCount - readyArenas.size();
        if (needed > 0 && (activeArenas.size() + readyArenas.size() + generatingArenas.size()) < maxArenas) {
            for (int i = 0; i < needed; i++) {
                String arenaName = "pregenerated_" + System.currentTimeMillis() + "_" + i;
                generateArena(arenaName, false);
            }
            logger.info("Started pre-generation of " + needed + " arenas");
        }
    }

    /**
     * Shutdown the arena manager
     */
    public void shutdown() {
        logger.info("Shutting down Arena Manager...");
        
        // Cancel tasks
        if (maintenanceTask != null) {
            maintenanceTask.cancel();
        }
        if (preGenerationTask != null) {
            preGenerationTask.cancel();
        }
        
        // Clean up all arenas
        for (Arena arena : new ArrayList<>(activeArenas.values())) {
            deleteArena(arena);
        }
        
        for (Arena arena : new ArrayList<>(readyArenas)) {
            deleteArena(arena);
        }
        readyArenas.clear();
        
        activeArenas.clear();
        playerArenaMap.clear();
        generatingArenas.clear();
        
        logger.info("Arena Manager shutdown complete");
    }

    // Utility methods
    private String generateArenaName(@NotNull Player player1, @NotNull Player player2) {
        return "match_" + player1.getName() + "_vs_" + player2.getName() + "_" + System.currentTimeMillis();
    }
    
    private String generateWorldName(@NotNull String arenaName) {
        return "crystalelo_" + arenaName.toLowerCase().replaceAll("[^a-z0-9_]", "_");
    }

    // Getters for external access
    @Nullable
    public Arena getPlayerArena(@NotNull Player player) {
        String arenaName = playerArenaMap.get(player.getUniqueId());
        return arenaName != null ? activeArenas.get(arenaName) : null;
    }

    @NotNull
    public Collection<Arena> getActiveArenas() {
        return new ArrayList<>(activeArenas.values());
    }

    public int getActiveArenaCount() {
        return activeArenas.size();
    }

    public int getReadyArenaCount() {
        synchronized (readyArenas) {
            return readyArenas.size();
        }
    }

    public int getGeneratingArenaCount() {
        return generatingArenas.size();
    }

    @NotNull
    public CrystalPvPKit getCrystalPvPKit() {
        return crystalPvPKit;
    }

    @NotNull
    public ArenaTemplate getArenaTemplate() {
        return arenaTemplate;
    }
}