package java.kiro.crystalelo.core.arena;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Represents a Crystal PvP match arena with world management and spawn handling
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class Arena {

    private final String name;
    private final String worldName;
    private final long creationTime;
    private final UUID arenaId;
    
    // World and arena properties
    private World world;
    private Location spawn1;
    private Location spawn2;
    private Location spectatorSpawn;
    private WorldBorder worldBorder;
    private BoundingBox arenaBounds;
    
    // Arena state
    private ArenaState state;
    private final Set<UUID> players;
    private final Set<UUID> spectators;
    private long lastUsed;
    private boolean isBeingCleaned;
    
    // Match data
    private String matchId;
    private long matchStartTime;
    private long matchEndTime;

    public Arena(@NotNull String name, @NotNull String worldName) {
        this.name = name;
        this.worldName = worldName;
        this.creationTime = System.currentTimeMillis();
        this.arenaId = UUID.randomUUID();
        this.state = ArenaState.GENERATING;
        this.players = ConcurrentHashMap.newKeySet();
        this.spectators = ConcurrentHashMap.newKeySet();
        this.lastUsed = creationTime;
        this.isBeingCleaned = false;
    }

    /**
     * Assert that we're on the main thread - critical for all Bukkit API operations
     */
    private void assertMainThread(@NotNull String methodName) {
        if (!Bukkit.isPrimaryThread()) {
            String error = methodName + " must be called on main thread only! Current thread: " + Thread.currentThread().getName();
            throw new IllegalStateException(error);
        }
    }

    // Getters and setters
    @NotNull
    public String getName() {
        return name;
    }

    @NotNull
    public String getWorldName() {
        return worldName;
    }

    @NotNull
    public UUID getArenaId() {
        return arenaId;
    }

    public long getCreationTime() {
        return creationTime;
    }

    public long getLastUsed() {
        return lastUsed;
    }

    public void updateLastUsed() {
        this.lastUsed = System.currentTimeMillis();
    }

    @Nullable
    public World getWorld() {
        return world;
    }

    public void setWorld(@NotNull World world) {
        this.world = world;
    }

    @NotNull
    public ArenaState getState() {
        return state;
    }

    public void setState(@NotNull ArenaState state) {
        this.state = state;
    }

    @Nullable
    public Location getSpawn1() {
        return spawn1 != null ? spawn1.clone() : null;
    }

    public void setSpawn1(@NotNull Location spawn1) {
        this.spawn1 = spawn1.clone();
    }

    @Nullable
    public Location getSpawn2() {
        return spawn2 != null ? spawn2.clone() : null;
    }

    public void setSpawn2(@NotNull Location spawn2) {
        this.spawn2 = spawn2.clone();
    }

    @Nullable
    public Location getSpectatorSpawn() {
        return spectatorSpawn != null ? spectatorSpawn.clone() : null;
    }

    public void setSpectatorSpawn(@NotNull Location spectatorSpawn) {
        this.spectatorSpawn = spectatorSpawn.clone();
    }

    @Nullable
    public WorldBorder getWorldBorder() {
        return worldBorder;
    }

    public void setWorldBorder(@Nullable WorldBorder worldBorder) {
        this.worldBorder = worldBorder;
    }

    @Nullable
    public BoundingBox getArenaBounds() {
        return arenaBounds;
    }

    public void setArenaBounds(@NotNull BoundingBox arenaBounds) {
        this.arenaBounds = arenaBounds;
    }

    // Player management
    public void addPlayer(@NotNull Player player) {
        players.add(player.getUniqueId());
        updateLastUsed();
    }

    public void removePlayer(@NotNull Player player) {
        players.remove(player.getUniqueId());
        updateLastUsed();
    }

    public boolean hasPlayer(@NotNull Player player) {
        return players.contains(player.getUniqueId());
    }

    @NotNull
    public Set<UUID> getPlayers() {
        return new HashSet<>(players);
    }

    public int getPlayerCount() {
        return players.size();
    }

    // Spectator management
    public void addSpectator(@NotNull Player spectator) {
        spectators.add(spectator.getUniqueId());
        updateLastUsed();
    }

    public void removeSpectator(@NotNull Player spectator) {
        spectators.remove(spectator.getUniqueId());
        updateLastUsed();
    }

    public boolean hasSpectator(@NotNull Player spectator) {
        return spectators.contains(spectator.getUniqueId());
    }

    @NotNull
    public Set<UUID> getSpectators() {
        return new HashSet<>(spectators);
    }

    public int getSpectatorCount() {
        return spectators.size();
    }

    // Match management
    @Nullable
    public String getMatchId() {
        return matchId;
    }

    public void setMatchId(@Nullable String matchId) {
        this.matchId = matchId;
    }

    public long getMatchStartTime() {
        return matchStartTime;
    }

    public void setMatchStartTime(long matchStartTime) {
        this.matchStartTime = matchStartTime;
    }

    public long getMatchEndTime() {
        return matchEndTime;
    }

    public void setMatchEndTime(long matchEndTime) {
        this.matchEndTime = matchEndTime;
    }

    public long getMatchDuration() {
        if (matchStartTime == 0) return 0;
        if (matchEndTime == 0) return System.currentTimeMillis() - matchStartTime;
        return matchEndTime - matchStartTime;
    }

    // Utility methods
    public boolean isEmpty() {
        return players.isEmpty() && spectators.isEmpty();
    }

    public boolean isOccupied() {
        return !isEmpty();
    }

    public boolean isAvailable() {
        return state == ArenaState.READY && isEmpty() && !isBeingCleaned;
    }

    public boolean isBeingCleaned() {
        return isBeingCleaned;
    }

    public void setBeingCleaned(boolean beingCleaned) {
        this.isBeingCleaned = beingCleaned;
    }

    public long getAge() {
        return System.currentTimeMillis() - creationTime;
    }

    public long getIdleTime() {
        return System.currentTimeMillis() - lastUsed;
    }

    /**
     * Teleport a player to spawn 1
     * MUST be called on main thread only
     */
    public boolean teleportToSpawn1(@NotNull Player player) {
        assertMainThread("teleportToSpawn1()");
        if (spawn1 == null || world == null) return false;
        
        Location safeSpawn = spawn1.clone();
        safeSpawn.setWorld(world);
        
        return player.teleport(safeSpawn);
    }

    /**
     * Teleport a player to spawn 2
     * MUST be called on main thread only
     */
    public boolean teleportToSpawn2(@NotNull Player player) {
        assertMainThread("teleportToSpawn2()");
        if (spawn2 == null || world == null) return false;
        
        Location safeSpawn = spawn2.clone();
        safeSpawn.setWorld(world);
        
        return player.teleport(safeSpawn);
    }

    /**
     * Teleport a spectator to the spectator spawn
     * MUST be called on main thread only
     */
    public boolean teleportToSpectatorSpawn(@NotNull Player spectator) {
        assertMainThread("teleportToSpectatorSpawn()");
        if (spectatorSpawn == null || world == null) return false;
        
        Location safeSpawn = spectatorSpawn.clone();
        safeSpawn.setWorld(world);
        
        return spectator.teleport(safeSpawn);
    }

    /**
     * Check if a location is within the arena bounds
     */
    public boolean isWithinBounds(@NotNull Location location) {
        if (arenaBounds == null || world == null) return false;
        if (!location.getWorld().equals(world)) return false;
        
        return arenaBounds.contains(location.getX(), location.getY(), location.getZ());
    }

    /**
     * Get the center location of the arena
     */
    @Nullable
    public Location getCenterLocation() {
        if (world == null || arenaBounds == null) return null;
        
        return new Location(world, 
            arenaBounds.getCenterX(), 
            arenaBounds.getCenterY(), 
            arenaBounds.getCenterZ());
    }

    /**
     * Clear all players and spectators from the arena
     */
    public void clearAllParticipants() {
        players.clear();
        spectators.clear();
        matchId = null;
        matchStartTime = 0;
        matchEndTime = 0;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Arena arena = (Arena) obj;
        return arenaId.equals(arena.arenaId);
    }

    @Override
    public int hashCode() {
        return arenaId.hashCode();
    }

    @Override
    public String toString() {
        return "Arena{" +
                "name='" + name + '\'' +
                ", worldName='" + worldName + '\'' +
                ", state=" + state +
                ", players=" + players.size() +
                ", spectators=" + spectators.size() +
                ", age=" + (getAge() / 1000) + "s" +
                ", idle=" + (getIdleTime() / 1000) + "s" +
                '}';
    }

    /**
     * Arena state enumeration
     */
    public enum ArenaState {
        GENERATING("Generating world"),
        CONFIGURING("Setting up arena"),
        READY("Ready for matches"),
        IN_USE("Match in progress"),
        CLEANING("Being cleaned up"),
        ERROR("Error state"),
        DISABLED("Disabled");

        private final String description;

        ArenaState(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}