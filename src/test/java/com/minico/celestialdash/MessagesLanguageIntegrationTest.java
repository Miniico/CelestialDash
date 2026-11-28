package com.minico.celestialdash;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesLanguageIntegrationTest {
    private ServerMock server;
    private CelestialDash plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(CelestialDash.class);
        plugin.getConfig().set("chronicle.enabled", false);
        plugin.getConfig().set("chronicle.notification-enabled", false);
        plugin.getConfig().set("resource-pack.enabled", false);
        plugin.loadSettings();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void commandsUseTheSelectedFileAndReloadEditedTranslations() throws IOException {
        YamlConfiguration custom = new YamlConfiguration();
        custom.set("messages.usage-help", "&aAyuda /%label% help");
        custom.set("messages.no-admin-permission", "&cAcceso reservado");
        custom.set("messages.give-success", "&a%player% recibe %amount% lágrimas");
        custom.set("messages.config-reloaded", "&aIdioma actualizado");
        write(custom);
        plugin.getConfig().set("language", "custom");
        plugin.saveConfig();

        server.dispatchCommand(server.getConsoleSender(), "cdash reload");
        assertTrue(consoleMessages().contains("Idioma actualizado"));
        PlayerMock reader = server.addPlayer("LanguageReader");
        reader.setOp(false);
        reader.addAttachment(plugin, "celestialdash.admin", false);
        reader.addAttachment(plugin, "celestialdash.chronicle", false);
        drain(reader);
        server.dispatchCommand(reader, "celestial help");
        assertTrue(drain(reader).contains("Ayuda /celestial help"));
        server.dispatchCommand(reader, "cdash give LanguageReader 2");
        assertEquals(List.of("Acceso reservado"), drain(reader));

        server.dispatchCommand(server.getConsoleSender(), "cdash give LanguageReader 2");
        assertTrue(consoleMessages().contains("LanguageReader recibe 2 lágrimas"));

        custom.set("messages.no-admin-permission", "&6Permiso necesario");
        write(custom);
        server.dispatchCommand(server.getConsoleSender(), "cdash reload");
        consoleMessages();
        server.dispatchCommand(reader, "cdash give LanguageReader 1");
        assertEquals(List.of("Permiso necesario"), drain(reader));
    }

    @Test
    void missingTranslationsUseEnglishAndEmptyTextSuppressesDropNotice() throws IOException {
        YamlConfiguration custom = new YamlConfiguration();
        custom.set("messages.tear-drop", "");
        write(custom);
        plugin.getConfig().set("language", "custom");
        plugin.getMessages().reload();

        assertEquals("Player not found: Nobody", plain(plugin.getMessages().formatPlayerNotFound("Nobody")));
        PlayerMock reader = server.addPlayer("SilentReader");
        drain(reader);
        plugin.getMessages().sendTearDropMessage(reader);
        assertTrue(drain(reader).isEmpty());
        assertEquals("Purified! Celestial Amulet: 2/5 charges",
                plain(plugin.getMessages().formatAmuletUsedActionBar(2, 5)));
    }

    @Test
    void translatedHudAndPackPromptAreLoadedWithGameplaySettings() throws IOException {
        YamlConfiguration custom = new YamlConfiguration();
        custom.set("dash-action-bar.ready", "&aSalto listo");
        custom.set("dash-action-bar.cooldown", "&eEspera %seconds%s");
        custom.set("dash-action-bar.second-dash", "&bSegundo salto %seconds%s");
        custom.set("resource-pack.prompt", "&bDescarga las texturas celestiales");
        write(custom);
        plugin.getConfig().set("language", "custom");
        plugin.loadSettings();

        assertEquals("&aSalto listo", plugin.getSettings().actionBar().readyMessage());
        assertEquals("&eEspera %seconds%s", plugin.getSettings().actionBar().cooldownMessage());
        assertEquals("&bSegundo salto %seconds%s", plugin.getSettings().actionBar().secondDashMessage());
        assertEquals("&bDescarga las texturas celestiales", plugin.getSettings().resourcePack().prompt());
        assertEquals(10_000L, plugin.getSettings().dash().cooldownMs());
    }

    private void write(YamlConfiguration config) throws IOException {
        File file = new File(plugin.getDataFolder(), "lang/custom.yml");
        assertTrue(file.getParentFile().isDirectory() || file.getParentFile().mkdirs());
        config.save(file);
    }

    private List<String> consoleMessages() {
        List<String> result = new ArrayList<>();
        String message;
        while ((message = server.getConsoleSender().nextMessage()) != null) {
            result.add(plain(message));
        }
        return result;
    }

    private List<String> drain(PlayerMock player) {
        List<String> result = new ArrayList<>();
        String message;
        while ((message = player.nextMessage()) != null) {
            result.add(plain(message));
        }
        return result;
    }

    @SuppressWarnings("deprecation")
    private String plain(String message) {
        return ChatColor.stripColor(message);
    }
}
