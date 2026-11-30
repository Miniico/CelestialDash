package com.minico.celestialdash;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;

/** Loads administrator-owned language files and preserves pre-language text customizations. */
public final class LanguageService {
    private static final List<String> BUNDLED_LANGUAGES = List.of("en", "es", "pt", "it", "fr", "ru");
    private final Path directory;
    private final Logger logger;
    private final Supplier<FileConfiguration> configuration;
    private final YamlConfiguration english;
    private final YamlConfiguration legacyDefaults;
    private Map<String, Object> active = Map.of();
    private Map<String, Map<String, Object>> catalogues = Map.of();
    private String language = "en";

    public LanguageService(JavaPlugin plugin) {
        this(plugin.getDataFolder().toPath().resolve("lang"), plugin.getLogger(), plugin::getConfig);
    }

    LanguageService(Path directory, Logger logger, Supplier<FileConfiguration> configuration) {
        this.directory = directory;
        this.logger = logger;
        this.configuration = configuration;
        english = resource("en");
        legacyDefaults = resource("legacy-defaults");
    }

    private LanguageService(String code) {
        directory = null;
        logger = Logger.getLogger(LanguageService.class.getName());
        configuration = null;
        english = resource("en");
        legacyDefaults = new YamlConfiguration();
        language = normalize(code).split("_", 2)[0];
        active = leafValues(resource(language));
    }

    public static LanguageService bundled(String languageCode) {
        return new LanguageService(languageCode);
    }

    public String language() {
        return language;
    }

    public void reload() {
        if (configuration != null) {
            reload(configuration.get());
        }
    }

    public void reload(FileConfiguration config) {
        if (directory == null) {
            return;
        }
        String requested = normalize(config.getString("language", "en"));
        try {
            Files.createDirectories(directory);
            for (String code : BUNDLED_LANGUAGES) {
                Path target = directory.resolve(code + ".yml");
                if (!Files.exists(target)) {
                    try (InputStream input = LanguageService.class.getClassLoader().getResourceAsStream("lang/" + code + ".yml")) {
                        if (input != null) {
                            Files.copy(input, target);
                        }
                    }
                }
            }
        } catch (IOException exception) {
            logger.warning("Cannot create language files: " + exception.getMessage());
        }
        Map<String, Map<String, Object>> loaded = new LinkedHashMap<>();
        try (var files = Files.list(directory)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".yml")).toList()) {
                String code = file.getFileName().toString().replaceFirst("\\.yml$", "");
                if (!code.equals(normalize(code)) || code.equals("legacy-defaults")) {
                    continue;
                }
                try {
                    // Supply new features in the matching language on existing installations.
                    // Disk entries (including empty lists) remain authoritative; never rewrite them.
                    Map<String, Object> texts = new LinkedHashMap<>();
                    leafValues(resource(code)).forEach((key, value) -> {
                        if (key.startsWith("challenge.") || key.startsWith("journal.")
                                || key.equals("chronicle.epilogue-pages")) {
                            texts.put(key, value);
                        }
                    });
                    texts.putAll(leafValues(read(file)));
                    loaded.put(code, Map.copyOf(texts));
                } catch (IOException | InvalidConfigurationException exception) {
                    logger.warning("Cannot load language '" + code + "': " + exception.getMessage());
                }
            }
        } catch (IOException exception) {
            logger.warning("Cannot scan language files: " + exception.getMessage());
        }
        catalogues = Map.copyOf(loaded);
        if (!catalogues.containsKey(requested)) {
            logger.warning("Language '" + requested + "' is unavailable. Using English for missing text.");
        }
        Map<String, Object> texts = new LinkedHashMap<>(catalogues.getOrDefault(requested, Map.of()));
        legacyDefaults.getValues(true).forEach((key, defaultValue) -> {
            Object value = config.get(key);
            if (defaultValue instanceof String && value instanceof String && !value.equals(defaultValue)) {
                texts.put(key, value);
            }
        });
        language = requested;
        active = Map.copyOf(texts);
    }

    public String text(String key) {
        return text(key, "");
    }

    public String text(String key, String fallback) {
        Object value = active.get(key);
        if (value instanceof String text) {
            return text;
        }
        Object englishText = catalogues.getOrDefault("en", Map.of()).get(key);
        if (englishText instanceof String text) {
            return text;
        }
        Object defaultValue = english.get(key);
        return defaultValue instanceof String text ? text : fallback;
    }

    public List<String> strings(String key) {
        return strings(key, List.of());
    }

    public List<String> strings(String key, List<String> fallback) {
        Object value = active.get(key);
        if (isStringList(value)) {
            return copyList(value);
        }
        Object englishText = catalogues.getOrDefault("en", Map.of()).get(key);
        if (isStringList(englishText)) {
            return copyList(englishText);
        }
        Object defaultValue = english.get(key);
        return isStringList(defaultValue) ? copyList(defaultValue) : List.copyOf(fallback);
    }

    /** A detached view lets typed settings use localized HUD text without changing config.yml. */
    FileConfiguration settingsConfiguration(FileConfiguration config) {
        YamlConfiguration copy = new YamlConfiguration();
        if (config.getDefaults() != null) {
            copy.setDefaults(config.getDefaults());
        }
        copy.options().copyDefaults(config.options().copyDefaults());
        config.getValues(true).forEach((key, value) -> {
            if (!(value instanceof ConfigurationSection)) {
                copy.set(key, value);
            }
        });
        for (String key : List.of("dash-action-bar.ready", "dash-action-bar.cooldown",
                "dash-action-bar.second-dash", "resource-pack.prompt")) {
            copy.set(key, text(key, legacyDefaults.getString(key, "")));
        }
        return copy;
    }

    /** Uses an exact client locale, its language prefix, then the English catalogue. */
    public LanguageService forLocale(String clientLocale) {
        String code = normalize(clientLocale);
        if (!catalogues.containsKey(code)) {
            code = code.split("_", 2)[0];
        }
        if (!catalogues.containsKey(code)) {
            code = "en";
        }
        return new LanguageService(this, code);
    }

    private LanguageService(LanguageService source, String code) {
        directory = null;
        configuration = null;
        logger = source.logger;
        english = source.english;
        legacyDefaults = source.legacyDefaults;
        catalogues = source.catalogues;
        language = code;
        Map<String, Object> texts = new LinkedHashMap<>(catalogues.getOrDefault(code.split("_", 2)[0], Map.of()));
        texts.putAll(catalogues.getOrDefault(code, Map.of()));
        active = Map.copyOf(texts);
    }

    private static String normalize(String input) {
        String code = input == null ? "en" : input.trim().toLowerCase(java.util.Locale.ROOT).replace('-', '_');
        return code.matches("[a-z0-9]+(?:_[a-z0-9]+)*") ? code : "en";
    }

    private static YamlConfiguration resource(String code) {
        try (InputStream stream = LanguageService.class.getClassLoader().getResourceAsStream("lang/" + code + ".yml")) {
            if (stream == null) {
                return new YamlConfiguration();
            }
            return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read bundled language " + code, exception);
        }
    }

    private static YamlConfiguration read(Path path) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(Files.readString(path, StandardCharsets.UTF_8));
        return yaml;
    }

    private static Map<String, Object> leafValues(YamlConfiguration yaml) {
        Map<String, Object> values = new LinkedHashMap<>();
        yaml.getValues(true).forEach((key, value) -> {
            if (value instanceof String || isStringList(value)) {
                values.put(key, value instanceof List<?> ? copyList(value) : value);
            }
        });
        return Map.copyOf(values);
    }

    private static boolean isStringList(Object value) {
        return value instanceof List<?> list && list.stream().allMatch(String.class::isInstance);
    }

    private static List<String> copyList(Object value) {
        return ((List<?>) value).stream().map(String.class::cast).toList();
    }
}
