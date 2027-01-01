# 💀 DeathBan

A lightweight and simple plugin that bans players when they die. Perfect for hardcore survival servers!

**Got ideas or suggestions? Join our Discord!**  

[![discord](https://img.shields.io/discord/903750807957147718?color=7289da&label=discord&logo=discord&logoColor=white)](https://discord.com/invite/BeYVQ3fhF4)

---

## ✨ Features

- 🎮 **Simple & Lightweight** - Minimal resource usage
- 🔥 **Folia Support** - Works on modern Folia servers
- ⚔️ **PvP Mode** - Ban only when killed by other players
- 🎨 **Colorful Ban Messages** - Support for Adventure API with colors and formatting
- ⏱️ **Flexible Timing** - Customizable ban delay and duration
- 👁️ **Death Grace Period** - Players wait in spectator mode during the ban delay
- 🏠 **Spawn Return** - Pardoned players return to the main world spawn when they rejoin
- 🔐 **IP Banning** - Optionally ban both the player and their connecting IP

---

## 📋 Configuration

```yaml
death:
  player-kill-only: false     # Only ban when killed by another player

ban:
  delay-seconds: 3            # 0 = ban as soon as possible; positive = spectator until the ban
  duration-minutes: 30        # 0 = permanent
  ip-ban: false               # Also ban the connecting IP; shared networks may affect other players

permissions:
  ignore-immune: false        # Ignore the deathban.immune permission

messages:
  ban-reason: |-
    <bold><red>Game Over!</red></bold>

    <gray>You were banned for dying in combat.</gray>

debug:
  enabled: false
```

Configuration values are read and validated at startup; restart the server after editing them. Existing `settings.*` keys are still accepted for compatibility and produce a deprecation warning; move them to the grouped keys above when convenient. The old `death.spectator-after-death` and `settings.spectator-after-death` options are ignored: a positive `ban.delay-seconds` automatically puts the player in spectator after respawning while the ban is pending, and `0` disables this spectator period. Pending bans are kept in memory, so a server restart during the configured delay cancels that pending ban.

### Color & Format Support

The `messages.ban-reason` field supports Adventure API MiniMessage formatting:

**Colors:** `<red>`, `<blue>`, `<green>`, `<yellow>`, `<aqua>`, `<light_purple>`, `<gold>`, `<gray>`

**Formatting:** `<bold>`, `<italic>`, `<underlined>`, `<strikethrough>`

**Example:**
```yaml
messages:
  ban-reason: "<bold><red>BANNED!</red></bold>\n<yellow>Reason: <gray>Died in combat</gray></yellow>"
```

---

## 🔑 Permissions

| Permission      | Description                     |
|-----------------|---------------------------------|
| `deathban.immune` | Immunity from death bans        |

---

## 📝 Changelog

### Version 2026.1
- ✅ Reworked and validated the grouped configuration, with compatibility warnings for legacy settings.
- ✅ The ban delay now controls the spectator grace period: `0` disables it, and a positive delay keeps the player in spectator until the ban.
- ✅ Pardoned players return to their previous game mode and the main world spawn when they rejoin.
- ✅ Enabling `ban.ip-ban` now bans both the player's name and connecting IP.
- ✅ Safer ban-message fallbacks and clearer configuration and scheduling diagnostics.

### Version 1.3.0
- ✅ Folia Support
- ✅ Player-Kill-Only Mode
- ✅ Better Ban Messages (Adventure API)
- ✅ Debug Mode
- ✅ Ban Timing Fixed
- ✅ Safer Teleportation

---

## 🚀 Installation

1. Download the latest `DeathBan.jar`
2. Place it in your `plugins` folder
3. Restart your server
4. Configure `plugins/DeathBan/config.yml` to your needs and restart the server

**Enjoy! 💀**

