package com.minico.celestialdash;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Utility methods for working with Celestial Tears.
 * Responsibilities:
 *  - Create Celestial Tear items
 *  - Identify whether an ItemStack is a Celestial Tear
 *  - Count and consume tears from player inventories
 *  - Handle optional CustomModelData support
 */
public final class TearUtils {

    private TearUtils() {
    }

    /**
     * CustomModelData value applied to newly created Celestial Tears.
     * <p>
     * 0 means "disabled": newly created Tears receive no CustomModelData.
     */
    private static int customModelData = 0;
    private static NamespacedKey celestialTearKey;
    private static LanguageService languages;

    /**
     * Initializes the item marker and visual CustomModelData used for new Celestial Tears.
     * Called after the plugin settings are loaded and after a configuration reload.
     *
     * @param data CustomModelData value for new Tears (0 omits it)
     */
    public static void initialize(JavaPlugin plugin, int data) {
        celestialTearKey = new NamespacedKey(plugin, "celestial_tear");
        customModelData = data;
        languages = plugin instanceof CelestialDash celestialDash
                ? celestialDash.getLanguages() : LanguageService.bundled("en");
    }

    /**
     * Creates a single Celestial Tear with all metadata applied.
     *
     * @return new ItemStack representing 1 Celestial Tear
     */
    @SuppressWarnings("deprecation") // Keeps item metadata compatible with the supported server range.
    public static ItemStack createCelestialTear() {
        ItemStack item = new ItemStack(Material.GHAST_TEAR, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            // Extremely rare but safe fallback: return a raw Tear without metadata.
            return item;
        }

        NamespacedKey tearKey = celestialTearKey;
        if (tearKey == null) {
            throw new IllegalStateException("Celestial Tear settings have not been initialized.");
        }

        // Display name and lore for identification and resource pack hints.
        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', languages.text("items.tear.name")));
        meta.setLore(languages.strings("items.tear.lore").stream()
                .map(line -> ChatColor.translateAlternateColorCodes('&', line)).toList());

        // Optional CustomModelData for resource-pack integration.
        if (customModelData > 0) {
            meta.setCustomModelData(customModelData);
        }

        meta.getPersistentDataContainer().set(
                tearKey,
                PersistentDataType.BYTE,
                (byte) 1
        );

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Creates multiple Celestial Tears with a given amount.
     *
     * @param amount stack size
     * @return ItemStack with the specified amount
     */
    public static ItemStack createCelestialTear(int amount) {
        ItemStack item = createCelestialTear();
        item.setAmount(amount);
        return item;
    }

    /**
     * Checks whether an ItemStack is considered a Celestial Tear.
     * This method is intentionally strict so we don't accidentally match
     * unrelated ghast tears from other plugins.
     * <p>The persistent marker is the item's identity. CustomModelData is visual
     * metadata only, so Tears created before a model-data configuration change
     * remain valid.</p>
     *
     * <p>Conditions:
     *  - Material must be GHAST_TEAR
     *  - Must contain this plugin's PersistentDataContainer marker
     *
     * @param item ItemStack to inspect
     * @return true if the stack is a Celestial Tear
     */
    public static boolean isCelestialTear(ItemStack item) {
        if (item == null || item.getType() != Material.GHAST_TEAR) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        NamespacedKey tearKey = celestialTearKey;
        if (meta == null || tearKey == null) {
            return false;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        Byte marker = data.get(tearKey, PersistentDataType.BYTE);
        return Byte.valueOf((byte) 1).equals(marker);
    }

    /**
     * Counts how many Celestial Tears the player has in their inventory.
     * Used by PlaceholderAPI ( %celestialdash_tears% ).
     *
     * @param player player whose inventory will be scanned
     * @return total number of Celestial Tears across all slots
     */
    public static int countTears(Player player) {
        int count = 0;
        PlayerInventory inv = player.getInventory();

        for (ItemStack item : inv.getContents()) {
            if (isCelestialTear(item)) {
                count += item.getAmount();
            }
        }
        return count;
    }

    /**
     * Finds the first inventory slot containing a Celestial Tear.
     *
     * <p>Retained as a public compatibility helper. Dash handling consumes the
     * active main-hand slot directly, so it does not use this lookup.</p>
     *
     * @param player player whose inventory will be scanned
     * @return slot index or -1 if none is found
     */
    @SuppressWarnings("unused") // Public API retained for external integrations.
    public static int findTearSlot(Player player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (isCelestialTear(item)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Consumes one Celestial Tear from a given slot, if it still contains a valid Tear.
     *
     * <p>Retained for source and binary compatibility. New callers that need to
     * know whether the cost was paid should use {@link #tryConsumeTear(Player, int)}.</p>
     *
     * @param player player whose inventory will be modified
     * @param slot inventory index to consume from
     */
    @SuppressWarnings("unused") // Public compatibility method for external integrations.
    public static void consumeTear(Player player, int slot) {
        tryConsumeTear(player, slot);
    }

    /**
     * Consumes one Celestial Tear from a given slot when it still contains a valid Tear.
     * If the amount reaches 0, the slot is cleared.
     *
     * @param player player whose inventory will be modified
     * @param slot inventory index to consume from
     * @return {@code true} when one Tear was consumed
     */
    public static boolean tryConsumeTear(Player player, int slot) {
        PlayerInventory inv = player.getInventory();
        if (slot < 0 || slot >= inv.getSize()) {
            return false;
        }

        ItemStack item = inv.getItem(slot);
        if (!isCelestialTear(item)) {
            // Slot was modified or no longer contains a Celestial Tear.
            return false;
        }

        int newAmount = item.getAmount() - 1;
        if (newAmount <= 0) {
            inv.setItem(slot, null);
        } else {
            item.setAmount(newAmount);
            inv.setItem(slot, item);
        }
        return true;
    }
}
