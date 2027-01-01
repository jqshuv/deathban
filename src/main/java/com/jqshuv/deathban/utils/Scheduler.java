package com.jqshuv.deathban.utils;

import com.jqshuv.deathban.DeathBan;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class Scheduler {

    private Scheduler() {}

    public static void runGlobalDelayed(Runnable runnable, long delayTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        Bukkit.getGlobalRegionScheduler().runDelayed(DeathBan.getInstance(), task -> runnable.run(), safeDelay);
    }

    public static void runEntityDelayed(Player player, Runnable runnable, long delayTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        player.getScheduler().runDelayed(DeathBan.getInstance(), task -> {
            if (player.isOnline()) {
                runnable.run();
            }
        }, () -> {}, safeDelay);
    }

    public static void runEntity(Player player, Runnable runnable) {
        player.getScheduler().run(DeathBan.getInstance(), task -> {
            if (player.isOnline()) {
                runnable.run();
            }
        }, () -> {});
    }

    public static boolean isFolia() {
        return Bukkit.getServer().getName().toLowerCase(java.util.Locale.ROOT).contains("folia");
    }

    public static void kick(Player player, Component reason, String plainTextReason) {
        try {
            player.kick(reason);
        } catch (RuntimeException e) {
            DeathBan.getInstance().getLogger().warning("Could not kick with the formatted message; trying plain text instead: " + e.getMessage());
            try {
                player.kick(Component.text(plainTextReason));
            } catch (RuntimeException fallbackException) {
                DeathBan.getInstance().getLogger().warning("Could not kick player: " + fallbackException.getMessage());
            }
        }
    }
}
