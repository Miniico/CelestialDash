package com.minico.celestialdash;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.UnimplementedOperationException;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import be.seeseemelk.mockbukkit.entity.ItemEntityMock;
import be.seeseemelk.mockbukkit.inventory.SimpleInventoryViewMock;
import be.seeseemelk.mockbukkit.inventory.WorkbenchInventoryMock;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerJournalMilestoneTest {
    private ServerMock server;
    private CelestialDash plugin;
    private PlayerMock player;
    private AmuletHandler handler;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(CelestialDash.class);
        plugin.getConfig().set("celestial-amulet.cooldown-seconds", 0);
        plugin.loadSettings();
        player = server.addPlayer();
        player.addAttachment(plugin, "celestialdash.amulet", true);
        handler = plugin.getAmuletHandler();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void legacyCompletedChallengeKeepsItsCounterWithoutInventingADate() {
        player.getPersistentDataContainer().set(key("chronicle_second_dashes"), PersistentDataType.INTEGER, 3);
        assertTrue(ChronicleChallenge.unlocked(player));
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.EPILOGUE));
        ChronicleChallenge.recordSuccessfulSecondDash(plugin, player);
        assertEquals(3, ChronicleChallenge.progress(player));
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.EPILOGUE));
    }

    @Test
    void legacyPartialProgressGetsItsFirstDateOnTheThirdSuccessfulSecondDash() {
        player.getPersistentDataContainer().set(key("chronicle_second_dashes"), PersistentDataType.INTEGER, 1);
        ChronicleChallenge.recordSuccessfulSecondDash(plugin, player);
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.EPILOGUE));
        LocalDate before = LocalDate.now(ZoneOffset.UTC);
        ChronicleChallenge.recordSuccessfulSecondDash(plugin, player);
        assertToday(before, PlayerJournal.Milestone.EPILOGUE);
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.PURIFY));
    }

    @Test
    void datesAreIsoStringsAndPersistWithoutOverwritingTheFirstCompletion() {
        LocalDate first = LocalDate.of(2024, 2, 29);
        player.getPersistentDataContainer().set(key("journal_craft_date"), PersistentDataType.STRING, first.toString());
        PlayerJournal.record(player, PlayerJournal.Milestone.CRAFT);
        assertEquals(first, PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
        assertEquals("2024-02-29", player.getPersistentDataContainer().get(key("journal_craft_date"), PersistentDataType.STRING));
        assertTrue(player.disconnect());
        assertTrue(player.reconnect());
        plugin.loadSettings();
        assertEquals(first, PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
        assertNull(PlayerJournal.date(server.addPlayer(), PlayerJournal.Milestone.CRAFT));
    }

    @Test
    void malformedOrWrongTypeDatesRemainUnknownOnRead() {
        player.getPersistentDataContainer().set(key("journal_purify_date"), PersistentDataType.STRING, "2025-02-30");
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.PURIFY));
        assertEquals("2025-02-30", player.getPersistentDataContainer().get(key("journal_purify_date"), PersistentDataType.STRING));
        player.getPersistentDataContainer().set(key("journal_purify_date"), PersistentDataType.INTEGER, 123);
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.PURIFY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"cursor", "shift", "hotbar"})
    void craftingRequiresARealTransferAndRecordsTheSameFirstDate(String destination) {
        TestCraftingInventory inventory = new TestCraftingInventory();
        CraftItemEvent event = craftEvent(inventory, destination.equals("shift")
                ? InventoryAction.MOVE_TO_OTHER_INVENTORY : destination.equals("hotbar")
                ? InventoryAction.HOTBAR_SWAP : InventoryAction.PICKUP_ALL);
        LocalDate before = LocalDate.now(ZoneOffset.UTC);
        handler.onCraftAmulet(event);
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
        ItemStack produced = inventory.getResult().clone();
        inventory.setMatrix(new ItemStack[9]);
        if (destination.equals("cursor")) {
            player.setItemOnCursor(produced);
        } else {
            player.getInventory().setItem(destination.equals("hotbar") ? 3 : 10, produced);
        }
        server.getScheduler().performOneTick();
        assertToday(before, PlayerJournal.Milestone.CRAFT);
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.PURIFY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"cancelled", "late-cancelled", "full-inventory", "no-op", "unmarked-tear", "closed-without-crafting"})
    void unsuccessfulCraftsNeverAwardTheMilestone(String failure) {
        TestCraftingInventory inventory = new TestCraftingInventory();
        CraftItemEvent event = craftEvent(inventory, failure.equals("no-op")
                ? InventoryAction.NOTHING : InventoryAction.MOVE_TO_OTHER_INVENTORY);
        if (failure.equals("cancelled")) {
            event.setCancelled(true);
        } else if (failure.equals("unmarked-tear")) {
            inventory.matrix[1] = new ItemStack(Material.GHAST_TEAR);
        } else if (failure.equals("full-inventory")) {
            for (int i = 0; i < 36; i++) {
                player.getInventory().setItem(i, new ItemStack(Material.STONE, 64));
            }
        }
        handler.onCraftAmulet(event);
        if (failure.equals("late-cancelled")) {
            event.setCancelled(true);
            inventory.setMatrix(new ItemStack[9]);
            player.getInventory().setItem(0, inventory.getResult().clone());
        } else if (failure.equals("closed-without-crafting")) {
            // Closing a crafting table returns its ingredients without producing the result.
            inventory.setMatrix(new ItemStack[9]);
        }
        server.getScheduler().performOneTick();
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"close", "quit", "stop"})
    void completedCraftIsPersistedBeforeClosingQuittingOrReloading(String lifecycle) {
        TestCraftingInventory inventory = new TestCraftingInventory();
        handler.onCraftAmulet(craftEvent(inventory, InventoryAction.PICKUP_ALL));
        player.setItemOnCursor(inventory.getResult().clone());
        inventory.setMatrix(new ItemStack[9]);
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
        switch (lifecycle) {
            case "close" -> handler.onCloseCrafting(new InventoryCloseEvent(view(player, inventory)));
            case "quit" -> handler.onQuitAfterCrafting(new PlayerQuitEvent(player, "test"));
            case "stop" -> handler.stop();
            default -> fail("Unknown lifecycle");
        }
        assertNotNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
        LocalDate first = PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT);
        server.getScheduler().performOneTick();
        assertEquals(first, PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
    }

    @Test
    void fullInventoryRetryAwardsOnlyWhenTheResultActuallyMoves() {
        TestCraftingInventory inventory = new TestCraftingInventory();
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Material.STONE, 64));
        }
        handler.onCraftAmulet(craftEvent(inventory, InventoryAction.MOVE_TO_OTHER_INVENTORY));
        server.getScheduler().performOneTick();
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
        handler.onCraftAmulet(craftEvent(inventory, InventoryAction.MOVE_TO_OTHER_INVENTORY));
        player.getInventory().setItem(10, inventory.getResult().clone());
        inventory.setMatrix(new ItemStack[9]);
        server.getScheduler().performOneTick();
        assertNotNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
    }

    @Test
    void movingTheNewResultBeforeTheNextTickStillAwardsTheCraft() {
        TestCraftingInventory inventory = new TestCraftingInventory();
        handler.onCraftAmulet(craftEvent(inventory, InventoryAction.PICKUP_ALL));
        player.setItemOnCursor(inventory.getResult().clone());
        inventory.setMatrix(new ItemStack[9]);
        handler.onNextCraftingClick(new InventoryClickEvent(view(player, inventory),
                InventoryType.SlotType.CONTAINER, 1, ClickType.LEFT, InventoryAction.PLACE_ALL));
        player.setItemOnCursor(null);
        server.getScheduler().performOneTick();
        assertNotNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
    }

    @Test
    void droppingTheCraftedResultCreditsTheCraftWithoutNeedingAnInventorySlot() {
        TestCraftingInventory inventory = new TestCraftingInventory();
        handler.onCraftAmulet(craftEvent(inventory, InventoryAction.DROP_ALL_SLOT));
        ItemStack result = inventory.getResult().clone();
        inventory.setMatrix(new ItemStack[9]);
        handler.onDropCraftedResult(new PlayerDropItemEvent(player,
                new ItemEntityMock(server, UUID.randomUUID(), result)));
        assertNotNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
    }

    @Test
    void preparingGivingAndAnAutomatedCrafterDoNotCreditAPlayer() {
        TestCraftingInventory inventory = new TestCraftingInventory();
        SimpleInventoryViewMock view = view(player, inventory);
        handler.onPrepareCraft(new PrepareItemCraftEvent(inventory, view, false));
        player.getInventory().setItem(0, inventory.getResult().clone());
        server.getScheduler().performOneTick();
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));

        // An automated/non-player crafter has no player whose journal could be updated.
        HumanEntity crafter = (HumanEntity) Proxy.newProxyInstance(HumanEntity.class.getClassLoader(),
                new Class<?>[]{HumanEntity.class}, (proxy, method, args) -> null);
        CraftItemEvent automated = new CraftItemEvent(inventory.getRecipe(), view(crafter, inventory),
                InventoryType.SlotType.RESULT, 0, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        handler.onCraftAmulet(automated);
        inventory.setMatrix(new ItemStack[9]);
        server.getScheduler().performOneTick();
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"poison", "fire"})
    void successfulPurificationOfEitherEffectsOrFireRecordsFirstDate(String effect) {
        player.getInventory().setItemInMainHand(CelestialAmulet.create());
        if (effect.equals("fire")) {
            player.setFireTicks(100);
        } else {
            player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 200, 0));
        }
        LocalDate before = LocalDate.now(ZoneOffset.UTC);
        useAmulet(interaction());
        assertToday(before, PlayerJournal.Milestone.PURIFY);
        assertTrue(player.getFireTicks() <= 0);
        assertFalse(player.hasPotionEffect(PotionEffectType.POISON));
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.CRAFT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-effects", "permission", "disabled", "denied", "offhand", "cooldown"})
    void unsuccessfulPurificationNeverAwardsAMilestone(String failure) {
        player.getInventory().setItemInMainHand(CelestialAmulet.create());
        if (!failure.equals("no-effects")) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 200, 0));
        }
        PlayerInteractEvent event = interaction();
        switch (failure) {
            case "permission" -> player.addAttachment(plugin, "celestialdash.amulet", false);
            case "disabled" -> {
                plugin.getConfig().set("celestial-amulet.enabled", false);
                plugin.loadSettings();
            }
            case "denied" -> event.setCancelled(true);
            case "offhand" -> event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR,
                    player.getInventory().getItemInMainHand(), null, BlockFace.SELF, EquipmentSlot.OFF_HAND);
            case "cooldown" -> {
                plugin.getConfig().set("celestial-amulet.cooldown-seconds", 60);
                plugin.loadSettings();
                useAmulet(interaction());
                player.getPersistentDataContainer().remove(key("journal_purify_date"));
                player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 200, 0));
            }
            default -> { }
        }
        useAmulet(event);
        assertNull(PlayerJournal.date(player, PlayerJournal.Milestone.PURIFY));
    }

    private CraftItemEvent craftEvent(TestCraftingInventory inventory, InventoryAction action) {
        return new CraftItemEvent(inventory.getRecipe(), view(player, inventory),
                InventoryType.SlotType.RESULT, 0,
                action == InventoryAction.MOVE_TO_OTHER_INVENTORY ? ClickType.SHIFT_LEFT : ClickType.LEFT,
                action);
    }

    private SimpleInventoryViewMock view(HumanEntity actor, TestCraftingInventory inventory) {
        return new SimpleInventoryViewMock(actor, inventory, player.getInventory(), InventoryType.WORKBENCH);
    }

    private PlayerInteractEvent interaction() {
        return new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR,
                player.getInventory().getItemInMainHand(), null, BlockFace.SELF, EquipmentSlot.HAND);
    }

    private void useAmulet(PlayerInteractEvent event) {
        try {
            handler.onUseAmulet(event);
        } catch (UnimplementedOperationException ignored) {
            // MockBukkit lacks cosmetic World#spawnParticle; all state changes precede it.
        }
    }

    private NamespacedKey key(String name) {
        return new NamespacedKey(plugin, name);
    }

    private void assertToday(LocalDate before, PlayerJournal.Milestone milestone) {
        LocalDate date = PlayerJournal.date(player, milestone);
        assertNotNull(date);
        assertTrue(date.equals(before) || date.equals(LocalDate.now(ZoneOffset.UTC)));
    }

    /** This MockBukkit release includes the result slot in getMatrix; real Bukkit does not. */
    private final class TestCraftingInventory extends WorkbenchInventoryMock {
        private ItemStack[] matrix = new ItemStack[9];

        private TestCraftingInventory() {
            super(player);
            for (int slot : new int[]{1, 3, 5, 7}) {
                matrix[slot] = TearUtils.createCelestialTear();
            }
            matrix[4] = new ItemStack(Material.NETHERITE_INGOT);
            setResult(CelestialAmulet.create());
        }

        @Override
        public ItemStack[] getMatrix() {
            return matrix;
        }

        @Override
        public void setMatrix(ItemStack[] matrix) {
            this.matrix = matrix;
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot == 0 ? getResult() : matrix[slot - 1];
        }

        @Override
        public Recipe getRecipe() {
            return Bukkit.getRecipe(CelestialAmulet.getRecipeKey());
        }
    }
}
