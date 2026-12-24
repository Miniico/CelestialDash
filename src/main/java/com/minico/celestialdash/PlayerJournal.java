package com.minico.celestialdash;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

/** First-completion dates live with the player, independently of physical books. */
final class PlayerJournal {
    enum Milestone {
        EPILOGUE("journal_epilogue_date"),
        CRAFT("journal_craft_date"),
        PURIFY("journal_purify_date");

        private final NamespacedKey key;

        Milestone(String key) {
            this.key = NamespacedKey.fromString("celestialdash:" + key);
        }
    }

    private PlayerJournal() {
    }

    /** Unknown dates, including challenges completed before the journal existed, stay unknown. */
    static LocalDate date(Player player, Milestone milestone) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (!data.has(milestone.key, PersistentDataType.STRING)) {
            return null;
        }
        String stored = data.get(milestone.key, PersistentDataType.STRING);
        try {
            return stored == null ? null : LocalDate.parse(stored);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    static void record(Player player, Milestone milestone) {
        record(player, milestone, LocalDate.now(ZoneOffset.UTC));
    }

    static void record(Player player, Milestone milestone, LocalDate completedOn) {
        if (date(player, milestone) == null) {
            player.getPersistentDataContainer().set(milestone.key, PersistentDataType.STRING,
                    completedOn.toString());
        }
    }
}
