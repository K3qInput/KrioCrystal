package java.kiro.crystalelo.core.arena;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Crystal PvP kit system for providing players with standardized equipment
 * 
 * @author kiro.java
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CrystalPvPKit {

    private final String armorType;
    private final Map<String, Integer> armorEnchantments;
    private final ItemStack sword;
    private final ItemStack axe;
    private final int endCrystals;
    private final int obsidian;
    private final int goldenApples;
    private final int chorusFruit;
    private final int experienceBottles;
    private final int totems;
    private final int strengthPotions;
    private final int speedPotions;
    private final int fireResistancePotions;

    public CrystalPvPKit(@NotNull ConfigurationSection config) {
        // Armor configuration
        this.armorType = config.getString("kit.armor-type", "diamond");
        
        // Parse armor enchantments safely
        ConfigurationSection armorEnchantSection = config.getConfigurationSection("kit.armor-enchantments");
        this.armorEnchantments = new HashMap<>();
        if (armorEnchantSection != null) {
            for (String key : armorEnchantSection.getKeys(false)) {
                this.armorEnchantments.put(key, armorEnchantSection.getInt(key));
            }
        }

        // Weapon configuration with null safety
        ConfigurationSection weaponsSection = config.getConfigurationSection("kit.weapons");
        if (weaponsSection != null) {
            ConfigurationSection swordSection = weaponsSection.getConfigurationSection("sword");
            this.sword = createWeapon(swordSection);

            ConfigurationSection axeSection = weaponsSection.getConfigurationSection("axe");
            this.axe = createWeapon(axeSection);
        } else {
            this.sword = createDefaultSword();
            this.axe = createDefaultAxe();
        }

        // Item quantities with null safety
        ConfigurationSection itemsSection = config.getConfigurationSection("kit.items");
        if (itemsSection != null) {
            this.endCrystals = itemsSection.getInt("end-crystals", 64);
            this.obsidian = itemsSection.getInt("obsidian", 64);
            this.goldenApples = itemsSection.getInt("golden-apples", 16);
            this.chorusFruit = itemsSection.getInt("chorus-fruit", 16);
            this.experienceBottles = itemsSection.getInt("experience-bottles", 64);
            this.totems = itemsSection.getInt("totems", 1);
        } else {
            this.endCrystals = 64;
            this.obsidian = 64;
            this.goldenApples = 16;
            this.chorusFruit = 16;
            this.experienceBottles = 64;
            this.totems = 1;
        }

        // Potion quantities with null safety
        ConfigurationSection potionsSection = config.getConfigurationSection("kit.potions");
        if (potionsSection != null) {
            this.strengthPotions = potionsSection.getInt("strength", 3);
            this.speedPotions = potionsSection.getInt("speed", 3);
            this.fireResistancePotions = potionsSection.getInt("fire-resistance", 3);
        } else {
            this.strengthPotions = 3;
            this.speedPotions = 3;
            this.fireResistancePotions = 3;
        }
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

    /**
     * Give the Crystal PvP kit to a player
     * MUST be called on main thread only
     */
    public void giveKit(@NotNull Player player) {
        assertMainThread("giveKit()");
        PlayerInventory inventory = player.getInventory();
        
        // Clear inventory first
        inventory.clear();
        
        // Set armor
        setArmor(player);
        
        // Set main hand items
        inventory.setItem(0, sword.clone()); // Sword in hotbar slot 1
        inventory.setItem(1, axe.clone());   // Axe in hotbar slot 2
        
        // Set end crystals and obsidian
        inventory.setItem(2, new ItemStack(Material.END_CRYSTAL, endCrystals));
        inventory.setItem(3, new ItemStack(Material.OBSIDIAN, obsidian));
        
        // Set consumables
        inventory.setItem(4, new ItemStack(Material.GOLDEN_APPLE, goldenApples));
        inventory.setItem(5, new ItemStack(Material.CHORUS_FRUIT, chorusFruit));
        inventory.setItem(6, new ItemStack(Material.EXPERIENCE_BOTTLE, experienceBottles));
        
        // Set totem in offhand
        inventory.setItemInOffHand(new ItemStack(Material.TOTEM_OF_UNDYING, totems));
        
        // Add potions to remaining slots
        addPotions(inventory);
        
        // Update player
        player.updateInventory();
        
        // Reset player stats
        resetPlayerStats(player);
    }

    /**
     * Set armor for the player
     */
    private void setArmor(@NotNull Player player) {
        PlayerInventory inventory = player.getInventory();
        
        // Determine armor material
        Material helmetMaterial, chestplateMaterial, leggingsMaterial, bootsMaterial;
        
        switch (armorType.toLowerCase()) {
            case "leather":
                helmetMaterial = Material.LEATHER_HELMET;
                chestplateMaterial = Material.LEATHER_CHESTPLATE;
                leggingsMaterial = Material.LEATHER_LEGGINGS;
                bootsMaterial = Material.LEATHER_BOOTS;
                break;
            case "iron":
                helmetMaterial = Material.IRON_HELMET;
                chestplateMaterial = Material.IRON_CHESTPLATE;
                leggingsMaterial = Material.IRON_LEGGINGS;
                bootsMaterial = Material.IRON_BOOTS;
                break;
            case "netherite":
                helmetMaterial = Material.NETHERITE_HELMET;
                chestplateMaterial = Material.NETHERITE_CHESTPLATE;
                leggingsMaterial = Material.NETHERITE_LEGGINGS;
                bootsMaterial = Material.NETHERITE_BOOTS;
                break;
            default: // diamond
                helmetMaterial = Material.DIAMOND_HELMET;
                chestplateMaterial = Material.DIAMOND_CHESTPLATE;
                leggingsMaterial = Material.DIAMOND_LEGGINGS;
                bootsMaterial = Material.DIAMOND_BOOTS;
                break;
        }
        
        // Create and enchant armor pieces
        ItemStack helmet = createArmorPiece(helmetMaterial);
        ItemStack chestplate = createArmorPiece(chestplateMaterial);
        ItemStack leggings = createArmorPiece(leggingsMaterial);
        ItemStack boots = createArmorPiece(bootsMaterial);
        
        // Set armor
        inventory.setHelmet(helmet);
        inventory.setChestplate(chestplate);
        inventory.setLeggings(leggings);
        inventory.setBoots(boots);
    }

    /**
     * Create an armor piece with enchantments
     */
    private ItemStack createArmorPiece(@NotNull Material material) {
        ItemStack armorPiece = new ItemStack(material);
        ItemMeta meta = armorPiece.getItemMeta();
        
        if (meta != null) {
            // Add enchantments
            for (Map.Entry<String, Integer> enchantEntry : armorEnchantments.entrySet()) {
                Enchantment enchantment = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(enchantEntry.getKey().toLowerCase()));
                if (enchantment != null) {
                    meta.addEnchant(enchantment, enchantEntry.getValue(), true);
                }
            }
            
            armorPiece.setItemMeta(meta);
        }
        
        return armorPiece;
    }

    /**
     * Create a weapon with enchantments
     */
    private ItemStack createWeapon(ConfigurationSection weaponConfig) {
        if (weaponConfig == null) {
            return createDefaultSword(); // Fallback to default
        }
        
        String materialName = weaponConfig.getString("material", "DIAMOND_SWORD");
        Material material = Material.getMaterial(materialName);
        
        if (material == null) {
            material = Material.DIAMOND_SWORD;
        }
        
        ItemStack weapon = new ItemStack(material);
        ItemMeta meta = weapon.getItemMeta();
        
        if (meta != null) {
            // Add enchantments
            ConfigurationSection enchantments = weaponConfig.getConfigurationSection("enchantments");
            if (enchantments != null) {
                for (String enchantName : enchantments.getKeys(false)) {
                    Enchantment enchantment = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(enchantName.toLowerCase()));
                    if (enchantment != null) {
                        int level = enchantments.getInt(enchantName);
                        meta.addEnchant(enchantment, level, true);
                    }
                }
            }
            
            weapon.setItemMeta(meta);
        }
        
        return weapon;
    }

    /**
     * Create default sword with standard Crystal PvP enchantments
     */
    private ItemStack createDefaultSword() {
        ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = sword.getItemMeta();
        
        if (meta != null) {
            meta.addEnchant(Enchantment.DAMAGE_ALL, 5, true); // Sharpness V
            meta.addEnchant(Enchantment.SWEEPING_EDGE, 3, true); // Sweeping Edge III
            meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true); // Fire Aspect II
            meta.addEnchant(Enchantment.DURABILITY, 3, true); // Unbreaking III
            meta.addEnchant(Enchantment.MENDING, 1, true); // Mending
            sword.setItemMeta(meta);
        }
        
        return sword;
    }

    /**
     * Create default axe with standard Crystal PvP enchantments  
     */
    private ItemStack createDefaultAxe() {
        ItemStack axe = new ItemStack(Material.DIAMOND_AXE);
        ItemMeta meta = axe.getItemMeta();
        
        if (meta != null) {
            meta.addEnchant(Enchantment.DIG_SPEED, 5, true); // Efficiency V
            meta.addEnchant(Enchantment.DAMAGE_ALL, 5, true); // Sharpness V
            meta.addEnchant(Enchantment.DURABILITY, 3, true); // Unbreaking III
            meta.addEnchant(Enchantment.MENDING, 1, true); // Mending
            axe.setItemMeta(meta);
        }
        
        return axe;
    }

    /**
     * Add potions to inventory
     */
    private void addPotions(@NotNull PlayerInventory inventory) {
        List<ItemStack> potions = new ArrayList<>();
        
        // Add strength potions
        for (int i = 0; i < strengthPotions; i++) {
            potions.add(createPotion(PotionType.STRENGTH));
        }
        
        // Add speed potions
        for (int i = 0; i < speedPotions; i++) {
            potions.add(createPotion(PotionType.SPEED));
        }
        
        // Add fire resistance potions
        for (int i = 0; i < fireResistancePotions; i++) {
            potions.add(createPotion(PotionType.FIRE_RESISTANCE));
        }
        
        // Add potions to inventory
        int slot = 7; // Start after main items
        for (ItemStack potion : potions) {
            if (slot < 36) { // Don't overflow inventory
                inventory.setItem(slot, potion);
                slot++;
            }
        }
    }

    /**
     * Create a splash potion
     */
    private ItemStack createPotion(@NotNull PotionType potionType) {
        ItemStack potion = new ItemStack(Material.SPLASH_POTION);
        PotionMeta meta = (PotionMeta) potion.getItemMeta();
        
        if (meta != null) {
            meta.setBasePotionData(new org.bukkit.potion.PotionData(potionType, false, true)); // Extended = false, Upgraded = true
            potion.setItemMeta(meta);
        }
        
        return potion;
    }

    /**
     * Reset player stats to default fighting condition
     */
    private void resetPlayerStats(@NotNull Player player) {
        // Reset health and food
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20f);
        
        // Clear effects
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        
        // Reset experience
        player.setLevel(0);
        player.setExp(0f);
        
        // Reset fire ticks
        player.setFireTicks(0);
        
        // Reset fall distance
        player.setFallDistance(0f);
    }

    /**
     * Check if a player has the Crystal PvP kit
     * MUST be called on main thread only
     */
    public boolean hasKit(@NotNull Player player) {
        assertMainThread("hasKit()");
        PlayerInventory inventory = player.getInventory();
        
        // Check for key items (sword, axe, crystals, obsidian)
        boolean hasSword = inventory.contains(sword.getType());
        boolean hasAxe = inventory.contains(axe.getType());
        boolean hasCrystals = inventory.contains(Material.END_CRYSTAL);
        boolean hasObsidian = inventory.contains(Material.OBSIDIAN);
        
        return hasSword && hasAxe && hasCrystals && hasObsidian;
    }

    /**
     * Remove the kit from a player (clear inventory)
     * MUST be called on main thread only
     */
    public void removeKit(@NotNull Player player) {
        assertMainThread("removeKit()");
        player.getInventory().clear();
        player.updateInventory();
    }

    // Getters for configuration
    public String getArmorType() { return armorType; }
    public ItemStack getSword() { return sword.clone(); }
    public ItemStack getAxe() { return axe.clone(); }
    public int getEndCrystals() { return endCrystals; }
    public int getObsidian() { return obsidian; }
    public int getGoldenApples() { return goldenApples; }
    public int getChorusFruit() { return chorusFruit; }
    public int getExperienceBottles() { return experienceBottles; }
    public int getTotems() { return totems; }
}