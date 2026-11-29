package com.minico.celestialdash;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates the one-time written chronicle that introduces CelestialDash lore.
 */
final class CelestialChronicle {

    private static final String GLINT_OVERRIDE_METHOD = "setEnchantmentGlint" + "Override";
    // Resolving this optional API once avoids scanning ItemMeta methods for every chronicle.
    // A null value deliberately preserves support for servers that predate the override.
    private static final Method GLINT_OVERRIDE = findGlintOverride();
    private static final int MAX_CHARACTERS_PER_LINE = 16;
    private static final int MAX_LINES_PER_PAGE = 11;

    private CelestialChronicle() {
    }

    @SuppressWarnings("deprecation") // Uses legacy String pages for the oldest supported server API.
    static ItemStack create(String clientLocale, NamespacedKey chronicleKey) {
        return create(chronicleKey, LanguageService.bundled(clientLocale));
    }

    @SuppressWarnings("deprecation") // Uses String pages for the oldest supported API.
    static ItemStack create(NamespacedKey chronicleKey, LanguageService languages) {
        return create(chronicleKey, languages, false);
    }

    @SuppressWarnings("deprecation") // Uses String pages for the oldest supported API.
    static ItemStack create(NamespacedKey chronicleKey, LanguageService languages, boolean includeEpilogue) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        ItemMeta itemMeta = book.getItemMeta();
        if (!(itemMeta instanceof BookMeta meta)) {
            return book;
        }

        String title = languages.text("chronicle.title");
        // Bukkit titles are limited to 32 characters on supported versions.
        meta.setTitle(title.length() > 32 ? title.substring(0, 32) : title);
        meta.setAuthor(languages.text("chronicle.author"));
        List<String> pages = new ArrayList<>(paginate(String.join("\n\n", languages.strings("chronicle.pages"))));
        if (includeEpilogue) {
            // Paginate separately so the original story always retains its exact page boundaries.
            pages.addAll(paginate(String.join("\n\n",
                    languages.strings("chronicle.epilogue-pages"))));
        }
        meta.setPages(pages);
        meta.getPersistentDataContainer().set(chronicleKey, PersistentDataType.BYTE, (byte) 1);
        applyVisualGlint(meta);
        book.setItemMeta(meta);
        return book;
    }

    static String deliveryMessage(String clientLocale) {
        return LanguageService.bundled(clientLocale).text("chronicle.delivery-message");
    }

    private static List<String> paginate(String text) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.strip().split("\\R\\s*\\R")) {
            if (!lines.isEmpty()) {
                lines.add("");
            }
            lines.addAll(wrapParagraph(paragraph));
        }

        List<String> pages = new ArrayList<>();
        List<String> currentPage = new ArrayList<>();
        for (String line : lines) {
            if (currentPage.isEmpty() && line.isEmpty()) {
                continue;
            }
            if (currentPage.size() == MAX_LINES_PER_PAGE) {
                pages.add(String.join("\n", currentPage));
                currentPage.clear();
            }
            currentPage.add(line);
        }
        if (!currentPage.isEmpty()) {
            pages.add(String.join("\n", currentPage));
        }
        return List.copyOf(pages);
    }

    private static List<String> wrapParagraph(String paragraph) {
        String normalized = paragraph.replaceAll("\\s+", " ").trim();
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : normalized.split(" ")) {
            if (word.length() > MAX_CHARACTERS_PER_LINE) {
                appendLine(lines, line);
                for (int start = 0; start < word.length(); start += MAX_CHARACTERS_PER_LINE) {
                    int end = Math.min(start + MAX_CHARACTERS_PER_LINE, word.length());
                    lines.add(word.substring(start, end));
                }
                continue;
            }

            if (line.isEmpty()) {
                line.append(word);
            } else if (line.length() + 1 + word.length() <= MAX_CHARACTERS_PER_LINE) {
                line.append(' ').append(word);
            } else {
                appendLine(lines, line);
                line.append(word);
            }
        }
        appendLine(lines, line);
        return lines;
    }

    private static void appendLine(List<String> lines, StringBuilder line) {
        if (!line.isEmpty()) {
            lines.add(line.toString());
            line.setLength(0);
        }
    }

    /**
     * Adds only the native visual glint when the running server exposes its API.
     * Older 1.20 servers do not offer a non-enchantment glint override, so they
     * receive an ordinary written book rather than a fake enchantment.
     */
    private static void applyVisualGlint(ItemMeta meta) {
        if (GLINT_OVERRIDE == null) {
            return;
        }

        try {
            GLINT_OVERRIDE.invoke(meta, Boolean.TRUE);
        } catch (ReflectiveOperationException ignored) {
            // The chronicle remains usable if a server cannot invoke the optional override.
        }
    }

    private static Method findGlintOverride() {
        for (Method method : ItemMeta.class.getMethods()) {
            if (!method.getName().equals(GLINT_OVERRIDE_METHOD)
                    || method.getParameterCount() != 1
                    || method.getParameterTypes()[0] != Boolean.class) {
                continue;
            }

            return method;
        }
        return null;
    }
}
