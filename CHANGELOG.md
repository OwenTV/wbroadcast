# Changelog

## 1.1.0 - Velocity support
- **The same jar now also runs on Velocity** and broadcasts to every server of the network
- Per-broadcast `servers` and `exclude-servers`, global `disabled-servers` (Velocity)
- New placeholders on Velocity: `{server}`, `{server_online}`; `{online}` counts the whole network
- `/wbc status` shows network info on Velocity (new `status-proxy` message in all languages)
- New example broadcast `network` (lobby only)
- Broadcasts with a `servers:` list are skipped on Paper
- Colour and gradient formatting moved to a shared class (no change in behaviour)

## 1.0.0 - Initial release
- Automatic and command-only broadcasts in `broadcasts.yml`
- Per-broadcast and per-command permissions
- Minimum players with AFK handling (Paper idle time + PlaceholderAPI)
- Gradients, HEX and & colour codes
- PlaceholderAPI support + 10 own placeholders
- 5 languages: EN, SK, CS, ES, HU + per-broadcast translations
- Commands: help, reload, list, send, next, status
