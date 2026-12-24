package com.minico.celestialdash;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("deprecation") // Exercises book pages on the oldest supported API.
class ChronicleEpilogueTest {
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
    void appendsLocalizedEpiloguesOnNewPagesWithoutChangingOriginalStory() {
        Map<String, String> headings = Map.of("en", "Epilogue", "es", "Epílogo", "pt", "Epílogo",
                "it", "Epilogo", "fr", "Épilogue", "ru", "Эпилог", "de", "Epilogue");
        headings.forEach((code, heading) -> {
            LanguageService language = LanguageService.bundled(code);
            NamespacedKey key = new NamespacedKey(plugin, "epilogue_test");
            BookMeta original = (BookMeta) CelestialChronicle.create(key, language).getItemMeta();
            BookMeta extended = (BookMeta) CelestialChronicle.create(key, language, true).getItemMeta();

            assertEquals(original.getTitle(), extended.getTitle());
            assertEquals(original.getAuthor(), extended.getAuthor());
            assertEquals(original.getPages(), extended.getPages().subList(0, original.getPageCount()));
            assertTrue(extended.getPage(original.getPageCount() + 1).startsWith(heading), code);
            assertFalse(extended.hasEnchants());
            for (String page : extended.getPages()) {
                assertTrue(page.lines().count() <= 11, code);
                for (String line : page.split("\n", -1)) {
                    assertTrue(line.length() <= 16, code + ": " + line);
                }
            }
        });
    }

    @Test
    void newCopiesReflectTheRecipientUnlockAndKeepOldCopiesUntouchedAcrossReconnects() {
        plugin.getConfig().set("language", "es");
        plugin.getConfig().set("chronicle.language", "server");
        plugin.loadSettings();
        PlayerMock reader = server.addPlayer("EpilogueReader");
        ItemStack oldCopy = reader.getInventory().all(Material.WRITTEN_BOOK).values().iterator().next();
        ItemStack savedCopy = oldCopy.clone();
        int originalPages = ((BookMeta) oldCopy.getItemMeta()).getPageCount();

        reader.getPersistentDataContainer().set(new NamespacedKey(plugin, "chronicle_second_dashes"),
                PersistentDataType.INTEGER, ChronicleChallenge.REQUIRED_SECOND_DASHES);
        plugin.getChronicleHandler().deliverChronicle(reader);

        assertEquals(savedCopy, oldCopy);
        List<ItemStack> copies = List.copyOf(reader.getInventory().all(Material.WRITTEN_BOOK).values());
        assertEquals(2, copies.size());
        BookMeta extended = copies.stream().map(item -> (BookMeta) item.getItemMeta())
                .filter(meta -> meta.getPageCount() > originalPages).findFirst().orElseThrow();
        assertEquals("El cielo que cae", extended.getTitle());
        assertTrue(extended.getPage(originalPages + 1).startsWith("Epílogo"));
        assertEquals(((BookMeta) savedCopy.getItemMeta()).getPages(), extended.getPages().subList(0, originalPages));

        PlayerMock lockedReader = server.addPlayer("LockedReader");
        plugin.getChronicleHandler().deliverChronicle(lockedReader);
        assertEquals(2, lockedReader.getInventory().all(Material.WRITTEN_BOOK).values().stream()
                .mapToInt(ItemStack::getAmount).sum());
        assertTrue(lockedReader.getInventory().all(Material.WRITTEN_BOOK).values().stream()
                .allMatch(item -> ((BookMeta) item.getItemMeta()).getPageCount() == originalPages));

        assertTrue(reader.disconnect());
        assertTrue(reader.reconnect());
        assertTrue(ChronicleChallenge.unlocked(reader));
        assertEquals(2, reader.getInventory().all(Material.WRITTEN_BOOK).values().stream()
                .mapToInt(ItemStack::getAmount).sum());
        assertTrue(reader.getInventory().all(Material.WRITTEN_BOOK).values().stream().anyMatch(savedCopy::equals));
    }
}
