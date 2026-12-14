# CommandGuard

> Cross-platform command blocker and tab-complete manager for Minecraft networks.

[![Modrinth Version](https://img.shields.io/modrinth/v/commandguard?label=Modrinth&color=00AF5C&logo=modrinth)](https://modrinth.com/plugin/commandguard)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/commandguard?label=Downloads&color=00AF5C&logo=modrinth)](https://modrinth.com/plugin/commandguard)
[![Bukkit servers](https://img.shields.io/bstats/servers/36058?label=Bukkit%20servers&color=1ecb40)](https://bstats.org/plugin/bukkit/CommandGuard/36058)
[![Bukkit players](https://img.shields.io/bstats/players/36058?label=Bukkit%20players&color=1ecb40)](https://bstats.org/plugin/bukkit/CommandGuard/36058)
[![Velocity servers](https://img.shields.io/bstats/servers/36059?label=Velocity%20servers&color=1ecb40)](https://bstats.org/plugin/velocity/CommandGuard/36059)
[![Velocity players](https://img.shields.io/bstats/players/36059?label=Velocity%20players&color=1ecb40)](https://bstats.org/plugin/velocity/CommandGuard/36059)
[![JitPack](https://jitpack.io/v/1wairesd/CommandGuard.svg)](https://jitpack.io/#1wairesd/CommandGuard)
[![License](https://img.shields.io/github/license/1wairesd/CommandGuard)](LICENSE)
[![CodeFactor](https://www.codefactor.io/repository/github/1wairesd/commandguard/badge)](https://www.codefactor.io/repository/github/1wairesd/commandguard)

---

## Platforms

| Platform       | Versions   |
|----------------|------------|
| Paper / Spigot | 1.16.5+    |
| Velocity       | 3.x        |

## Features

- **Tab-complete filtering** — players only see commands they're allowed to use
- **Command blocking** with custom actions: `message`, `title`, `sound`, `console_command`, `give_potion_effect`
- **Whitelist mode** — allow only specific commands, block everything else
- **Permission groups** with priority, inheritance (`extends`) and same-priority merging
- **Per-server groups** — different tab lists per backend server (proxy only)
- **Cross-server TabSync** — proxy pushes the allowed list to backend via plugin messaging
- **Spy-client protection** — filters raw TAB_COMPLETE packets so hack clients can't discover hidden commands
- **Multi-language** — `en_EN`, `ru_RU` bundled, add your own in `plugins/CommandGuard/lang/`
- **Colon command blocking** — optionally block all `namespace:command` bypasses

---

## Installation

1. Download the jar for your platform from [Modrinth](https://modrinth.com/plugin/commandguard)
2. Drop it into `plugins/`
3. Start the server — config and lang files are generated automatically
4. Edit `plugins/CommandGuard/config.yml`
5. Run `/cg reload` (Spigot) or `/cgv reload` (Velocity)

---

## API

Use the CommandGuard API to listen to the `CommandBlockedEvent` or query tab groups from another plugin.

### Gradle

```groovy
maven {
    name = "jitpack.io"
    url = "https://jitpack.io"
}
```

```groovy
compileOnly 'com.github.1wairesd:CommandGuard:VERSION:api'

```

### Maven

```xml
<repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
</repository>
```

```xml
<dependency>
    <groupId>com.github.1wairesd</groupId>
    <artifactId>CommandGuard</artifactId>
    <version>VERSION</version>
    <classifier>api</classifier>
    <scope>provided</scope>
</dependency>
```

Replace `VERSION` with a release tag (e.g. `2025.04.4`) or `main-SNAPSHOT` for the latest commit.

### Usage example

```java
// Listen to the blocked event on Spigot
@EventHandler
public void onCommandBlocked(BukkitCommandBlockedEvent event) {
    event.getPlayer().sendMessage("Blocked: " + event.getFullCommand());
    event.setCancelled(true); // allow the command through
}

// Query tab groups via the API
CGAPI api = CGAPIProvider.get();
List<String> allowed = api.getTabGroupManager().getTabCommands(permissions);
```

---

## Commands

| Command | Platform | Permission | Description |
|---------|----------|------------|-------------|
| `/cg reload` | Spigot | `commandguard.admin` | Reload config and refresh tab for all players |
| `/cg check <player>` | Spigot | `commandguard.admin` | Show active tab group for a player |
| `/cg updategroup <player>` | Spigot | `commandguard.admin` | Push updated tab list to a player |
| `/cgv reload` | Velocity | `commandguard.admin` | Reload config and push TabSync to all players |
| `/cgv check <player>` | Velocity | `commandguard.admin` | Show active tab group for a player |
| `/cgv updategroup <player>` | Velocity | `commandguard.admin` | Push TabSync to a player |

## Permissions

| Permission | Description |
|------------|-------------|
| `commandguard.admin` | Access to all `/cg` and `/cgv` commands |
| `commandguard.bypass.commands` | Bypass command blocking |
| `commandguard.bypass.tab` | Bypass tab-complete filtering |
| `commandguard.tab.<group>` | Assign a player to a tab group |

---

## Documentation

[1wairesd.github.io/1wairesdIndustriesWiki](https://1wairesd.github.io/1wairesdIndustriesWiki/docs/CommandGuard/commandguard-intro)

---

## Metrics

CommandGuard includes anonymous [bStats](https://bstats.org) usage metrics (server and player counts, plugin and platform versions) to help prioritize development. No player data, IPs or world data are ever collected.

Server owners can opt out by setting `enabled: false` in `plugins/bStats/config.yml` (Spigot/Paper) or `plugins/bStats/config.txt` (Velocity).

---

## License

MIT
