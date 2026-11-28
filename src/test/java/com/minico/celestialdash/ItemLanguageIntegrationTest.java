package com.minico.celestialdash;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("deprecation") // Checks item metadata on the oldest supported API.
class ItemLanguageIntegrationTest {
    private ServerMock server;
    private CelestialDash plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(CelestialDash.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void defaultTearsKeepTheSameMetadataAndStackWithPreviousItems() {
        ItemStack previous = TearUtils.createCelestialTear();
        ItemMeta legacy = previous.getItemMeta();
        legacy.setDisplayName(ChatColor.AQUA + "Celestial Tear");
        legacy.setLore(List.of(ChatColor.GRAY + "Forged by storm winds",
                ChatColor.GRAY + "A source of celestial mobility"));
        previous.setItemMeta(legacy);

        assertTrue(previous.isSimilar(TearUtils.createCelestialTear()));
    }

    @Test
    void changingLanguageKeepsExistingTearIdentityAndAmuletCapacity() {
        plugin.getConfig().set("celestial-amulet.uses", 5);
        plugin.loadSettings();
        plugin.refreshAmuletRecipe();
        ItemStack tear = TearUtils.createCelestialTear();
        ItemStack amulet = CelestialAmulet.create();
        NamespacedKey idKey = new NamespacedKey(plugin, "celestial_amulet_instance");
        String id = amulet.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        assertEquals(4, CelestialAmulet.consumeUse(amulet));

        plugin.getConfig().set("language", "es");
        plugin.getConfig().set("celestial-amulet.uses", 2);
        plugin.loadSettings();
        plugin.refreshAmuletRecipe();

        assertTrue(TearUtils.isCelestialTear(tear));
        assertEquals("Lágrima Celestial", ChatColor.stripColor(TearUtils.createCelestialTear()
                .getItemMeta().getDisplayName()));
        assertEquals("Amuleto Celestial", ChatColor.stripColor(CelestialAmulet.create()
                .getItemMeta().getDisplayName()));
        assertEquals(3, CelestialAmulet.consumeUse(amulet));
        assertEquals(5, CelestialAmulet.getMaxUses(amulet));
        assertEquals("Usos: 3/5", ChatColor.stripColor(amulet.getItemMeta().getLore().get(2)));
        assertEquals(id, amulet.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING));
    }

    @Test
    void oldEnglishLoreRecoversCapacityAfterSwitchingToSpanish() {
        ItemStack amulet = CelestialAmulet.create();
        ItemMeta meta = amulet.getItemMeta();
        meta.getPersistentDataContainer().remove(new NamespacedKey(plugin, "celestial_amulet_max_uses"));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "celestial_amulet_uses"),
                PersistentDataType.INTEGER, 4);
        meta.setLore(List.of(ChatColor.DARK_AQUA + "Uses: " + ChatColor.AQUA + "4/7"));
        amulet.setItemMeta(meta);
        plugin.getConfig().set("language", "es");
        plugin.loadSettings();

        assertEquals(7, CelestialAmulet.getMaxUses(amulet));
        assertEquals(3, CelestialAmulet.consumeUse(amulet));
        assertEquals("Usos: 3/7", ChatColor.stripColor(amulet.getItemMeta().getLore().get(2)));
    }

    @Test
    void reloadAppliesEditedBookPagesAndDeliveryWithoutRecompiling() throws Exception {
        File english = new File(plugin.getDataFolder(), "lang/en.yml");
        YamlConfiguration texts = YamlConfiguration.loadConfiguration(english);
        texts.set("chronicle.title", "A custom account");
        texts.set("chronicle.author", "Server author");
        texts.set("chronicle.pages", List.of("Custom story one.", "Custom story two."));
        texts.set("chronicle.delivery-message", "Custom book delivery");
        texts.save(english);
        plugin.saveConfig();
        assertTrue(server.dispatchCommand(server.getConsoleSender(), "cdash reload"));

        PlayerMock player = server.addPlayer("TranslatedReader");
        ItemStack item = player.getInventory().all(org.bukkit.Material.WRITTEN_BOOK).values().iterator().next();
        BookMeta book = (BookMeta) item.getItemMeta();
        assertEquals("A custom account", book.getTitle());
        assertEquals("Server author", book.getAuthor());
        assertTrue(String.join(" ", book.getPages()).replace('\n', ' ').contains("Custom story one."));
        assertTrue(plugin.getChronicleHandler().isChronicle(item));
        assertEquals("Custom book delivery", plugin.getLanguages().forLocale("en_us").text("chronicle.delivery-message"));
        assertTrue(player.disconnect());
        assertTrue(player.reconnect());
        assertEquals(1, player.getInventory().all(org.bukkit.Material.WRITTEN_BOOK).values().stream()
                .mapToInt(ItemStack::getAmount).sum());
    }

    @Test
    void chronicleCanUseServerLanguageAndPartialClientTranslationsFallBackToEnglish() throws Exception {
        File custom = new File(plugin.getDataFolder(), "lang/ca.yml");
        YamlConfiguration texts = new YamlConfiguration();
        texts.set("chronicle.title", "El cel cau");
        texts.save(custom);
        plugin.getConfig().set("language", "es");
        plugin.getConfig().set("chronicle.language", "server");
        plugin.loadSettings();

        PlayerMock player = server.addPlayer("ServerLanguageReader");
        BookMeta serverBook = (BookMeta) player.getInventory().all(org.bukkit.Material.WRITTEN_BOOK)
                .values().iterator().next().getItemMeta();
        assertEquals("El cielo que cae", serverBook.getTitle());
        BookMeta customBook = (BookMeta) CelestialChronicle.create(new NamespacedKey(plugin, "custom"),
                plugin.getLanguages().forLocale("ca_es")).getItemMeta();
        assertEquals("El cel cau", customBook.getTitle());
        assertEquals("Dr. Elian Voss", customBook.getAuthor());
        assertTrue(customBook.getPage(1).startsWith("When the old"));
    }
}
