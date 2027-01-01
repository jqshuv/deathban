package com.jqshuv.deathban.listeners;

import com.jqshuv.deathban.DeathBan;
import com.jqshuv.deathban.config.BanSettings;
import com.jqshuv.deathban.utils.Scheduler;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.persistence.PersistentDataType;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class DeathListener implements Listener {

    private final BanSettings settings;
    private final ConcurrentMap<UUID, PendingBan> pendingBans = new ConcurrentHashMap<>();
    private final NamespacedKey previousGameModeKey;

    private record PendingBan(UUID playerId, String playerName, String ipAddress, boolean banIp,
                              BanSettings settings) {}

    public DeathListener(BanSettings settings) {
        this.settings = settings;
        this.previousGameModeKey = new NamespacedKey(DeathBan.getInstance(), "spectator-return-mode");
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        DeathBan.debug("Player died: " + player.getName() + " (" + player.getUniqueId() + ")");

        if (player.hasPermission("deathban.immune") && !settings.ignorePermission()) {
            DeathBan.debug("Skipping death ban because the player is immune");
            return;
        }

        if (settings.playerKillOnly() && player.getKiller() == null) {
            DeathBan.debug("Skipping death ban because the player was not killed by another player");
            return;
        }

        String ipAddress = null;
        boolean banIp = settings.banIp();
        if (banIp) {
            InetSocketAddress address = player.getAddress();
            if (address != null && address.getAddress() != null) {
                ipAddress = address.getAddress().getHostAddress();
            } else {
                DeathBan.getInstance().getLogger().warning("Could not read the IP address for " + player.getName()
                        + "; falling back to a name ban.");
                banIp = false;
            }
        }

        UUID playerId = player.getUniqueId();
        PendingBan ban = new PendingBan(playerId, player.getName(), ipAddress, banIp, settings);
        if (pendingBans.putIfAbsent(playerId, ban) != null) {
            DeathBan.debug("A death ban is already pending for " + player.getName());
            return;
        }

        long delayTicks = settings.banDelaySeconds() * 20L;
        try {
            Scheduler.runGlobalDelayed(() -> {
                if (!pendingBans.remove(playerId, ban)) {
                    return;
                }
                executeBan(ban);
            }, delayTicks);
            DeathBan.debug("Scheduled death ban for " + player.getName() + " in "
                    + settings.banDelaySeconds() + " seconds");
        } catch (RuntimeException e) {
            pendingBans.remove(playerId, ban);
            DeathBan.getInstance().getLogger().severe("Could not schedule death ban for " + player.getName() + ": " + e.getMessage());
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        PendingBan ban = pendingBans.get(playerId);
        if (ban == null || !ban.settings().spectatorDuringBanDelay()) {
            return;
        }

        try {
            Scheduler.runEntityDelayed(player, () -> {
                if (pendingBans.get(playerId) == ban) {
                    player.getPersistentDataContainer().set(previousGameModeKey, PersistentDataType.STRING,
                            player.getGameMode().name());
                    player.setGameMode(GameMode.SPECTATOR);
                }
            }, 1L);
        } catch (RuntimeException e) {
            DeathBan.getInstance().getLogger().warning("Could not set " + player.getName()
                    + " to spectator after respawn: " + e.getMessage());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        try {
            Scheduler.runEntity(player, () -> restoreGameMode(player, playerId));
        } catch (RuntimeException e) {
            DeathBan.getInstance().getLogger().warning("Could not schedule game mode restoration for "
                    + player.getName() + ": " + e.getMessage());
        }
    }

    private void restoreGameMode(Player player, UUID playerId) {
        if (pendingBans.containsKey(playerId)) {
            return;
        }

        var persistentData = player.getPersistentDataContainer();
        String previousGameModeName = persistentData.get(previousGameModeKey, PersistentDataType.STRING);
        if (previousGameModeName == null) {
            return;
        }

        GameMode previousGameMode;
        try {
            previousGameMode = GameMode.valueOf(previousGameModeName);
        } catch (IllegalArgumentException e) {
            persistentData.remove(previousGameModeKey);
            DeathBan.getInstance().getLogger().warning("Could not restore the previous game mode for "
                    + player.getName() + ": invalid saved value " + previousGameModeName);
            return;
        }

        if (player.getGameMode() == GameMode.SPECTATOR) {
            try {
                player.setGameMode(previousGameMode);
                DeathBan.debug("Restored " + player.getName() + " to " + previousGameMode);
            } catch (RuntimeException e) {
                DeathBan.getInstance().getLogger().warning("Could not restore the previous game mode for "
                        + player.getName() + ": " + e.getMessage());
            }
        }

        teleportToSpawn(player, playerId, previousGameModeName, previousGameMode);
    }

    private void teleportToSpawn(Player player, UUID playerId, String previousGameModeName,
                                 GameMode previousGameMode) {
        try {
            var worlds = Bukkit.getWorlds();
            if (worlds.isEmpty()) {
                DeathBan.getInstance().getLogger().warning("Could not teleport " + player.getName()
                        + " to spawn because no worlds are loaded.");
                return;
            }

            player.teleportAsync(worlds.get(0).getSpawnLocation()).whenComplete((teleported, error) -> {
                if (error != null || !Boolean.TRUE.equals(teleported)) {
                    String reason = error == null ? "teleport was rejected" : error.getMessage();
                    DeathBan.getInstance().getLogger().warning("Could not teleport " + player.getName()
                            + " to spawn: " + reason);
                    return;
                }

                try {
                    Scheduler.runEntity(player, () -> {
                        var persistentData = player.getPersistentDataContainer();
                        String savedMode = persistentData.get(previousGameModeKey, PersistentDataType.STRING);
                        if (pendingBans.containsKey(playerId) || !previousGameModeName.equals(savedMode)) {
                            return;
                        }
                        if (player.getGameMode() == GameMode.SPECTATOR
                                && previousGameMode != GameMode.SPECTATOR) {
                            return;
                        }
                        persistentData.remove(previousGameModeKey);
                    });
                } catch (RuntimeException e) {
                    DeathBan.getInstance().getLogger().warning("Could not finish spawn restoration for "
                            + player.getName() + ": " + e.getMessage());
                }
            });
        } catch (RuntimeException e) {
            DeathBan.getInstance().getLogger().warning("Could not teleport " + player.getName()
                    + " to spawn: " + e.getMessage());
        }
    }

    private void executeBan(PendingBan ban) {
        BanSettings settings = ban.settings();
        Date expiry = settings.banTimeMinutes() == 0
                ? null
                : Date.from(Instant.now().plus(Duration.ofMinutes(settings.banTimeMinutes())));

        try {
            addBanEntries(Bukkit.getBanList(BanList.Type.NAME),
                    ban.banIp() ? Bukkit.getBanList(BanList.Type.IP) : null,
                    ban.playerName(), ban.ipAddress(), settings.plainBanReason(), expiry, ban.banIp());
            DeathBan.debug("Added name ban for " + ban.playerName());
            if (ban.banIp() && ban.ipAddress() != null) {
                DeathBan.debug("Added IP ban for " + ban.playerName());
            }
        } catch (RuntimeException e) {
            DeathBan.getInstance().getLogger().severe("Could not add death ban for " + ban.playerName() + ": " + e.getMessage());
            return;
        }

        Player onlinePlayer = Bukkit.getPlayer(ban.playerId());
        if (onlinePlayer == null) {
            return;
        }

        try {
            Scheduler.runEntity(onlinePlayer,
                    () -> Scheduler.kick(onlinePlayer, settings.banMessage(), settings.plainBanReason()));
        } catch (RuntimeException e) {
            DeathBan.getInstance().getLogger().warning("Ban was applied but could not schedule the kick for "
                    + ban.playerName() + ": " + e.getMessage());
        }
    }

    static void addBanEntries(BanList nameBanList, BanList ipBanList, String playerName, String ipAddress,
                              String reason, Date expiry, boolean banIp) {
        nameBanList.addBan(playerName, reason, expiry, "DeathBan");
        if (banIp && ipAddress != null) {
            ipBanList.addBan(ipAddress, reason, expiry, "DeathBan");
        }
    }
}
