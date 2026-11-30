package com.minico.celestialdash;

import be.seeseemelk.mockbukkit.MockBukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("deprecation")
class ChronicleReaderTest {
    @TempDir Path temporary;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void everyBundledEpilogueUsesTwoComfortablePagesWithoutLosingText() {
        for (String code : List.of("en", "es", "pt", "it", "fr", "ru")) {
            LanguageService language = LanguageService.bundled(code);
            List<String> paragraphs = ChronicleReader.paragraphs(language, true);
            List<String> pages = ChronicleBookLayout.paginate(paragraphs);
            assertEquals(2, pages.size(), code);
            assertEquals(compact(String.join("", paragraphs)), compact(String.join("", pages)), code);
            assertTrue(pages.get(1).lines().count() >= 4, code);
            for (String page : pages) {
                assertTrue(page.lines().count() <= 12, code);
                assertFalse(page.startsWith("\n"), code);
                assertFalse(page.endsWith("\n"), code);
                for (String line : page.split("\n")) {
                    assertTrue(ChronicleBookLayout.lineWidth(line) <= 108, code + ": " + line);
                }
            }
        }
    }

    @Test
    void modernParagraphsContainNoEditorialWrapsAndKeepEveryPublishedWord() {
        for (String code : List.of("en", "es", "pt", "it", "fr", "ru")) {
            LanguageService language = LanguageService.bundled(code);
            for (boolean epilogue : List.of(false, true)) {
                List<String> source = language.strings(epilogue ? "chronicle.epilogue-pages" : "chronicle.pages");
                List<String> paragraphs = ChronicleReader.paragraphs(language, epilogue);
                assertTrue(paragraphs.stream().noneMatch(p -> p.contains("\n") || p.contains("\r")));
                assertEquals(compact(String.join("", source)), compact(String.join("", paragraphs)), code);
            }
        }
    }

    @Test
    void baseAndEpilogueAreSeparateVirtualBooksWithoutPhysicalBookIdentity() {
        LanguageService language = LanguageService.bundled("en");
        BookMeta base = (BookMeta) ChronicleReader.createBook(language, false).getItemMeta();
        BookMeta epilogue = (BookMeta) ChronicleReader.createBook(language, true).getItemMeta();
        assertFalse(base.getPages().get(0).startsWith("Epilogue"));
        assertTrue(epilogue.getPages().get(0).startsWith("Epilogue"));
        assertTrue(base.getPersistentDataContainer().getKeys().isEmpty());
        assertTrue(epilogue.getPersistentDataContainer().getKeys().isEmpty());
        assertFalse(base.hasEnchants());
        assertEquals(2, epilogue.getPageCount());
    }

    @Test
    void oldApiOpensOneBookWithoutTouchingPlayerStateOrInventory() {
        AtomicReference<ItemStack> opened = new AtomicReference<>();
        List<String> calls = new ArrayList<>();
        Player reader = (Player) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, arguments) -> {
                    calls.add(method.getName());
                    if (method.getName().equals("openBook") && arguments[0] instanceof ItemStack book) {
                        opened.set(book);
                        return null;
                    }
                    throw new AssertionError("Reader touched player state: " + method.getName());
                });
        ChronicleReader.open(reader, LanguageService.bundled("es"), true);
        assertNotNull(opened.get());
        assertEquals(List.of("openBook"), calls);
        assertTrue(((BookMeta) opened.get().getItemMeta()).getPage(1).startsWith("Epílogo"));
    }

    @Test
    void customLongWordsAndSupplementaryCharactersSurviveEveryPage() {
        String text = "W".repeat(450) + " " + "𐍈".repeat(90) + " 끝 " + "x".repeat(200);
        List<String> pages = ChronicleBookLayout.paginate(List.of(text));
        assertEquals(compact(text), compact(String.join("", pages)));
        for (String page : pages) {
            assertTrue(page.lines().count() <= 12);
            for (String line : page.split("\n")) {
                assertTrue(ChronicleBookLayout.lineWidth(line) <= 108);
                assertFalse(Character.isHighSurrogate(line.charAt(line.length() - 1)));
                assertFalse(Character.isLowSurrogate(line.charAt(0)));
            }
        }
    }

    @Test
    void administratorParagraphsRemainAuthoritativeIncludingAnEmptyEpilogue() throws Exception {
        Path directory = temporary.resolve("lang");
        Files.createDirectories(directory);
        YamlConfiguration custom = new YamlConfiguration();
        custom.set("chronicle.pages", List.of("Custom\nwrapped prose.\n\nA second paragraph."));
        custom.set("chronicle.epilogue-pages", List.of());
        custom.save(directory.resolve("en.yml").toFile());
        YamlConfiguration config = new YamlConfiguration();
        config.set("language", "en");
        LanguageService language = new LanguageService(directory, Logger.getAnonymousLogger(), () -> config);
        language.reload();
        assertEquals(List.of("Custom wrapped prose.", "A second paragraph."), ChronicleReader.paragraphs(language, false));
        assertEquals(List.of(), ChronicleReader.paragraphs(language, true));
        assertEquals(List.of(""), ChronicleBookLayout.paginate(ChronicleReader.paragraphs(language, true)));
    }

    private static String compact(String text) {
        return text.replaceAll("\\s+", "");
    }
}
