package com.minico.celestialdash;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class LanguageServiceTest {
    @TempDir
    Path directory;
    private final YamlConfiguration config = new YamlConfiguration();

    private LanguageService service() {
        return new LanguageService(directory, Logger.getLogger(getClass().getName()), () -> config);
    }

    @Test
    void loadsACustomLanguageAndUsesEnglishForMissingOrInvalidEntries() throws Exception {
        Files.writeString(directory.resolve("custom.yml"), "messages:\n  cooldown: 'Tiempo %seconds%'\n"
                + "  no-tears: 7\n", StandardCharsets.UTF_8);
        config.set("language", "custom");
        LanguageService languages = service();
        languages.reload();

        assertEquals("Tiempo %seconds%", languages.text("messages.cooldown"));
        assertEquals(LanguageService.bundled("en").text("messages.no-tears"), languages.text("messages.no-tears"));
        assertEquals(LanguageService.bundled("en").text("messages.no-admin-permission"),
                languages.text("messages.no-admin-permission"));
        assertEquals("external fallback", languages.text("unknown.key", "external fallback"));
    }

    @Test
    void preservesCustomLegacyStringsAndExplicitEmptyValuesWithoutWritingTheConfiguration() throws Exception {
        config.set("language", "custom");
        config.set("messages.cooldown", "&dOriginal %seconds%");
        config.set("messages.amulet-used", "");
        config.set("dash-action-bar.ready", "&aOld ready");
        config.set("resource-pack.prompt", "Old prompt");
        String originalConfig = config.saveToString();
        String catalogue = "messages:\n  cooldown: 'New language value'\n  amulet-used: 'Shown'\n";
        Files.writeString(directory.resolve("custom.yml"), catalogue, StandardCharsets.UTF_8);
        LanguageService languages = service();
        languages.reload();

        assertEquals("&dOriginal %seconds%", languages.text("messages.cooldown"));
        assertEquals("", languages.text("messages.amulet-used"));
        assertEquals("&aOld ready", languages.settingsConfiguration(config).getString("dash-action-bar.ready"));
        assertEquals("Old prompt", languages.settingsConfiguration(config).getString("resource-pack.prompt"));
        assertEquals(originalConfig, config.saveToString());
        assertEquals(catalogue, Files.readString(directory.resolve("custom.yml")));

        config.set("messages.cooldown", null);
        languages.reload();
        assertEquals("New language value", languages.text("messages.cooldown"));
    }

    @Test
    void legacyDefaultValuesAllowTheSelectedLanguageToTakeEffect() throws Exception {
        config.set("language", "custom");
        config.set("messages.cooldown", "&7Celestial Dash ready in &b%seconds%s&7.");
        config.set("dash-action-bar.ready", "&bCelestial Dash &7» &aReady");
        Files.writeString(directory.resolve("custom.yml"),
                "messages:\n  cooldown: 'Custom cooldown'\ndash-action-bar:\n  ready: 'Custom ready'\n");
        LanguageService languages = service();
        languages.reload();

        assertEquals("Custom cooldown", languages.text("messages.cooldown"));
        assertEquals("Custom ready", languages.settingsConfiguration(config).getString("dash-action-bar.ready"));
    }

    @Test
    void reloadReadsChangesAndPreservesGameplaySettingsInTheDetachedView() throws Exception {
        config.set("language", "custom");
        config.set("dash-strength", 3.2);
        config.set("celestial-amulet.uses", 5);
        Files.writeString(directory.resolve("custom.yml"), "dash-action-bar:\n  ready: 'First'\n");
        LanguageService languages = service();
        languages.reload();
        assertEquals("First", languages.text("dash-action-bar.ready"));

        Files.writeString(directory.resolve("custom.yml"), "dash-action-bar:\n  ready: 'Second'\n");
        languages.reload();
        assertEquals("Second", languages.text("dash-action-bar.ready"));
        assertEquals(3.2, languages.settingsConfiguration(config).getDouble("dash-strength"));
        assertEquals(5, languages.settingsConfiguration(config).getInt("celestial-amulet.uses"));
        assertFalse(config.contains("dash-action-bar.ready"));
        assertFalse(languages.settingsConfiguration(config).getBoolean("resource-pack.enabled"));
    }

    @Test
    void aMalformedFileUsesEnglishAndRetainsTheAdministratorFile() throws Exception {
        config.set("language", "custom");
        String malformed = "messages:\n  cooldown: [\n";
        Files.writeString(directory.resolve("custom.yml"), malformed);
        LanguageService languages = service();
        languages.reload();

        assertEquals(LanguageService.bundled("en").text("messages.cooldown"), languages.text("messages.cooldown"));
        assertEquals(malformed, Files.readString(directory.resolve("custom.yml")));
    }

    @Test
    void clientLocaleSelectsExactThenBaseThenEnglishSnapshots() throws Exception {
        Files.writeString(directory.resolve("es_mx.yml"), "test: 'Mexico'\n");
        Files.writeString(directory.resolve("es.yml"), "test: 'Spanish'\nbase-only: 'Base Spanish'\n");
        Files.writeString(directory.resolve("en.yml"), "test: 'English'\n");
        LanguageService languages = service();
        languages.reload();

        assertEquals("Mexico", languages.forLocale("es-MX").text("test"));
        assertEquals("Base Spanish", languages.forLocale("es-MX").text("base-only"));
        assertEquals("Spanish", languages.forLocale("es_AR").text("test"));
        assertEquals("English", languages.forLocale("unknown_locale").text("test"));
        Files.writeString(directory.resolve("es_mx.yml"), "test: 'Edited'\n");
        assertEquals("Mexico", languages.forLocale("es_mx").text("test"));
        languages.reload();
        assertEquals("Edited", languages.forLocale("es_mx").text("test"));
    }

    @Test
    void supportsEmptyAndImmutableListsAndFallsBackOnInvalidLists() throws Exception {
        config.set("language", "custom");
        Files.writeString(directory.resolve("custom.yml"), "empty: []\nlines: ['One', 'Two']\ninvalid: [1]\n");
        LanguageService languages = service();
        languages.reload();

        assertEquals(List.of(), languages.strings("empty", List.of("fallback")));
        assertEquals(List.of("One", "Two"), languages.strings("lines"));
        assertThrows(UnsupportedOperationException.class, () -> languages.strings("lines").add("Three"));
        assertEquals(List.of("fallback"), languages.strings("invalid", List.of("fallback")));
    }

    @Test
    void invalidLanguageNamesCannotReadOutsideTheLanguageDirectory() {
        config.set("language", "../secrets");
        LanguageService languages = service();
        languages.reload();

        assertEquals("en", languages.language());
        assertEquals(LanguageService.bundled("en").text("messages.cooldown"), languages.text("messages.cooldown"));
    }

    @Test
    void settingsViewRetainsBukkitDefaultsAndExplicitEmptyLists() {
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("dash-strength", 2.4);
        defaults.set("dash-blacklist-worlds", List.of("default_world"));
        config.setDefaults(defaults);
        config.set("dash-blacklist-worlds", List.of());
        LanguageService languages = service();
        languages.reload();

        var settings = languages.settingsConfiguration(config);
        assertEquals(config.getDouble("dash-strength"), settings.getDouble("dash-strength"));
        assertEquals(List.of(), settings.getStringList("dash-blacklist-worlds"));
        assertFalse(settings.contains("celestial-amulet.purifiable-effects"));
        assertFalse(settings.isSet("dash-strength"));
    }

    @Test
    void upgradesOldSpanishCataloguesInMemoryWithoutChangingExistingFallbackOrFiles() throws Exception {
        String oldCatalogue = "chronicle:\n  title: 'Mi crónica'\n  pages: ['Mi historia']\n";
        Files.writeString(directory.resolve("es.yml"), oldCatalogue, StandardCharsets.UTF_8);
        config.set("language", "es");
        LanguageService languages = service();
        languages.reload();

        assertEquals("Mi crónica", languages.text("chronicle.title"));
        assertEquals(List.of("Mi historia"), languages.strings("chronicle.pages"));
        assertEquals(LanguageService.bundled("es").strings("chronicle.epilogue-pages"),
                languages.strings("chronicle.epilogue-pages"));
        assertEquals(languages.strings("chronicle.epilogue-pages"),
                languages.forLocale("es_mx").strings("chronicle.epilogue-pages"));
        for (String key : List.of("challenge.progress", "challenge.completed", "challenge.unlocked",
                "journal.legacy", "journal.read-epilogue")) {
            assertEquals(LanguageService.bundled("es").text(key), languages.text(key));
            assertEquals(languages.text(key), languages.forLocale("es_mx").text(key));
        }
        // Existing partial-catalogue fallback stays English rather than becoming bundled Spanish.
        assertEquals(LanguageService.bundled("en").text("messages.cooldown"), languages.text("messages.cooldown"));
        assertEquals(oldCatalogue, Files.readString(directory.resolve("es.yml")));
    }

    @Test
    void customChallengeTextsAndEmptyEpiloguesRemainAuthoritativeWhileUnknownLanguagesUseEnglish() throws Exception {
        String custom = "chronicle:\n  title: 'Local chronicle'\n";
        Files.writeString(directory.resolve("custom.yml"), custom, StandardCharsets.UTF_8);
        config.set("language", "custom");
        LanguageService languages = service();
        languages.reload();
        assertEquals(LanguageService.bundled("en").strings("chronicle.epilogue-pages"),
                languages.strings("chronicle.epilogue-pages"));
        assertEquals(LanguageService.bundled("en").text("challenge.progress"), languages.text("challenge.progress"));
        assertEquals(custom, Files.readString(directory.resolve("custom.yml")));

        String customized = "chronicle:\n  epilogue-pages: ['A local ending']\nchallenge:\n"
                + "  progress: 'Local %progress%/%required%'\n  unlocked: ''\n";
        Files.writeString(directory.resolve("es.yml"), customized, StandardCharsets.UTF_8);
        config.set("language", "es");
        languages.reload();
        assertEquals(List.of("A local ending"), languages.strings("chronicle.epilogue-pages"));
        assertEquals("Local %progress%/%required%", languages.text("challenge.progress"));
        assertEquals("", languages.text("challenge.unlocked"));
        assertEquals(customized, Files.readString(directory.resolve("es.yml")));

        Files.writeString(directory.resolve("es.yml"), "chronicle:\n  epilogue-pages: []\n", StandardCharsets.UTF_8);
        languages.reload();
        assertEquals(List.of(), languages.strings("chronicle.epilogue-pages"));
    }

    @Test
    void regionalCatalogueInheritsCustomBaseChallengeTextsBeforeBundledFallback() throws Exception {
        Files.writeString(directory.resolve("es.yml"),
                "chronicle:\n  epilogue-pages: ['Base ending']\nchallenge:\n  progress: 'Base progress'\n");
        String regional = "chronicle:\n  title: 'Regional title'\n";
        Files.writeString(directory.resolve("es_mx.yml"), regional);
        LanguageService languages = service();
        languages.reload();

        assertEquals("Regional title", languages.forLocale("es-MX").text("chronicle.title"));
        assertEquals(List.of("Base ending"), languages.forLocale("es-MX").strings("chronicle.epilogue-pages"));
        assertEquals("Base progress", languages.forLocale("es-MX").text("challenge.progress"));
        assertEquals(regional, Files.readString(directory.resolve("es_mx.yml")));
    }
}
