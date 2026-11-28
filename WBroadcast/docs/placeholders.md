# Placeholders

## Built-in (in broadcasts and messages)
| Placeholder | Value |
|---|---|
| `{prefix}` | Prefix from the active language file |
| `{player}` | Name of the player reading the message |
| `{world}` | World the player is in |
| `{online}` | Players online |
| `{active}` | Players online that are not AFK |
| `{afk}` | Players online that are AFK |
| `{max}` | Maximum players |

## PlaceholderAPI
Any PlaceholderAPI placeholder works in broadcasts and in plugin messages. It is resolved for the player who reads the message.
Colours returned with `§` are converted automatically.

Examples: `%player_displayname%`, `%vault_prefix%`, `%server_tps_1%`, `%statistic_deaths%`

## Provided by WBroadcast
Use these in other plugins (scoreboard, TAB, holograms, ...).

| Placeholder | Value |
|---|---|
| `%wbroadcast_next%` | Seconds until the next automatic broadcast (`-1` if stopped) |
| `%wbroadcast_next_formatted%` | Same as `mm:ss` (`-` if stopped) |
| `%wbroadcast_last%` | ID of the last sent broadcast |
| `%wbroadcast_count%` | Number of loaded broadcasts |
| `%wbroadcast_running%` | `true` / `false` |
| `%wbroadcast_language%` | Active language code |
| `%wbroadcast_active%` | Players online that are not AFK |
| `%wbroadcast_afk%` | Players online that are AFK |
| `%wbroadcast_min_players%` | Configured minimum players |
| `%wbroadcast_is_afk%` | `true` / `false` for the viewing player |
