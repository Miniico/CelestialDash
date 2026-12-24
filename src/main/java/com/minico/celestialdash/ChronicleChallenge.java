package com.minico.celestialdash;

import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** Personal challenge state belongs to player data, independently of books and dash sessions. */
final class ChronicleChallenge {
    static final int REQUIRED_SECOND_DASHES = 3;
    private static final NamespacedKey PROGRESS_KEY =
            NamespacedKey.fromString("celestialdash:chronicle_second_dashes");

    private ChronicleChallenge() {
    }

    static int progress(Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (!data.has(PROGRESS_KEY, PersistentDataType.INTEGER)) {
            return 0;
        }
        Integer stored = data.get(PROGRESS_KEY, PersistentDataType.INTEGER);
        return stored == null ? 0 : Math.max(0, Math.min(REQUIRED_SECOND_DASHES, stored));
    }

    static boolean unlocked(Player player) {
        return progress(player) == REQUIRED_SECOND_DASHES;
    }

    /** Called only after the real second dash has completed successfully. */
    static void recordSuccessfulSecondDash(CelestialDash plugin, Player player) {
        int previous = progress(player);
        if (previous == REQUIRED_SECOND_DASHES) {
            return;
        }
        int next = previous + 1;
        // The capped counter is also the one-time notification marker. Store it before notifying.
        player.getPersistentDataContainer().set(PROGRESS_KEY, PersistentDataType.INTEGER, next);
        if (next == REQUIRED_SECOND_DASHES) {
            PlayerJournal.record(player, PlayerJournal.Milestone.EPILOGUE);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.getLanguages().text("challenge.unlocked")));
            JournalCommand.sendReadEpilogue(plugin, player);
        }
    }
}
