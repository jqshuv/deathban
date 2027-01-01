package com.jqshuv.deathban.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public record BanSettings(int banDelaySeconds, int banTimeMinutes, boolean banIp,
                          boolean ignorePermission, boolean playerKillOnly, boolean debug, Component banMessage,
                          String plainBanReason) {

    private static final int DEFAULT_BAN_DELAY_SECONDS = 3;
    private static final int DEFAULT_BAN_TIME_MINUTES = 30;
    private static final String DEFAULT_BAN_REASON = "<bold><red>Game Over!</red></bold>\n\n<gray>You were banned for dying in combat.</gray>";
    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().strict(true).build();
    private static final PlainTextComponentSerializer PLAIN_TEXT = PlainTextComponentSerializer.plainText();

    public static BanSettings load(FileConfiguration config, Consumer<String> warningLogger) {
        List<String> legacyKeys = new ArrayList<>();
        int banDelaySeconds = readInteger(config, "ban.delay-seconds", "settings.ban-delay",
                DEFAULT_BAN_DELAY_SECONDS, true, warningLogger, legacyKeys);
        int banTimeMinutes = readInteger(config, "ban.duration-minutes", "settings.ban-time",
                DEFAULT_BAN_TIME_MINUTES, false, warningLogger, legacyKeys);
        warnRemovedSpectatorToggle(config, warningLogger);
        boolean banIp = readBoolean(config, "ban.ip-ban", "settings.ban-ip", false, warningLogger, legacyKeys);
        boolean ignorePermission = readBoolean(config, "permissions.ignore-immune", "settings.ignore-permission",
                false, warningLogger, legacyKeys);
        boolean playerKillOnly = readBoolean(config, "death.player-kill-only", "settings.player-kill-only",
                false, warningLogger, legacyKeys);
        boolean debug = readBoolean(config, "debug.enabled", "settings.debug", false, warningLogger, legacyKeys);
        String configuredReason = readString(config, "messages.ban-reason", "settings.banreason",
                DEFAULT_BAN_REASON, warningLogger, legacyKeys);
        Reason reason = parseReason(configuredReason, warningLogger);

        if (!legacyKeys.isEmpty()) {
            warningLogger.accept("Legacy configuration keys are still supported but deprecated: "
                    + String.join(", ", legacyKeys) + ". Move these values to the grouped keys in config.yml.");
        }

        return new BanSettings(banDelaySeconds, banTimeMinutes, banIp,
                ignorePermission, playerKillOnly, debug, reason.component(), reason.plainText());
    }

    public boolean spectatorDuringBanDelay() {
        return banDelaySeconds > 0;
    }

    private static void warnRemovedSpectatorToggle(FileConfiguration config, Consumer<String> warningLogger) {
        List<String> removedKeys = new ArrayList<>();
        if (config.isSet("death.spectator-after-death")) {
            removedKeys.add("death.spectator-after-death");
        }
        if (config.isSet("settings.spectator-after-death")) {
            removedKeys.add("settings.spectator-after-death");
        }
        if (!removedKeys.isEmpty()) {
            warningLogger.accept("The following spectator setting(s) are no longer supported and are ignored: "
                    + String.join(" and ", removedKeys) + "; spectator mode is now controlled by "
                    + "ban.delay-seconds (0 disables the spectator period). Remove the obsolete key(s) from config.yml.");
        }
    }

    private static int readInteger(FileConfiguration config, String path, String legacyPath, int defaultValue,
                                   boolean clampNegativeToZero, Consumer<String> warningLogger,
                                   List<String> legacyKeys) {
        Object value = configuredValue(config, path, legacyPath, legacyKeys);
        if (value == null) {
            return defaultValue;
        }

        int parsedValue;
        try {
            if (value instanceof Number || value instanceof String) {
                parsedValue = new BigDecimal(value.toString().trim()).intValueExact();
            } else {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException | ArithmeticException ignored) {
            warningLogger.accept(path + " must be a whole number; using " + defaultValue + ".");
            return defaultValue;
        }

        if (parsedValue < 0) {
            if (clampNegativeToZero) {
                warningLogger.accept(path + " cannot be negative; using 0.");
                return 0;
            }
            warningLogger.accept(path + " cannot be negative; using " + defaultValue + ".");
            return defaultValue;
        }
        return parsedValue;
    }

    private static boolean readBoolean(FileConfiguration config, String path, String legacyPath, boolean defaultValue,
                                       Consumer<String> warningLogger, List<String> legacyKeys) {
        Object value = configuredValue(config, path, legacyPath, legacyKeys);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }
        if (value instanceof String stringValue) {
            if (stringValue.equalsIgnoreCase("true")) {
                return true;
            }
            if (stringValue.equalsIgnoreCase("false")) {
                return false;
            }
        }
        warningLogger.accept(path + " must be true or false; using " + defaultValue + ".");
        return defaultValue;
    }

    private static String readString(FileConfiguration config, String path, String legacyPath, String defaultValue,
                                     Consumer<String> warningLogger, List<String> legacyKeys) {
        Object value = configuredValue(config, path, legacyPath, legacyKeys);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof String stringValue && !stringValue.isBlank()) {
            return stringValue;
        }
        warningLogger.accept(path + " must be a non-empty string; using the default ban message.");
        return defaultValue;
    }

    private static Object configuredValue(FileConfiguration config, String path, String legacyPath,
                                          List<String> legacyKeys) {
        if (config.isSet(path)) {
            return config.get(path);
        }
        if (legacyPath != null && config.isSet(legacyPath)) {
            legacyKeys.add(legacyPath);
            return config.get(legacyPath);
        }
        return null;
    }

    private static Reason parseReason(String configuredReason, Consumer<String> warningLogger) {
        try {
            Component component = MINI_MESSAGE.deserialize(configuredReason);
            String plainText = PLAIN_TEXT.serialize(component);
            if (plainText.isBlank()) {
                throw new IllegalArgumentException("The configured message renders as empty text.");
            }
            return new Reason(component, plainText);
        } catch (RuntimeException exception) {
            warningLogger.accept("messages.ban-reason contains invalid MiniMessage; using the default ban message.");
            Component fallback = MINI_MESSAGE.deserialize(DEFAULT_BAN_REASON);
            return new Reason(fallback, PLAIN_TEXT.serialize(fallback));
        }
    }

    private record Reason(Component component, String plainText) {}
}