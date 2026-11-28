<p align="center">
  <img src="assets/banner.png" alt="WBroadcast" width="100%">
</p>

<p align="center">
  <b>Server-wide announcements for Paper. Automatic or command-only, with gradients, PlaceholderAPI and 5 languages.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.0.0-FF7A3D">
  <img src="https://img.shields.io/badge/Paper-26.2%2B-FFC233">
  <img src="https://img.shields.io/badge/Java-25-FF4D5E">
  <img src="https://img.shields.io/badge/requires-PlaceholderAPI-1E2230">
</p>

---

## Contents
- [Features](#features)
- [Requirements](#requirements)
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
| Server | Paper **26.2** or newer |
| Java | **25** |
| Dependency | [PlaceholderAPI](https://hangar.papermc.io/HelpChat/PlaceholderAPI) (required) |

## Installation
1. Install **PlaceholderAPI**.
2. Download `WBroadcast-1.0.0.jar` from [Releases](../../releases) and put it into `plugins/`.
3. Restart the server.
4. Edit `plugins/WBroadcast/broadcasts.yml` and `config.yml`.
5. Run `/wbc reload`.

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
**Built-in:** `{prefix}` `{player}` `{world}` `{online}` `{active}` `{afk}` `{max}`

**PlaceholderAPI:** any placeholder, e.g. `%player_displayname%`, `%vault_prefix%`, `%server_tps_1%`

**Provided by WBroadcast:** `%wbroadcast_next%`, `%wbroadcast_next_formatted%`, `%wbroadcast_last%`, `%wbroadcast_count%`, `%wbroadcast_running%`, `%wbroadcast_language%`, `%wbroadcast_active%`, `%wbroadcast_afk%`, `%wbroadcast_min_players%`, `%wbroadcast_is_afk%`

## Documentation
- [Configuration (config.yml)](docs/configuration.md)
- [Broadcasts (broadcasts.yml)](docs/broadcasts.md)
- [Placeholders](docs/placeholders.md)
- [Translations](docs/translations.md)
- [Changelog](CHANGELOG.md)

## Building from source
Requires **JDK 25** and **Maven**.
```bash
mvn clean package
```
The jar is created at `target/WBroadcast-1.0.0.jar`.

## Support
Found a bug or have an idea? Open an [issue](../../issues) or contact me on BuiltByBit.

---
<p align="center">© owen. All rights reserved. See <a href="LICENSE">LICENSE</a>.</p>
