# Configuration (`config.yml`)

After any change run `/wbc reload`. No restart is needed.

```yaml
language: en          # en, sk, cs, es, hu or your own file in lang/
enabled: true         # automatic broadcasts on/off (commands keep working)
interval: 300         # seconds between automatic broadcasts
start-delay: 60       # seconds before the first broadcast after startup
random: false         # true = random order, false = order from broadcasts.yml

players:
  min-players: 1      # minimum players online for automatic broadcasts (0 = always)
  count-afk: false    # do AFK players count towards min-players?
  send-to-afk: true   # do AFK players receive broadcasts?
  afk-after: 300      # seconds of inactivity before a player is AFK (0 = off)
  afk-placeholder: "" # optional, e.g. "%essentials_afk%" or "%cmi_user_afk%"
  afk-values:         # values of afk-placeholder that mean "AFK"
    - "yes"
    - "true"

log-to-console: true  # print broadcasts to the console
empty-lines: true     # empty line before and after each broadcast

sound:
  name: "minecraft:block.note_block.pling"   # "" = no sound
  volume: 1.0
  pitch: 1.0

disabled-worlds: []   # worlds that do not receive broadcasts
```

## Options

| Option | Default | Description |
|---|---|---|
| `language` | `en` | Language file from `lang/` (without `.yml`). Falls back to `en` if missing. |
| `enabled` | `true` | Turns the automatic rotation on/off. `/wbc send` and `/wbc next` still work. |
| `interval` | `300` | Seconds between automatic broadcasts. |
| `start-delay` | `60` | Seconds before the first automatic broadcast. |
| `random` | `false` | Random order instead of file order. The same broadcast is never sent twice in a row. |
| `players.min-players` | `1` | If fewer players are counted, the broadcast is skipped and the rotation does not move. |
| `players.count-afk` | `false` | `true` = all online players count. `false` = only active players count. |
| `players.send-to-afk` | `true` | `false` = AFK players do not receive broadcasts. |
| `players.afk-after` | `300` | Built-in idle detection (Paper). `0` disables it. |
| `players.afk-placeholder` | `""` | AFK detection through PlaceholderAPI (EssentialsX, CMI, ...). |
| `players.afk-values` | `yes, true` | Placeholder results that mean the player is AFK (case-insensitive). |
| `log-to-console` | `true` | Also print broadcasts to the console. |
| `empty-lines` | `true` | Empty line before and after each broadcast. |
| `sound.name` | note block pling | Any Minecraft sound key. Empty = no sound. |
| `disabled-worlds` | `[]` | World names that never receive broadcasts. |

## How AFK detection works
A player is AFK when **either** of these is true:
1. They have been inactive for `afk-after` seconds (Paper's built-in idle time).
2. `afk-placeholder` returns one of `afk-values`.
