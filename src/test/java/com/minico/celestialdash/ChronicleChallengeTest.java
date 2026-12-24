package com.minico.celestialdash;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import be.seeseemelk.mockbukkit.persistence.PersistentDataContainerMock;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class ChronicleChallengeTest {
    private ServerMock server;
    private CelestialDash plugin;
    private DashHandler handler;
    private PlayerMock player;
    private NamespacedKey progressKey;
    private final AtomicLong now = new AtomicLong(1_000_000L);

    @BeforeEach
    void setUp() throws Exception {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(CelestialDash.class);
        plugin.getConfig().set("double-dash.enabled", true);
        plugin.getConfig().set("double-dash.window-ms", 4000);
        plugin.getConfig().set("dash-cooldown-seconds", 10);
        plugin.getConfig().set("dash-particle-enabled", false);
        plugin.getConfig().set("dash-sound-enabled", false);
        plugin.getConfig().set("trail-enabled", false);
        plugin.getConfig().set("regen-duration-seconds", 0);
        notification("en", "&bChallenge complete");
        notification("es", "&bDesafío completado");
        plugin.loadSettings();
        handler = new DashHandler(plugin, plugin.getMessages(), now::get);
        server.getPluginManager().registerEvents(handler, plugin);
        player = server.addPlayer();
        player.addAttachment(plugin, "celestialdash.use", true);
        player.getInventory().setItemInMainHand(TearUtils.createCelestialTear(64));
        progressKey = new NamespacedKey(plugin, "chronicle_second_dashes");
        messages(player);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void onlySuccessfulSecondDashesAdvancePersonalPersistentProgress() {
        assertEquals(0, ChronicleChallenge.progress(player));
        assertFalse(ChronicleChallenge.unlocked(player));
        click();
        assertEquals(0, ChronicleChallenge.progress(player));
        click();
        assertEquals(1, ChronicleChallenge.progress(player));
        assertEquals(1, player.getPersistentDataContainer().get(progressKey, PersistentDataType.INTEGER));
        click(); // Cooldown after the second dash.
        assertEquals(1, ChronicleChallenge.progress(player));
        assertEquals(0, ChronicleChallenge.progress(server.addPlayer("OtherPlayer")));
    }

    @Test
    void expiresComboWithoutProgressAndDoesNotCountSingleDashesWhenDoubleDashIsDisabled() {
        click();
        now.addAndGet(4001);
        click();
        assertEquals(0, ChronicleChallenge.progress(player));
        plugin.getConfig().set("double-dash.enabled", false);
        plugin.loadSettings();
        for (int i = 0; i < 5; i++) {
            now.addAndGet(10_000);
            click();
        }
        assertEquals(0, ChronicleChallenge.progress(player));
    }

    @ParameterizedTest
    @ValueSource(strings = {"permission", "blacklisted-world", "denied-event", "offhand", "missing-tear"})
    void rejectedSecondDashDoesNotAdvance(String reason) {
        click();
        PlayerInteractEvent event = interaction(EquipmentSlot.HAND);
        switch (reason) {
            case "permission" -> player.addAttachment(plugin, "celestialdash.use", false);
            case "blacklisted-world" -> {
                plugin.getConfig().set("dash-blacklist-worlds", List.of(player.getWorld().getName()));
                plugin.loadSettings();
            }
            case "denied-event" -> event.setUseItemInHand(Event.Result.DENY);
            case "offhand" -> event = interaction(EquipmentSlot.OFF_HAND);
            case "missing-tear" -> player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
            default -> fail("Unknown rejection");
        }
        handler.onPlayerUseTear(event);
        assertEquals(0, ChronicleChallenge.progress(player));
        assertFalse(ChronicleChallenge.unlocked(player));
    }

    @Test
    void sendsLocalizedUnlockExactlyOnceAndCapsFurtherProgress() {
        plugin.getConfig().set("language", "es");
        plugin.getConfig().set("chronicle.language", "client");
        plugin.loadSettings();
        combo();
        combo();
        assertFalse(messages(player).contains("§bDesafío completado"));
        combo();
        assertTrue(ChronicleChallenge.unlocked(player));
        assertEquals(1, messages(player).stream().filter("§bDesafío completado"::equals).count());
        combo();
        combo();
        assertEquals(3, ChronicleChallenge.progress(player));
        assertEquals(3, player.getPersistentDataContainer().get(progressKey, PersistentDataType.INTEGER));
        assertFalse(messages(player).contains("§bDesafío completado"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"reconnect", "death", "world", "handler-restart", "settings-reload"})
    void contextChangesPreservePartialProgressAndNeverRepeatUnlock(String change) {
        combo();
        changeContext(change);
        assertEquals(1, ChronicleChallenge.progress(player));
        combo();
        combo();
        assertEquals(1, messages(player).stream().filter("§bChallenge complete"::equals).count());
        changeContext(change);
        assertTrue(ChronicleChallenge.unlocked(player));
        combo();
        assertEquals(3, ChronicleChallenge.progress(player));
        assertFalse(messages(player).contains("§bChallenge complete"));
    }

    @Test
    void restoredPersistentDataCarriesProgressAndUnlockWithoutAnyInMemoryState() {
        combo();
        combo();
        PlayerMock restored = server.addPlayer("RestoredPlayerData");
        restoreProgress(player, restored);
        assertEquals(2, ChronicleChallenge.progress(restored));
        assertFalse(ChronicleChallenge.unlocked(restored));
        ChronicleChallenge.recordSuccessfulSecondDash(plugin, restored);
        assertTrue(ChronicleChallenge.unlocked(restored));
        restoreProgress(restored, player);
        messages(player);
        combo();
        assertEquals(3, ChronicleChallenge.progress(player));
        assertFalse(messages(player).contains("§bChallenge complete"));
    }

    @Test
    void malformedSavedValuesAreBoundedAndWrongTypesStartAtZero() {
        player.getPersistentDataContainer().set(progressKey, PersistentDataType.INTEGER, -5);
        assertEquals(0, ChronicleChallenge.progress(player));
        combo();
        assertEquals(1, ChronicleChallenge.progress(player));
        player.getPersistentDataContainer().set(progressKey, PersistentDataType.INTEGER, 9);
        assertEquals(3, ChronicleChallenge.progress(player));
        assertTrue(ChronicleChallenge.unlocked(player));
        player.getPersistentDataContainer().set(progressKey, PersistentDataType.STRING, "invalid");
        assertEquals(0, ChronicleChallenge.progress(player));
        assertFalse(ChronicleChallenge.unlocked(player));
    }

    private void notification(String language, String message) throws Exception {
        File file = new File(plugin.getDataFolder(), "lang/" + language + ".yml");
        YamlConfiguration catalogue = YamlConfiguration.loadConfiguration(file);
        catalogue.set("challenge.unlocked", message);
        catalogue.save(file);
    }

    private void restoreProgress(PlayerMock source, PlayerMock target) {
        // This MockBukkit version implements its map serialization, but not the byte API.
        PersistentDataContainerMock stored = PersistentDataContainerMock.deserialize(
                ((PersistentDataContainerMock) source.getPersistentDataContainer()).serialize());
        target.getPersistentDataContainer().set(progressKey, PersistentDataType.INTEGER,
                stored.get(progressKey, PersistentDataType.INTEGER));
    }

    private void changeContext(String change) {
        switch (change) {
            case "reconnect" -> {
                assertTrue(player.disconnect());
                assertTrue(player.reconnect());
            }
            case "death" -> server.getPluginManager().callEvent(
                    new PlayerDeathEvent(player, new ArrayList<>(), 0, "test"));
            case "world" -> assertTrue(player.teleport(server.addSimpleWorld("other_" + now.get())
                    .getSpawnLocation()));
            case "handler-restart" -> {
                handler.stop();
                handler = new DashHandler(plugin, plugin.getMessages(), now::get);
            }
            case "settings-reload" -> plugin.loadSettings();
            default -> fail("Unknown context change");
        }
    }

    private void combo() {
        now.addAndGet(10_000);
        click();
        click();
    }

    private void click() {
        handler.onPlayerUseTear(interaction(EquipmentSlot.HAND));
    }

    private PlayerInteractEvent interaction(EquipmentSlot hand) {
        return new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR,
                player.getInventory().getItemInMainHand(), null, BlockFace.SELF, hand);
    }

    private static List<String> messages(PlayerMock target) {
        List<String> messages = new ArrayList<>();
        String message;
        while ((message = target.nextMessage()) != null) {
            messages.add(message);
        }
        return messages;
    }
}
