package com.minico.celestialdash;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Opens a disposable reader without changing inventory, progress, or existing books. */
final class ChronicleReader {
    private static final NativeDialog DIALOG = NativeDialog.detect();

    private ChronicleReader() {
    }

    /** The caller must authorize epilogue access before passing {@code true}. */
    static void open(Player player, LanguageService language, boolean epilogue) {
        List<String> paragraphs = paragraphs(language, epilogue);
        String title = language.text(epilogue ? "journal.epilogue-title" : "chronicle.title");
        if (DIALOG == null || !DIALOG.open(player, title, paragraphs)) {
            player.openBook(createBook(language, epilogue));
        }
    }

    static List<String> paragraphs(LanguageService language, boolean epilogue) {
        List<String> paragraphs = new ArrayList<>();
        for (String source : language.strings(epilogue ? "chronicle.epilogue-pages" : "chronicle.pages")) {
            for (String paragraph : source.strip().split("\\R\\s*\\R")) {
                // YAML literal blocks contain editorial wraps; the client owns wrapping in dialogs.
                String text = paragraph.replaceAll("\\s+", " ").strip();
                if (!text.isEmpty()) {
                    paragraphs.add(text);
                }
            }
        }
        return List.copyOf(paragraphs);
    }

    @SuppressWarnings("deprecation") // Bukkit String pages keep this path available on Spigot 1.20.
    static ItemStack createBook(LanguageService language, boolean epilogue) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        String title = language.text(epilogue ? "journal.epilogue-title" : "chronicle.title");
        int titleEnd = Math.min(32, title.length());
        if (titleEnd < title.length() && titleEnd > 0 && Character.isHighSurrogate(title.charAt(titleEnd - 1))) {
            titleEnd--;
        }
        meta.setTitle(title.substring(0, titleEnd));
        meta.setAuthor(language.text("chronicle.author"));
        meta.setPages(ChronicleBookLayout.paginate(paragraphs(language, epilogue)));
        book.setItemMeta(meta);
        return book;
    }

    /**
     * Only public Paper/Adventure API is reflected. Loading this class on Spigot never resolves
     * modern types in a signature, and an unavailable or changed API falls back to openBook.
     */
    private record NativeDialog(Method componentText, Method plainMessage, Method baseBuilder,
                                Method body, Method escape, Method buildBase, Method notice,
                                Method create, Method empty, Method base, Method type, Method show) {
        static NativeDialog detect() {
            try {
                ClassLoader loader = ChronicleReader.class.getClassLoader();
                Class<?> component = Class.forName("net.kyori.adventure.text.Component", false, loader);
                Class<?> dialog = Class.forName("io.papermc.paper.dialog.Dialog", false, loader);
                Class<?> dialogLike = Class.forName("net.kyori.adventure.dialog.DialogLike", false, loader);
                Class<?> dialogBase = Class.forName("io.papermc.paper.registry.data.dialog.DialogBase", false, loader);
                Class<?> baseBuilder = Class.forName("io.papermc.paper.registry.data.dialog.DialogBase$Builder", false, loader);
                Class<?> dialogBody = Class.forName("io.papermc.paper.registry.data.dialog.body.DialogBody", false, loader);
                Class<?> dialogType = Class.forName("io.papermc.paper.registry.data.dialog.type.DialogType", false, loader);
                Class<?> factory = Class.forName("io.papermc.paper.registry.RegistryBuilderFactory", false, loader);
                Class<?> builder = Class.forName("io.papermc.paper.registry.data.dialog.DialogRegistryEntry$Builder", false, loader);
                return new NativeDialog(component.getMethod("text", String.class),
                        dialogBody.getMethod("plainMessage", component, int.class),
                        dialogBase.getMethod("builder", component), baseBuilder.getMethod("body", List.class),
                        baseBuilder.getMethod("canCloseWithEscape", boolean.class), baseBuilder.getMethod("build"),
                        dialogType.getMethod("notice"), dialog.getMethod("create", Consumer.class),
                        factory.getMethod("empty"), builder.getMethod("base", dialogBase),
                        builder.getMethod("type", dialogType), Player.class.getMethod("showDialog", dialogLike));
            } catch (ReflectiveOperationException | LinkageError exception) {
                return null;
            }
        }

        boolean open(Player player, String title, List<String> paragraphs) {
            try {
                List<Object> bodies = new ArrayList<>();
                for (String paragraph : paragraphs) {
                    bodies.add(plainMessage.invoke(null, componentText.invoke(null, paragraph), 300));
                }
                Object builder = baseBuilder.invoke(null, componentText.invoke(null, title));
                body.invoke(builder, bodies);
                escape.invoke(builder, true);
                Object dialogBase = buildBase.invoke(builder);
                Object dialogType = notice.invoke(null);
                Consumer<Object> configure = factory -> {
                    try {
                        Object entry = empty.invoke(factory);
                        base.invoke(entry, dialogBase);
                        type.invoke(entry, dialogType);
                    } catch (ReflectiveOperationException exception) {
                        throw new IllegalStateException("Cannot build the chronicle dialog", exception);
                    }
                };
                Object dialog = create.invoke(null, configure);
                show.invoke(player, dialog);
                return true;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
                return false;
            }
        }
    }
}
