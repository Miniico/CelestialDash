package com.minico.celestialdash;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.Map;

public class Messages {

    private final CelestialDash plugin;

    private String cooldownTemplate;
    private String noAdminPermissionMessage;
    private String noUsePermissionMessage;
    private String dashWorldDisabledMessage;
    private String noAmuletPermissionMessage;
    private String noTearsMessage;
    private String dashUsedMessage;
    private String secondDashMessage;
    private String tearDropMessage;
    private String configReloadedMessage;
    private String playerNotFoundTemplate;
    private String invalidAmountMessage;
    private String giveSuccessTemplate;
    private String giveOverflowTemplate;
    private String chronicleGivenTemplate;
    private String chronicleOverflowTemplate;
    private String noChroniclePermissionMessage;
    private String chroniclePlayerOnlyMessage;
    private String chronicleReissueCooldownTemplate;
    private String resourcePackSentTemplate;
    private String resourcePackDisabledMessage;
    private String resourcePackInvalidConfigurationMessage;
    private String resourcePackSendFailedMessage;
    private String usageHeaderMessage;
    private String usageHelpTemplate;
    private String usageExampleTemplate;
    private String usageTargetPlaceholder;
    private Map<String, String> usageDescriptions;
    private String usageChronicleTemplate;
    private String usageReloadTemplate;
    private String usageGiveTemplate;
    private String usageChronicleGiveTemplate;
    private String usagePackSendTemplate;
    private String amuletDisabledMessage;
    private String amuletNoEffectsMessage;
    private String amuletCooldownTemplate;
    private String amuletUsedTemplate;
    private String amuletDepletedMessage;
    private String amuletUsedActionBarTemplate;
    private String amuletDepletedActionBarTemplate;

    public Messages(CelestialDash plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        plugin.getLanguages().reload();
        reloadFromLanguages();
    }

    void reloadFromLanguages() {
        cooldownTemplate = color(plugin.getLanguages().text("messages.cooldown"));

        noAdminPermissionMessage = color(plugin.getLanguages().text("messages.no-admin-permission"));

        noUsePermissionMessage = color(plugin.getLanguages().text("messages.no-use-permission"));

        dashWorldDisabledMessage = color(plugin.getLanguages().text("messages.dash-world-disabled"));

        noAmuletPermissionMessage = color(plugin.getLanguages().text("messages.no-amulet-permission"));

        noTearsMessage = color(plugin.getLanguages().text("messages.no-tears"));

        dashUsedMessage = color(plugin.getLanguages().text("messages.dash-used"));

        secondDashMessage = color(plugin.getLanguages().text("messages.second-dash"));

        tearDropMessage = color(plugin.getLanguages().text("messages.tear-drop"));

        configReloadedMessage = color(plugin.getLanguages().text("messages.config-reloaded"));

        playerNotFoundTemplate = color(plugin.getLanguages().text("messages.player-not-found"));

        invalidAmountMessage = color(plugin.getLanguages().text("messages.invalid-amount"));

        giveSuccessTemplate = color(plugin.getLanguages().text("messages.give-success"));

        giveOverflowTemplate = color(plugin.getLanguages().text("messages.give-overflow"));

        chronicleGivenTemplate = color(plugin.getLanguages().text("messages.chronicle-given"));

        chronicleOverflowTemplate = color(plugin.getLanguages().text("messages.chronicle-overflow"));

        noChroniclePermissionMessage = color(plugin.getLanguages().text("messages.no-chronicle-permission"));

        chroniclePlayerOnlyMessage = color(plugin.getLanguages().text("messages.chronicle-player-only"));

        chronicleReissueCooldownTemplate = color(plugin.getLanguages().text("messages.chronicle-reissue-cooldown"));

        resourcePackSentTemplate = color(plugin.getLanguages().text("messages.resource-pack-sent"));

        resourcePackDisabledMessage = color(plugin.getLanguages().text("messages.resource-pack-disabled"));

        resourcePackInvalidConfigurationMessage = color(plugin.getLanguages().text("messages.resource-pack-invalid-configuration"));

        resourcePackSendFailedMessage = color(plugin.getLanguages().text("messages.resource-pack-send-failed"));

        usageHeaderMessage = color(plugin.getLanguages().text("messages.usage-header"));

        usageHelpTemplate = color(plugin.getLanguages().text("messages.usage-help"));

        usageExampleTemplate = color(plugin.getLanguages().text("messages.usage-example"));
        usageTargetPlaceholder = plugin.getLanguages().text("messages.usage-target-placeholder");

        usageDescriptions = Map.of(
                "chronicle", usageDescription("chronicle"),
                "reload", usageDescription("reload"),
                "give", usageDescription("give"),
                "chronicle-give", usageDescription("chronicle-give"),
                "pack-send", usageDescription("pack-send")
        );

        usageChronicleTemplate = color(plugin.getLanguages().text("messages.usage-chronicle"));

        usageReloadTemplate = color(plugin.getLanguages().text("messages.usage-reload"));

        usageGiveTemplate = color(plugin.getLanguages().text("messages.usage-give"));

        usageChronicleGiveTemplate = color(plugin.getLanguages().text("messages.usage-chronicle-give"));

        usagePackSendTemplate = color(plugin.getLanguages().text("messages.usage-pack-send"));

        amuletDisabledMessage = color(plugin.getLanguages().text("messages.amulet-disabled"));

        amuletNoEffectsMessage = color(plugin.getLanguages().text("messages.amulet-no-effects"));

        amuletCooldownTemplate = color(plugin.getLanguages().text("messages.amulet-cooldown"));

        amuletUsedTemplate = color(plugin.getLanguages().text("messages.amulet-used"));

        amuletDepletedMessage = color(plugin.getLanguages().text("messages.amulet-depleted"));

        amuletUsedActionBarTemplate = color(plugin.getLanguages().text("messages.amulet-used-action-bar"));
        amuletDepletedActionBarTemplate = color(plugin.getLanguages().text("messages.amulet-depleted-action-bar"));
    }

    public String formatCooldown(long seconds) {
        return cooldownTemplate.replace("%seconds%", String.valueOf(seconds));
    }

    public String getNoTearsMessage() {
        return noTearsMessage;
    }

    public String getNoAdminPermissionMessage() {
        return noAdminPermissionMessage;
    }

    public String getNoUsePermissionMessage() {
        return noUsePermissionMessage;
    }

    public String getDashWorldDisabledMessage() {
        return dashWorldDisabledMessage;
    }

    public String getNoAmuletPermissionMessage() {
        return noAmuletPermissionMessage;
    }

    public String getDashUsedMessage() {
        return dashUsedMessage;
    }

    public String getSecondDashMessage() {
        return secondDashMessage;
    }

    public String getConfigReloadedMessage() {
        return configReloadedMessage;
    }

    public String formatPlayerNotFound(String player) {
        return playerNotFoundTemplate.replace("%player%", player);
    }

    public String formatInvalidAmount(int maxAmount) {
        return invalidAmountMessage.replace("%max%", String.valueOf(maxAmount));
    }

    public String formatGiveSuccess(String player, int amount) {
        return giveSuccessTemplate
                .replace("%player%", player)
                .replace("%amount%", String.valueOf(amount));
    }

    public String formatGiveOverflow(String player) {
        return giveOverflowTemplate.replace("%player%", player);
    }

    public String formatChronicleGiven(String player) {
        return chronicleGivenTemplate.replace("%player%", player);
    }

    public String formatChronicleOverflow(String player) {
        return chronicleOverflowTemplate.replace("%player%", player);
    }

    public String getNoChroniclePermissionMessage() {
        return noChroniclePermissionMessage;
    }

    public String getChroniclePlayerOnlyMessage() {
        return chroniclePlayerOnlyMessage;
    }

    public String formatChronicleReissueCooldown(long seconds) {
        return chronicleReissueCooldownTemplate.replace("%seconds%", String.valueOf(seconds));
    }

    public String formatResourcePackSent(String player) {
        return resourcePackSentTemplate.replace("%player%", player);
    }

    public String getResourcePackDisabledMessage() {
        return resourcePackDisabledMessage;
    }

    public String getResourcePackInvalidConfigurationMessage() {
        return resourcePackInvalidConfigurationMessage;
    }

    public String getResourcePackSendFailedMessage() {
        return resourcePackSendFailedMessage;
    }

    public String getUsageHeaderMessage() {
        return usageHeaderMessage;
    }

    public String formatUsageHelp(String label) {
        return usageHelpTemplate.replace("%label%", label);
    }

    public String formatUsageExample(String label, String command) {
        return usageExampleTemplate.replace("%label%", label).replace("%command%", command);
    }

    public String getUsageTargetPlaceholder() {
        return usageTargetPlaceholder;
    }

    public String describeUsage(String command, String usage) {
        return usage + usageDescriptions.getOrDefault(command, "");
    }

    private String usageDescription(String command) {
        return color(plugin.getLanguages().text("messages.usage-" + command + "-description"));
    }

    public String formatUsageChronicle(String label) {
        return usageChronicleTemplate.replace("%label%", label);
    }

    public String formatUsageReload(String label) {
        return usageReloadTemplate.replace("%label%", label);
    }

    public String formatUsageGive(String label) {
        return usageGiveTemplate.replace("%label%", label);
    }

    public String formatUsageChronicleGive(String label) {
        return usageChronicleGiveTemplate.replace("%label%", label);
    }

    public String formatUsagePackSend(String label) {
        return usagePackSendTemplate.replace("%label%", label);
    }

    public String getAmuletDisabledMessage() {
        return amuletDisabledMessage;
    }

    public String getAmuletNoEffectsMessage() {
        return amuletNoEffectsMessage;
    }

    public String formatAmuletCooldown(long seconds) {
        return amuletCooldownTemplate.replace("%seconds%", String.valueOf(seconds));
    }

    public String formatAmuletUsed(int uses) {
        return amuletUsedTemplate.replace("%uses%", String.valueOf(uses));
    }

    public String formatAmuletUsed(int uses, int maxUses) {
        return formatAmuletUsed(uses).replace("%max-uses%", String.valueOf(maxUses));
    }

    public String formatAmuletUsedActionBar(int uses, int maxUses) {
        return formatAmuletCharges(amuletUsedActionBarTemplate, uses, maxUses);
    }

    public String formatAmuletDepletedActionBar(int maxUses) {
        return formatAmuletCharges(amuletDepletedActionBarTemplate, 0, maxUses);
    }

    private String formatAmuletCharges(String template, int uses, int maxUses) {
        return template.replace("%uses%", String.valueOf(uses))
                .replace("%max-uses%", String.valueOf(maxUses));
    }

    public String getAmuletDepletedMessage() {
        return amuletDepletedMessage;
    }

    public void sendTearDropMessage(Player player) {
        if (tearDropMessage == null || tearDropMessage.isEmpty()) {
            return;
        }
        player.sendMessage(tearDropMessage);
    }

    String formatChronicleProgress(String label, int progress) {
        int goal = ChronicleChallenge.REQUIRED_SECOND_DASHES;
        String key = progress >= goal ? "challenge.completed" : "challenge.progress";
        return color(plugin.getLanguages().text(key))
                .replace("%progress%", Integer.toString(progress))
                .replace("%goal%", Integer.toString(goal))
                .replace("%label%", label);
    }

    @SuppressWarnings("deprecation") // Retains legacy color-code support across the target server range.
    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }
}
