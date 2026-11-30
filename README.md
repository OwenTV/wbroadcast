<p align="center">
  <img src="assets/banner.png" alt="WBroadcast" width="100%">
</p>

<p align="center">
  <b>Announcements for Paper and Velocity. One server or your whole network. Automatic or command-only, with gradients, PlaceholderAPI and 5 languages.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.1.0-FF7A3D">
  <img src="https://img.shields.io/badge/Paper-26.2%2B-FFC233">
  <img src="https://img.shields.io/badge/Velocity-4.3%2B-5555FF">
  <img src="https://img.shields.io/badge/Java-25-FF4D5E">
  <img src="https://img.shields.io/badge/Paper%20requires-PlaceholderAPI-1E2230">
</p>

---

## Contents
- [Features](#features)
- [Requirements](#requirements)
- [Velocity (network)](#velocity-network)
- [Installation](#installation)
- [Files](#files)
- [Commands](#commands)
- [Permissions](#permissions)
- [Formatting](#formatting)
- [Placeholders](#placeholders)
- [Documentation](#documentation)
- [Building from source](#building-from-source)
- [Support](#support)

## Features
- **One jar for Paper and Velocity**: on Velocity it broadcasts to **every server of your network**
- **Server filters** on Velocity: only some servers, or all except some
- **Automatic rotation**: in order or random, never the same broadcast twice in a row
- **Command-only broadcasts** for restarts, events or maintenance
- **Per-broadcast and per-command permissions**
- **Minimum players**: broadcasts start only when enough players are online
- **AFK-aware**: AFK players can be excluded from the count and/or from receiving broadcasts
- **Gradients**, **HEX** and classic **& colour codes**
- **Multi-line messages**, optional **sound**, **disabled worlds**
- **PlaceholderAPI** in every message + **10 own placeholders**
- **5 languages included**: English, Slovak, Czech, Spanish, Hungarian
- **Per-broadcast translations**
- Lightweight, no database, uses Paper's region schedulers

## Requirements
| | |
|---|---|
| Platform | Paper **26.2+** or Velocity **4.3+** |
| Java | **25** |
| Dependency | [PlaceholderAPI](https://hangar.papermc.io/HelpChat/PlaceholderAPI), required **on Paper only** |

## Installation
**Paper (one server)**
1. Install **PlaceholderAPI**.
2. Download `WBroadcast-1.1.0.jar` from [Releases](../../releases) and put it into `plugins/`.
3. Restart the server.
4. Edit `plugins/WBroadcast/broadcasts.yml` and `config.yml`.
5. Run `/wbc reload`.

**Velocity (whole network)**
1. Put the **same** `WBroadcast-1.1.0.jar` into Velocity's `plugins/`.
2. Restart Velocity.
3. Edit `plugins/wbroadcast/broadcasts.yml` and `config.yml`.
4. Run `/wbc reload`.

## Velocity (network)
On Velocity, WBroadcast sends broadcasts to every player on every backend server. You do not need it on the backend servers.
- `servers:` / `exclude-servers:` per broadcast, `disabled-servers:` globally
- Extra placeholders: `{server}`, `{server_online}`; `{online}` = whole network
- No PlaceholderAPI and no AFK detection on the proxy

Full guide: [docs/velocity.md](docs/velocity.md)

## Files
```
plugins/WBroadcast/
├── config.yml        settings: interval, min players, AFK, sound, worlds, language
├── broadcasts.yml    all broadcasts (auto / manual, permission, translations)
└── lang/
    ├── en.yml  sk.yml  cs.yml  es.yml  hu.yml   prefix + plugin messages
```

## Commands
Alias: `/wbc`

| Command | Description | Permission |
|---|---|---|
| `/wbroadcast help` | Show help | any WBroadcast permission |
| `/wbroadcast reload` | Reload config, broadcasts and language | `wbroadcast.reload` |
| `/wbroadcast list` | List broadcasts with mode and permission | `wbroadcast.list` |
| `/wbroadcast send <id>` | Send a broadcast now | `wbroadcast.send.<id>` |
| `/wbroadcast next` | Send the next automatic broadcast now | `wbroadcast.next` |
| `/wbroadcast status` | State, players, AFK, countdown | `wbroadcast.status` |

## Permissions
| Permission | Description | Default |
|---|---|---|
| `wbroadcast.admin` | Everything below | OP |
| `wbroadcast.reload` | `/wbc reload` | OP |
| `wbroadcast.list` | `/wbc list` | OP |
| `wbroadcast.next` | `/wbc next` | OP |
| `wbroadcast.status` | `/wbc status` | OP |
| `wbroadcast.send.*` | Send any broadcast | OP |
| `wbroadcast.send.<id>` | Send one broadcast (or the custom `permission:` from broadcasts.yml) | no |

## Formatting
```
&0-&9 &a-&f          colours
&l &o &n &m &k &r    bold, italic, underline, strikethrough, obfuscated, reset
&#FF8800             HEX colour
{#FF0000>}Text{#0000FF<}                  gradient
{#FF0000>}Te{#00FF00<>}xt{#0000FF<}       gradient with more colours
```

## Placeholders
**Built-in:** `{prefix}` `{player}` `{online}` `{max}`. Paper adds `{world}` `{active}` `{afk}`, Velocity adds `{server}` `{server_online}`

**PlaceholderAPI (Paper):** any placeholder, e.g. `%player_displayname%`, `%vault_prefix%`, `%server_tps_1%`

**Provided by WBroadcast (Paper):** `%wbroadcast_next%`, `%wbroadcast_next_formatted%`, `%wbroadcast_last%`, `%wbroadcast_count%`, `%wbroadcast_running%`, `%wbroadcast_language%`, `%wbroadcast_active%`, `%wbroadcast_afk%`, `%wbroadcast_min_players%`, `%wbroadcast_is_afk%`

## Documentation
- [Configuration (config.yml)](docs/configuration.md)
- [Broadcasts (broadcasts.yml)](docs/broadcasts.md)
- [Placeholders](docs/placeholders.md)
- [Translations](docs/translations.md)
- [Velocity / network](docs/velocity.md)
- [Changelog](CHANGELOG.md)

## Building from source
Requires **JDK 25** and **Maven**.
```bash
mvn clean package
```
The jar is created at `target/WBroadcast-1.1.0.jar`.

## Support
Found a bug or have an idea? Open an [issue](../../issues) or contact me on BuiltByBit.

---
<p align="center">© owen. All rights reserved. See <a href="LICENSE">LICENSE</a>.</p>
