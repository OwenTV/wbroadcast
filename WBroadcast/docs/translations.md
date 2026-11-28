# Translations

## Included languages
| Code | Language |
|---|---|
| `en` | English (default) |
| `sk` | Slovenčina |
| `cs` | Čeština |
| `es` | Español |
| `hu` | Magyar |

Switch the language in `config.yml`:
```yaml
language: sk
```
then run `/wbc reload`.

## What is translated where
| What | File |
|---|---|
| Prefix, command messages, help, status | `lang/<code>.yml` |
| Broadcast texts | `broadcasts.yml` → `translations:` of each broadcast |

## Add your own language
1. Copy `plugins/WBroadcast/lang/en.yml` to e.g. `lang/de.yml`.
2. Translate the texts (keep the keys and the `{...}` placeholders).
3. Optionally add `de:` under `translations:` of your broadcasts.
4. Set `language: de` in `config.yml` and run `/wbc reload`.

Any message missing from your file falls back to English.
Bundled language files are never overwritten. Deleted ones are recreated on reload.
