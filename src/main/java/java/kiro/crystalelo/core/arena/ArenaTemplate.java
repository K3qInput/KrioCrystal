package java.kiro.crystalelo.core.arena;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Template for arena generation containing all configuration parameters
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ArenaTemplate {

    // World settings
    private final World.Environment environment;
    private final boolean generateStructures;
    private final String worldType;
    private final long seed;

    // Terrain settings
    private final int groundLevel;
    private final Material groundMaterial;
    private final int groundThickness;
    private final Material borderMaterial;
    private final Material fillMaterial;

    // Environment settings
    private final int time;
    private final String weather;
    private final int lightLevel;
    private final boolean disableMobs;

    // Spawn settings
    private final int spawnDistance;
    private final int platformSize;
    private final Material platformMaterial;
    private final int protectionRadius;
    private final int spawnY;

    // World border settings
    private final int borderSize;
    private final int centerX;
    private final int centerZ;
    private final double borderDamage;
    private final int warningDistance;

    // Arena features
    private final boolean crystalSpawnsEnabled;
    private final List<CrystalSpawn> crystalSpawns;
    private final boolean coverStructuresEnabled;
    private final List<Pillar> pillars;
    private final List<Wall> walls;

    public ArenaTemplate(@NotNull ConfigurationSection config) {
        // World settings with null checks
        ConfigurationSection worldSection = config.getConfigurationSection("template.world");
        if (worldSection != null) {
            this.environment = parseEnvironment(worldSection.getString("environment", "normal"));
            this.generateStructures = worldSection.getBoolean("generate_structures", false);
            this.worldType = worldSection.getString("type", "flat");
            this.seed = worldSection.getLong("seed", 0);
        } else {
            this.environment = World.Environment.NORMAL;
            this.generateStructures = false;
            this.worldType = "flat";
            this.seed = 0;
        }

        // Terrain settings with null checks
        ConfigurationSection terrainSection = config.getConfigurationSection("template.terrain");
        if (terrainSection != null) {
            this.groundLevel = terrainSection.getInt("ground_level", 64);
            this.groundMaterial = getMaterialSafely(terrainSection.getString("ground_material", "OBSIDIAN"));
            this.groundThickness = terrainSection.getInt("ground_thickness", 3);
            this.borderMaterial = getMaterialSafely(terrainSection.getString("border_material", "BEDROCK"));
            this.fillMaterial = getMaterialSafely(terrainSection.getString("fill_material", "STONE"));
        } else {
            this.groundLevel = 64;
            this.groundMaterial = Material.OBSIDIAN;
            this.groundThickness = 3;
            this.borderMaterial = Material.BEDROCK;
            this.fillMaterial = Material.STONE;
        }

        // Environment settings with null checks
        ConfigurationSection envSection = config.getConfigurationSection("template.environment");
        if (envSection != null) {
            this.time = envSection.getInt("time", 6000);
            this.weather = envSection.getString("weather", "clear");
            this.lightLevel = envSection.getInt("light_level", 15);
            this.disableMobs = envSection.getBoolean("disable_mobs", true);
        } else {
            this.time = 6000;
            this.weather = "clear";
            this.lightLevel = 15;
            this.disableMobs = true;
        }

        // Spawn settings with null checks
        ConfigurationSection spawnSection = config.getConfigurationSection("template.spawns");
        if (spawnSection != null) {
            this.spawnDistance = spawnSection.getInt("spawn_distance", 40);
            this.platformSize = spawnSection.getInt("platform_size", 3);
            this.platformMaterial = getMaterialSafely(spawnSection.getString("platform_material", "OBSIDIAN"));
            this.protectionRadius = spawnSection.getInt("protection_radius", 5);
            this.spawnY = spawnSection.getInt("spawn_y", 65);
        } else {
            this.spawnDistance = 40;
            this.platformSize = 3;
            this.platformMaterial = Material.OBSIDIAN;
            this.protectionRadius = 5;
            this.spawnY = 65;
        }

        // World border settings with null checks
        ConfigurationSection borderSection = config.getConfigurationSection("template.border");
        if (borderSection != null) {
            this.borderSize = borderSection.getInt("size", 100);
            this.centerX = borderSection.getInt("center_x", 0);
            this.centerZ = borderSection.getInt("center_z", 0);
            this.borderDamage = borderSection.getDouble("damage", 1.0);
            this.warningDistance = borderSection.getInt("warning_distance", 5);
        } else {
            this.borderSize = 100;
            this.centerX = 0;
            this.centerZ = 0;
            this.borderDamage = 1.0;
            this.warningDistance = 5;
        }

        // Arena features with null checks
        ConfigurationSection featuresSection = config.getConfigurationSection("template.features");
        if (featuresSection != null) {
            // Crystal spawns
            ConfigurationSection crystalSection = featuresSection.getConfigurationSection("crystal_spawns");
            if (crystalSection != null) {
                this.crystalSpawnsEnabled = crystalSection.getBoolean("enabled", false);
                this.crystalSpawns = parseCrystalSpawns(crystalSection);
            } else {
                this.crystalSpawnsEnabled = false;
                this.crystalSpawns = new ArrayList<>();
            }

            // Cover structures
            ConfigurationSection coverSection = featuresSection.getConfigurationSection("cover_structures");
            if (coverSection != null) {
                this.coverStructuresEnabled = coverSection.getBoolean("enabled", true);
                this.pillars = parsePillars(coverSection);
                this.walls = parseWalls(coverSection);
            } else {
                this.coverStructuresEnabled = true;
                this.pillars = new ArrayList<>();
                this.walls = new ArrayList<>();
            }
        } else {
            this.crystalSpawnsEnabled = false;
            this.crystalSpawns = new ArrayList<>();
            this.coverStructuresEnabled = true;
            this.pillars = new ArrayList<>();
            this.walls = new ArrayList<>();
        }
    }

    private World.Environment parseEnvironment(String env) {
        switch (env.toLowerCase()) {
            case "nether": return World.Environment.NETHER;
            case "end": return World.Environment.THE_END;
            default: return World.Environment.NORMAL;
        }
    }

    private Material getMaterialSafely(String materialName) {
        if (materialName == null || materialName.trim().isEmpty()) {
            return Material.OBSIDIAN; // Safe default
        }
        
        Material material = Material.getMaterial(materialName.toUpperCase());
        return material != null ? material : Material.OBSIDIAN; // Safe fallback
    }

    private List<CrystalSpawn> parseCrystalSpawns(ConfigurationSection section) {
        List<CrystalSpawn> spawns = new ArrayList<>();
        if (section != null && section.contains("locations")) {
            ConfigurationSection locationsSection = section.getConfigurationSection("locations");
            if (locationsSection != null) {
                for (String key : locationsSection.getKeys(false)) {
                    ConfigurationSection spawn = locationsSection.getConfigurationSection(key);
                    if (spawn != null) {
                        spawns.add(new CrystalSpawn(
                            spawn.getInt("x", 0),
                            spawn.getInt("y", 65),
                            spawn.getInt("z", 0)
                        ));
                    }
                }
            }
        }
        return spawns;
    }

    private List<Pillar> parsePillars(ConfigurationSection section) {
        List<Pillar> pillarList = new ArrayList<>();
        if (section != null && section.contains("pillars")) {
            ConfigurationSection pillarsSection = section.getConfigurationSection("pillars");
            if (pillarsSection != null) {
                for (String key : pillarsSection.getKeys(false)) {
                    ConfigurationSection pillar = pillarsSection.getConfigurationSection(key);
                    if (pillar != null) {
                        pillarList.add(new Pillar(
                            pillar.getInt("x", 0),
                            pillar.getInt("z", 0),
                            pillar.getInt("height", 3)
                        ));
                    }
                }
            }
        }
        return pillarList;
    }

    private List<Wall> parseWalls(ConfigurationSection section) {
        List<Wall> wallList = new ArrayList<>();
        if (section != null && section.contains("walls")) {
            ConfigurationSection wallsSection = section.getConfigurationSection("walls");
            if (wallsSection != null) {
                for (String key : wallsSection.getKeys(false)) {
                    ConfigurationSection wall = wallsSection.getConfigurationSection(key);
                    if (wall != null) {
                        wallList.add(new Wall(
                            wall.getInt("start_x", 0),
                            wall.getInt("start_z", 0),
                            wall.getInt("end_x", 0),
                            wall.getInt("end_z", 0),
                            wall.getInt("height", 3)
                        ));
                    }
                }
            }
        }
        return wallList;
    }

    // Getters
    public World.Environment getEnvironment() { return environment; }
    public boolean isGenerateStructures() { return generateStructures; }
    public String getWorldType() { return worldType; }
    public long getSeed() { return seed; }
    public int getGroundLevel() { return groundLevel; }
    public Material getGroundMaterial() { return groundMaterial; }
    public int getGroundThickness() { return groundThickness; }
    public Material getBorderMaterial() { return borderMaterial; }
    public Material getFillMaterial() { return fillMaterial; }
    public int getTime() { return time; }
    public String getWeather() { return weather; }
    public int getLightLevel() { return lightLevel; }
    public boolean isDisableMobs() { return disableMobs; }
    public int getSpawnDistance() { return spawnDistance; }
    public int getPlatformSize() { return platformSize; }
    public Material getPlatformMaterial() { return platformMaterial; }
    public int getProtectionRadius() { return protectionRadius; }
    public int getSpawnY() { return spawnY; }
    public int getBorderSize() { return borderSize; }
    public int getCenterX() { return centerX; }
    public int getCenterZ() { return centerZ; }
    public double getBorderDamage() { return borderDamage; }
    public int getWarningDistance() { return warningDistance; }
    public boolean isCrystalSpawnsEnabled() { return crystalSpawnsEnabled; }
    public List<CrystalSpawn> getCrystalSpawns() { return crystalSpawns; }
    public boolean isCoverStructuresEnabled() { return coverStructuresEnabled; }
    public List<Pillar> getPillars() { return pillars; }
    public List<Wall> getWalls() { return walls; }

    // Inner classes for arena features
    public static class CrystalSpawn {
        private final int x, y, z;

        public CrystalSpawn(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public int getX() { return x; }
        public int getY() { return y; }
        public int getZ() { return z; }
    }

    public static class Pillar {
        private final int x, z, height;

        public Pillar(int x, int z, int height) {
            this.x = x;
            this.z = z;
            this.height = height;
        }

        public int getX() { return x; }
        public int getZ() { return z; }
        public int getHeight() { return height; }
    }

    public static class Wall {
        private final int startX, startZ, endX, endZ, height;

        public Wall(int startX, int startZ, int endX, int endZ, int height) {
            this.startX = startX;
            this.startZ = startZ;
            this.endX = endX;
            this.endZ = endZ;
            this.height = height;
        }

        public int getStartX() { return startX; }
        public int getStartZ() { return startZ; }
        public int getEndX() { return endX; }
        public int getEndZ() { return endZ; }
        public int getHeight() { return height; }
    }
}