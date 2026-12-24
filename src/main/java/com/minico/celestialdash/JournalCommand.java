package com.minico.celestialdash;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.time.LocalDate;

/** Player-facing index of milestones and unlocked chapters. */
final class JournalCommand {
    private JournalCommand() {}

    static void show(Player player, LanguageService language, String[] args, String label) {
        if (args.length == 1) {
            player.sendMessage(ChatColor.AQUA + language.text("journal.title"));
            player.sendMessage(language.text("journal.progress")
                    .replace("%progress%", Integer.toString(ChronicleChallenge.progress(player)))
                    .replace("%goal%", Integer.toString(ChronicleChallenge.REQUIRED_SECOND_DASHES)));
            if (ChronicleChallenge.unlocked(player)) {
                player.sendMessage(language.text("journal.epilogue-title") + " · "
                        + status(player, language, PlayerJournal.Milestone.EPILOGUE));
            }
            player.sendMessage(language.text("journal.craft") + " · "
                    + status(player, language, PlayerJournal.Milestone.CRAFT));
            player.sendMessage(language.text("journal.purify") + " · "
                    + status(player, language, PlayerJournal.Milestone.PURIFY));
            sendLink(player, language.text("journal.read-story"), "story");
            if (ChronicleChallenge.unlocked(player)) {
                sendLink(player, language.text("journal.read-epilogue"), "epilogue");
            }
        } else if (args.length == 2 && args[1].equalsIgnoreCase("story")) {
            ChronicleReader.open(player, language, false);
        } else if (args.length == 2 && args[1].equalsIgnoreCase("epilogue")) {
            if (ChronicleChallenge.unlocked(player)) {
                ChronicleReader.open(player, language, true);
            } else {
                player.sendMessage(language.text("journal.locked"));
            }
        } else {
            player.sendMessage("/" + label + " journal [story|epilogue]");
        }
    }

    private static String status(Player player, LanguageService language, PlayerJournal.Milestone milestone) {
        LocalDate date = PlayerJournal.date(player, milestone);
        if (date != null) {
            return date.toString();
        }
        return language.text(milestone == PlayerJournal.Milestone.EPILOGUE
                && ChronicleChallenge.unlocked(player) ? "journal.legacy" : "journal.pending");
    }

    static void sendReadEpilogue(CelestialDash plugin, Player player) {
        if (player.hasPermission("celestialdash.chronicle")) {
            LanguageService language = plugin.getChronicleHandler().languagesFor(player);
            sendLink(player, language.text("journal.read-epilogue"), "epilogue");
        }
    }

    @SuppressWarnings("deprecation") // Clickable chat on the shared Spigot 1.20 API.
    private static void sendLink(Player player, String caption, String chapter) {
        TextComponent link = new TextComponent("[" + caption + "]");
        link.setColor(net.md_5.bungee.api.ChatColor.AQUA);
        link.setUnderlined(true);
        link.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                "/celestialdash:celestialdash journal " + chapter));
        player.spigot().sendMessage(link);
    }
}
