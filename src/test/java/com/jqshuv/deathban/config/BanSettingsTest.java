package com.jqshuv.deathban.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BanSettingsTest {

    @Test
    void missingValuesUseSafeFiniteDefaults() {
        List<String> warnings = new ArrayList<>();

        BanSettings settings = BanSettings.load(new YamlConfiguration(), warnings::add);

        assertEquals(3, settings.banDelaySeconds());
        assertEquals(30, settings.banTimeMinutes());
        assertTrue(settings.spectatorDuringBanDelay());
        assertFalse(settings.banIp());
        assertFalse(settings.ignorePermission());
        assertFalse(settings.playerKillOnly());
        assertFalse(settings.debug());
        assertTrue(settings.plainBanReason().contains("Game Over!"));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void negativeDurationsAreClampedToSafeValues() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("ban.delay-seconds", -5);
        config.set("ban.duration-minutes", -1);
        List<String> warnings = new ArrayList<>();

        BanSettings settings = BanSettings.load(config, warnings::add);

        assertEquals(0, settings.banDelaySeconds());
        assertEquals(30, settings.banTimeMinutes());
        assertEquals(2, warnings.size());
    }

    @Test
    void malformedDurationsUseSafeFiniteDefaults() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("ban.delay-seconds", "not-a-number");
        config.set("ban.duration-minutes", "not-a-number");
        List<String> warnings = new ArrayList<>();

        BanSettings settings = BanSettings.load(config, warnings::add);

        assertEquals(3, settings.banDelaySeconds());
        assertEquals(30, settings.banTimeMinutes());
        assertEquals(2, warnings.size());
    }

    @Test
    void configuredValuesArePreserved() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("ban.delay-seconds", 8);
        config.set("ban.duration-minutes", 0);
        config.set("ban.ip-ban", true);
        config.set("permissions.ignore-immune", true);
        config.set("death.player-kill-only", true);
        config.set("debug.enabled", true);
        config.set("messages.ban-reason", "<red>Custom reason</red>");

        BanSettings settings = BanSettings.load(config, message -> {
            throw new AssertionError(message);
        });

        assertEquals(8, settings.banDelaySeconds());
        assertEquals(0, settings.banTimeMinutes());
        assertTrue(settings.spectatorDuringBanDelay());
        assertTrue(settings.banIp());
        assertTrue(settings.ignorePermission());
        assertTrue(settings.playerKillOnly());
        assertTrue(settings.debug());
        assertEquals("Custom reason", settings.plainBanReason());
    }

    @Test
    void invalidBooleansAndMiniMessageUseSafeDefaults() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("ban.ip-ban", "sometimes");
        config.set("death.player-kill-only", 1);
        config.set("messages.ban-reason", "<bold><red>Unclosed message");
        List<String> warnings = new ArrayList<>();

        BanSettings settings = BanSettings.load(config, warnings::add);

        assertFalse(settings.banIp());
        assertFalse(settings.playerKillOnly());
        assertTrue(settings.plainBanReason().contains("Game Over!"));
        assertEquals(3, warnings.size());
    }

    @Test
    void spectatorModeIsControlledByDelayAndRemovedToggleIsIgnored() {
        YamlConfiguration zeroDelayConfig = new YamlConfiguration();
        zeroDelayConfig.set("ban.delay-seconds", 0);
        zeroDelayConfig.set("death.spectator-after-death", true);
        List<String> zeroDelayWarnings = new ArrayList<>();

        BanSettings zeroDelaySettings = BanSettings.load(zeroDelayConfig, zeroDelayWarnings::add);

        assertFalse(zeroDelaySettings.spectatorDuringBanDelay());
        assertEquals(1, zeroDelayWarnings.size());
        assertTrue(zeroDelayWarnings.getFirst().contains("no longer supported"));

        YamlConfiguration positiveDelayConfig = new YamlConfiguration();
        positiveDelayConfig.set("ban.delay-seconds", 8);
        positiveDelayConfig.set("death.spectator-after-death", false);
        List<String> positiveDelayWarnings = new ArrayList<>();

        BanSettings positiveDelaySettings = BanSettings.load(positiveDelayConfig, positiveDelayWarnings::add);

        assertTrue(positiveDelaySettings.spectatorDuringBanDelay());
        assertEquals(1, positiveDelayWarnings.size());
    }

    @Test
    void legacySettingsRemainSupportedWithOneMigrationWarning() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("settings.ban-delay", 8);
        config.set("settings.banreason", "<red>Legacy message</red>");
        List<String> warnings = new ArrayList<>();

        BanSettings settings = BanSettings.load(config, warnings::add);

        assertEquals(8, settings.banDelaySeconds());
        assertEquals("Legacy message", settings.plainBanReason());
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("deprecated"));
    }

    @Test
    void shippedConfigurationUsesTheSupportedSchema() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        try (InputStream stream = getClass().getResourceAsStream("/config.yml")) {
            assertNotNull(stream);
            config.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }

        BanSettings settings = BanSettings.load(config, message -> {
            throw new AssertionError(message);
        });

        assertEquals(3, settings.banDelaySeconds());
        assertEquals(30, settings.banTimeMinutes());
        assertEquals("Game Over!\n\nYou were banned for dying in combat.", settings.plainBanReason());
    }
}