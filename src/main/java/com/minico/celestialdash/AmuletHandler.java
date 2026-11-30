package com.minico.celestialdash;

import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.Consumer;

public class AmuletHandler implements Listener {

    private static final int[] AMULET_TEAR_SLOTS = {1, 3, 5, 7};

    private final CelestialDash plugin;
    private final Messages messages;
    private final Map<UUID, Long> lastUse = new HashMap<>();
    private final Map<UUID, List<Consumer<ItemStack>>> pendingCrafts = new HashMap<>();
    private BukkitTask cleanupTask;

    public AmuletHandler(CelestialDash plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    /**
     * Starts periodic cleanup while retaining active cooldowns across reconnects.
     */
    public void start() {
        if (cleanupTask != null) {
            cleanupTask.cancel();
        }

        cleanupTask = new BukkitRunnable() {
            @Override
            public void run() {
                cleanupExpiredCooldowns(System.currentTimeMillis());
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    @EventHandler
    @SuppressWarnings("unused")
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        if (!(event.getRecipe() instanceof Keyed keyed)
                || !CelestialAmulet.getRecipeKey().equals(keyed.getKey())) {
            return;
        }

        if (!hasValidAmuletTearIngredients(event.getInventory().getMatrix())) {
            event.getInventory().setResult(null);
            return;
        }

        // Give every crafting result its own persistent identity, so amulets do not stack.
        event.getInventory().setResult(CelestialAmulet.create());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    @SuppressWarnings("unused")
    public void onCraftAmulet(CraftItemEvent event) {
        if (event.isCancelled() || !(event.getWhoClicked() instanceof Player player)
                || PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT) != null
                || event.getRawSlot() != 0
                || !(event.getRecipe() instanceof Keyed keyed)
                || !CelestialAmulet.getRecipeKey().equals(keyed.getKey())
                || !hasValidAmuletTearIngredients(event.getInventory().getMatrix())
                || !CelestialAmulet.isCelestialAmulet(event.getCurrentItem())) {
            return;
        }
        InventoryAction action = event.getAction();
        boolean drop = action == InventoryAction.DROP_ALL_SLOT || action == InventoryAction.DROP_ONE_SLOT;
        if (!drop && action != InventoryAction.PICKUP_ALL && action != InventoryAction.PICKUP_HALF
                && action != InventoryAction.PICKUP_ONE && action != InventoryAction.PICKUP_SOME
                && action != InventoryAction.MOVE_TO_OTHER_INVENTORY
                && action != InventoryAction.HOTBAR_SWAP
                && action != InventoryAction.HOTBAR_MOVE_AND_READD) {
            return;
        }

        // CraftItemEvent fires before vanilla transfers the result. Verify the actual transfer
        // next tick: shift-clicking with a full inventory and late cancellations craft nothing.
        ItemStack result = event.getCurrentItem().clone();
        CraftingInventory inventory = event.getInventory();
        int tearsBefore = tearCount(inventory);
        int resultsBefore = ownedResults(player, result);
        LocalDate completedOn = LocalDate.now(ZoneOffset.UTC);
        pendingCrafts.computeIfAbsent(player.getUniqueId(), ignored -> new ArrayList<>()).add(dropped -> {
            if (event.isCancelled() || tearCount(inventory) >= tearsBefore) {
                return;
            }
            int produced = ownedResults(player, result)
                    + (dropped != null && result.isSimilar(dropped) ? dropped.getAmount() : 0);
            if (produced > resultsBefore) {
                PlayerJournal.record(player, PlayerJournal.Milestone.CRAFT, completedOn);
            }
        });
        plugin.getServer().getScheduler().runTask(plugin, () -> finishPendingCrafts(player.getUniqueId()));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    @SuppressWarnings("unused")
    public void onNextCraftingClick(InventoryClickEvent event) {
        // Check the previous transfer before a subsequent click can move/drop its result.
        finishPendingCrafts(event.getWhoClicked().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    @SuppressWarnings("unused")
    public void onDropCraftedResult(PlayerDropItemEvent event) {
        finishPendingCrafts(event.getPlayer().getUniqueId(), event.getItemDrop().getItemStack());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    @SuppressWarnings("unused")
    public void onCloseCrafting(InventoryCloseEvent event) {
        finishPendingCrafts(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    @SuppressWarnings("unused")
    public void onQuitAfterCrafting(PlayerQuitEvent event) {
        // The server saves player data after this event; persist completed crafts before that save.
        finishPendingCrafts(event.getPlayer().getUniqueId());
    }

    private void finishPendingCrafts(UUID playerId) {
        finishPendingCrafts(playerId, null);
    }

    private void finishPendingCrafts(UUID playerId, ItemStack dropped) {
        List<Consumer<ItemStack>> checks = pendingCrafts.remove(playerId);
        if (checks != null) {
            checks.forEach(check -> check.accept(dropped));
        }
    }

    private static int tearCount(CraftingInventory inventory) {
        int count = 0;
        for (ItemStack item : inventory.getMatrix()) {
            if (TearUtils.isCelestialTear(item)) {
                count += item.getAmount();
            }
        }
        return count;
    }

    private static int ownedResults(Player player, ItemStack result) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && result.isSimilar(item)) {
                count += item.getAmount();
            }
        }
        ItemStack cursor = player.getItemOnCursor();
        return count + (result.isSimilar(cursor) ? cursor.getAmount() : 0);
    }

    /**
     * Verifies the four Tear ingredients after the material-only recipe has matched.
     *
     * <p>CustomModelData is intentionally not checked here. A Tear's persistent
     * marker is its identity, so an existing Tear remains usable after its visual
     * model configuration changes.</p>
     *
     * @param matrix crafting matrix from the matched Amulet recipe
     * @return whether every Tear position contains a valid Celestial Tear
     */
    static boolean hasValidAmuletTearIngredients(ItemStack[] matrix) {
        if (matrix == null || matrix.length != 9) {
            return false;
        }

        for (int slot : AMULET_TEAR_SLOTS) {
            if (!TearUtils.isCelestialTear(matrix[slot])) {
                return false;
            }
        }
        return true;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    @SuppressWarnings("unused")
    public void onUseAmulet(PlayerInteractEvent event) {
        if (InteractionUtils.isDeniedByAnotherListener(event)) {
            return;
        }

        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        if (InteractionUtils.isRightClickOnInteractableBlock(event)) {
            return;
        }

        ItemStack item = event.getItem();
        if (!CelestialAmulet.isCelestialAmulet(item)) {
            return;
        }

        Player player = event.getPlayer();

        if (!plugin.getSettings().amulet().enabled()) {
            sendActionBar(player, messages.getAmuletDisabledMessage());
            return;
        }
        if (!player.hasPermission("celestialdash.amulet")) {
            sendActionBar(player, messages.getNoAmuletPermissionMessage());
            return;
        }

        long now = System.currentTimeMillis();
        long cooldown = plugin.getSettings().amulet().cooldownMs();
        long last = lastUse.getOrDefault(player.getUniqueId(), 0L);
        long elapsed = now - last;
        if (elapsed < cooldown) {
            long remaining = (long) Math.ceil((cooldown - elapsed) / 1000.0);
            sendActionBar(player, messages.formatAmuletCooldown(remaining));
            return;
        }

        if (!purify(player)) {
            sendActionBar(player, messages.getAmuletNoEffectsMessage());
            return;
        }

        PlayerJournal.record(player, PlayerJournal.Milestone.PURIFY);

        // Only consume the Amulet and block the vanilla interaction after it purified something.
        event.setCancelled(true);
        int maxUses = CelestialAmulet.getMaxUses(item);
        int remainingUses = CelestialAmulet.consumeUse(item);
        if (remainingUses == 0) {
            player.getInventory().setItemInMainHand(null);
            sendActionBar(player, messages.formatAmuletDepletedActionBar(maxUses));
            player.sendMessage(messages.getAmuletDepletedMessage());
        } else {
            sendActionBar(player, messages.formatAmuletUsedActionBar(remainingUses, maxUses));
            player.sendMessage(messages.formatAmuletUsed(remainingUses, maxUses));
        }

        lastUse.put(player.getUniqueId(), now);
        Location location = player.getLocation();
        player.getWorld().spawnParticle(Particle.END_ROD, location.clone().add(0, 1, 0),
                24, 0.35, 0.6, 0.35, 0.02);
        player.getWorld().playSound(location, Sound.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.4f);
    }

    public void stop() {
        // Reload/disable may cancel next-tick tasks before completed crafts are verified.
        for (UUID playerId : new ArrayList<>(pendingCrafts.keySet())) {
            finishPendingCrafts(playerId);
        }
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
        lastUse.clear();
    }

    /**
     * Removes only cooldowns that have expired. Active cooldowns intentionally
     * remain after a player reconnects.
     *
     * @param nowMs current time in milliseconds
     */
    void cleanupExpiredCooldowns(long nowMs) {
        if (lastUse.isEmpty()) {
            return;
        }

        long cooldownMs = plugin.getSettings().amulet().cooldownMs();
        lastUse.entrySet().removeIf(entry -> nowMs - entry.getValue() >= cooldownMs);
    }

    private boolean purify(Player player) {
        boolean purified = false;
        Set<PotionEffectType> purifiableEffects = plugin.getSettings().amulet().purifiableEffects();
        for (PotionEffect effect : player.getActivePotionEffects()) {
            if (purifiableEffects.contains(effect.getType())) {
                player.removePotionEffect(effect.getType());
                purified = true;
            }
        }

        if (player.getFireTicks() > 0) {
            player.setFireTicks(0);
            purified = true;
        }
        return purified;
    }

    private void sendActionBar(Player player, String message) {
        plugin.getDashActionBarHandler().showFeedback(player, message);
    }
}
