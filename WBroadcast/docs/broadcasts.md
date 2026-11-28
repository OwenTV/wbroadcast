# Broadcasts (`broadcasts.yml`)

Every broadcast has an **ID** (the key), used by `/wbc send <id>`.

```yaml
broadcasts:
  welcome:
    mode: auto
    lines:
      - "{prefix}{#55FFFF>}&lWelcome to the server, {player}!{#5555FF<}"
      - "{prefix}&7There are &a{online}&7/&a{max} &7players online."
    translations:
      sk:
        - "{prefix}{#55FFFF>}&lVitaj na serveri, {player}!{#5555FF<}"
        - "{prefix}&7Práve hrá &a{online}&7/&a{max} &7hráčov."

  restart:
    mode: manual
    permission: wbroadcast.send.restart
    lines:
      - "{prefix}{#FF5555>}&lServer restart{#FFAA00<} &fin &c5 minutes&f!"
```

## Options

| Option | Required | Description |
|---|---|---|
| `mode` | no (default `auto`) | `auto` = part of the automatic rotation and can be sent by command. `manual` = only by `/wbc send <id>`. |
| `permission` | no | Permission needed for `/wbc send <id>`. Default: `wbroadcast.send.<id>`. |
| `lines` | **yes** | One or more lines of text. |
| `translations` | no | Lines per language code. Used when `language` in config.yml matches; otherwise `lines` is used. |

## Rotation order
Only `mode: auto` broadcasts take part in the rotation. They are sent in the order they appear in the file, or randomly if `random: true`.

## Who can send what
A player can send a broadcast when they have **one** of:
- `wbroadcast.admin`
- `wbroadcast.send.*`
- the broadcast's own permission

Tab completion only suggests broadcasts the player is allowed to send.

## Included examples
| ID | Mode |
|---|---|
| `welcome`, `discord`, `rules`, `vote`, `store` | auto |
| `server`, `restart`, `event`, `maintenance` | manual |

The `server` broadcast uses `%server_tps_1%` and `%player_ping%`. Install their expansions:
```
/papi ecloud download Server
/papi ecloud download Player
/papi reload
```
