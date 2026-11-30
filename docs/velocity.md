# Velocity (network-wide broadcasts)

The **same jar** works on Paper and on Velocity. Put it on Velocity and every player on every server of your network receives the broadcasts. Nothing needs to be installed on the backend servers.

## Installation
1. Put `WBroadcast-1.1.0.jar` into Velocity's `plugins/` folder.
2. Restart Velocity.
3. Edit `plugins/wbroadcast/config.yml` and `broadcasts.yml`.
4. Run `/wbc reload`.

> Do **not** also install WBroadcast on the backend servers with the same broadcasts, or players will see them twice.
> PlaceholderAPI is **not** needed on Velocity.

## Files
```
plugins/wbroadcast/
├── config.yml        proxy settings (interval, min players, sound, disabled servers)
├── broadcasts.yml    same format as on Paper + servers / exclude-servers
└── lang/             same language files as on Paper
```

## config.yml (Velocity)
```yaml
language: en
enabled: true
interval: 300
start-delay: 60
random: false
min-players: 1          # players on the whole network
log-to-console: true
empty-lines: true
sound:
  name: "minecraft:block.note_block.pling"   # needs 1.19.3+ clients
  volume: 1.0
  pitch: 1.0
disabled-servers: []    # server names from velocity.toml
```

## Per-broadcast servers
```yaml
broadcasts:
  network:
    mode: auto
    servers:            # only these servers (empty / missing = all)
      - lobby
    lines:
      - "{prefix}&fYou are on &e{server}&f. &a{online} &fplayers are on the network!"

  event:
    mode: manual
    exclude-servers:    # never on these servers
      - lobby
    lines:
      - "{prefix}&dEVENT &fis starting now!"
```
On Paper, broadcasts with a `servers:` list are skipped, because they are meant for the network only.

## Placeholders on Velocity
| Placeholder | Value |
|---|---|
| `{prefix}` | Prefix from the language file |
| `{player}` | Player name |
| `{server}` | Server the player is on |
| `{server_online}` | Players on that server |
| `{online}` | Players on the whole network |
| `{max}` | `show-max-players` from velocity.toml |

PlaceholderAPI (`%...%`) placeholders do not exist on Velocity and are shown as plain text there.

## Differences from Paper
| Feature | Paper | Velocity |
|---|---|---|
| Broadcast to | players on that server | every server of the network |
| PlaceholderAPI | ✅ required | ❌ not available |
| AFK detection | ✅ | ❌ (all online players count) |
| `%wbroadcast_...%` placeholders | ✅ | ❌ |
| Server filters | – | ✅ `servers` / `exclude-servers` / `disabled-servers` |
| Worlds filter | ✅ `disabled-worlds` | – |

## Permissions
Same as on Paper (`wbroadcast.admin`, `wbroadcast.reload`, `wbroadcast.send.<id>`, ...).
Velocity has no default permissions, so use a permission plugin such as **LuckPerms (Velocity)**. The console can always use every command.
