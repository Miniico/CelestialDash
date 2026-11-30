package com.minico.celestialdash;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.Map;

/**
 * Main command executor for /celestialdash
 * Subcommands:
 *   /celestialdash help
 *   /celestialdash chronicle
 *   /celestialdash give <player> <amount>
 *   /celestialdash chronicle give <player>
 *   /celestialdash pack send <player>
 *   /celestialdash reload
 */
public class CelestialCommand implements CommandExecutor {

    private final CelestialDash plugin;
    private final Messages messages;
    private final ChronicleHandler chronicleHandler;

    public CelestialCommand(CelestialDash plugin, Messages messages, ChronicleHandler chronicleHandler) {
        this.plugin = plugin;
        this.messages = messages;
        this.chronicleHandler = chronicleHandler;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender,
                             @NotNull Command command,
                             @NotNull String label,
                             @NotNull String[] args) {

        if (args.length == 0 || (args.length == 1 && args[0].equalsIgnoreCase("help"))) {
            sendHelp(sender, label);
            return true;
        }

        if (args[0].equalsIgnoreCase("journal")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(messages.getChroniclePlayerOnlyMessage());
            } else if (!player.hasPermission("celestialdash.chronicle")) {
                player.sendMessage(messages.getNoChroniclePermissionMessage());
            } else {
                JournalCommand.show(player, chronicleHandler.languagesFor(player), args, label);
            }
            return true;
        }

        // /celestialdash chronicle
        if (args.length == 1 && args[0].equalsIgnoreCase("chronicle")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(messages.getChroniclePlayerOnlyMessage());
                return true;
            }
            if (!player.hasPermission("celestialdash.chronicle")) {
                player.sendMessage(messages.getNoChroniclePermissionMessage());
                return true;
            }

            long remainingSeconds = chronicleHandler.reissueToSelf(player);
            if (remainingSeconds > 0L) {
                player.sendMessage(messages.formatChronicleReissueCooldown(remainingSeconds));
            }
            return true;
        }

        if (!sender.hasPermission("celestialdash.admin")) {
            sender.sendMessage(messages.getNoAdminPermissionMessage());
            return true;
        }

        // /celestialdash reload
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            plugin.loadSettings();
            TearUtils.initialize(plugin, plugin.getSettings().tearCustomModelData());
            plugin.refreshAmuletRecipe();
            messages.reloadFromLanguages();
            sender.sendMessage(messages.getConfigReloadedMessage());
            return true;
        }

        // /celestialdash pack send <player>
        if (args.length == 3 && args[0].equalsIgnoreCase("pack") && args[1].equalsIgnoreCase("send")) {
            Player target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(messages.formatPlayerNotFound(args[2]));
                return true;
            }

            ResourcePackHandler.SendResult result = plugin.getResourcePackHandler().sendTo(target);
            switch (result) {
                case SENT -> sender.sendMessage(messages.formatResourcePackSent(target.getName()));
                case DISABLED -> sender.sendMessage(messages.getResourcePackDisabledMessage());
                case INVALID_CONFIGURATION -> sender.sendMessage(messages.getResourcePackInvalidConfigurationMessage());
                case OFFLINE -> sender.sendMessage(messages.formatPlayerNotFound(args[2]));
                case FAILED -> sender.sendMessage(messages.getResourcePackSendFailedMessage());
            }
            return true;
        }

        // /celestialdash chronicle give <player>
        if (args.length == 3 && args[0].equalsIgnoreCase("chronicle") && args[1].equalsIgnoreCase("give")) {
            Player target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(messages.formatPlayerNotFound(args[2]));
                return true;
            }

            boolean overflowDropped = chronicleHandler.deliverChronicle(target);
            sender.sendMessage(messages.formatChronicleGiven(target.getName()));
            if (overflowDropped) {
                sender.sendMessage(messages.formatChronicleOverflow(target.getName()));
            }
            return true;
        }

        // /celestialdash give <player> <amount>
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {

            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(messages.formatPlayerNotFound(args[1]));
                return true;
            }

            int amount;
            try {
                amount = Integer.parseInt(args[2]);
                if (amount < 1 || amount > plugin.getSettings().giveMaxAmount()) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                sender.sendMessage(messages.formatInvalidAmount(plugin.getSettings().giveMaxAmount()));
                return true;
            }

            Map<Integer, ItemStack> leftovers = target.getInventory().addItem(TearUtils.createCelestialTear(amount));
            for (ItemStack leftover : leftovers.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), leftover);
            }

            sender.sendMessage(messages.formatGiveSuccess(target.getName(), amount));
            if (!leftovers.isEmpty()) {
                sender.sendMessage(messages.formatGiveOverflow(target.getName()));
            }
            return true;
        }

        sendHelp(sender, label);
        return true;
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(messages.getUsageHeaderMessage());
        sender.sendMessage(messages.formatUsageHelp(label));
        if (sender instanceof Player player && player.hasPermission("celestialdash.chronicle")) {
            sender.sendMessage(messages.describeUsage("chronicle", messages.formatUsageChronicle(label)));
            sender.sendMessage("/" + label + " journal - " + plugin.getLanguages().text("journal.help"));
            int progress = ChronicleChallenge.progress(player);
            if (progress == ChronicleChallenge.REQUIRED_SECOND_DASHES
                    || (plugin.isDoubleDashEnabled() && player.hasPermission("celestialdash.use"))) {
                sender.sendMessage(messages.formatChronicleProgress(label, progress));
            }
        }
        if (!sender.hasPermission("celestialdash.admin")) {
            return;
        }

        // Concrete examples also work with pre-existing customized usage messages.
        String target = sender instanceof Player player ? player.getName()
                : Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .min(String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder()))
                .orElse(messages.getUsageTargetPlaceholder());
        sender.sendMessage(messages.describeUsage("give", messages.formatUsageGive(label)));
        sender.sendMessage(messages.formatUsageExample(label, "give " + target + " 1"));
        sender.sendMessage(messages.describeUsage("chronicle-give", messages.formatUsageChronicleGive(label)));
        sender.sendMessage(messages.formatUsageExample(label, "chronicle give " + target));
        sender.sendMessage(messages.describeUsage("pack-send", messages.formatUsagePackSend(label)));
        sender.sendMessage(messages.formatUsageExample(label, "pack send " + target));
        sender.sendMessage(messages.describeUsage("reload", messages.formatUsageReload(label)));
    }
}
