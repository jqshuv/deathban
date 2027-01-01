# DeathBan 2026.1
* **Minecraft 26.x Support**: Added support for Paper 26.x servers.
* **Structured Configuration**: Settings are grouped by purpose, validated once at startup, and old `settings.*` keys remain supported with a deprecation warning.
* **Safer Messages**: Invalid or empty MiniMessage ban reasons fall back to a safe default, and the same parsed message is used for kicking and ban-list text.
* **Improved Diagnostics**: Invalid values and scheduling failures now produce clearer warnings instead of silently using unexpected values.
* **Pardon Recovery**: Players return to their previous game mode and the main world spawn after being pardoned and rejoining.
* **Simplified Death Delay**: A positive ban delay automatically keeps players in spectator after respawning; setting it to `0` disables the spectator period and applies the ban as soon as possible. The old spectator toggle is no longer supported and is ignored with a warning.
* **Combined Name and IP Bans**: When IP banning is enabled, both the player's name and connecting IP are banned.

# New Features! (1.3.0)
* **Folia Support**: Now works on Folia servers.
* **Player-Kill-Only Mode**: Ban only when killed by other players (PvP deaths).
* **Better Ban Messages**: Colorful formatted messages with Adventure API.
* **Debug Mode**: Optional debug logging to troubleshoot issues.
* **Ban Timing Fixed**: Bans now work correctly regardless of respawn behavior.
* **Safer Teleportation**: Improved teleport handling for Folia.

# New Features! (1.2.2)
* ...existing code...

