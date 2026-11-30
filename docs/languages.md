# Server languages

Server language settings are available from CelestialDash 1.2.1. The earlier 1.1.8 JAR uses text settings in `config.yml`.

## Switch to Spanish

Start the updated plugin once to create `plugins/CelestialDash/lang/`. Set the following keys in the existing `plugins/CelestialDash/config.yml` and run `/cdash reload`. Keep the other entries in your existing `chronicle` section.

```yaml
language: es
chronicle:
  language: server
```

English (`en`) is the default for commands, dash and amulet feedback, item names and descriptions, and the resource pack prompt. English and Spanish ship complete. With `chronicle.language: client` (the default), the book and its delivery notice follow the player's Minecraft language. The plugin includes the original stories in English, Spanish, Portuguese, Italian, French and Russian. Use `server` to give everyone the book in the selected server language.

## Add a translation

1. Copy `lang/en.yml` to a new file such as `lang/nl.yml`. Save it as UTF-8. A partial file also works.
2. Edit the values, keeping their keys, indentation and value types. The command names and subcommands in help examples must remain usable. Preserve placeholders such as `%player%`, `%seconds%`, `%label%`, `%command%`, `%uses%` and `%max-uses%` in the entries that already use them.
3. Set `language: nl` in `config.yml` and run `/cdash reload`. Try `/cdash help`, give yourself a fresh Tear and request a new book. To test the translated book with a different client language, set `chronicle.language: server`.

A minimal Dutch file can contain just the following entries. Other keys use your editable English catalogue, then the English text inside the plugin. Keep locale filenames lowercase, using underscores for regions, such as `pt_br.yml`. In client mode the book checks the regional catalogue, its base language, and then English.

```yaml
messages:
  usage-header: "&eOpdrachten"
items:
  tear:
    name: "&bHemelse traan"
```

| Catalogue section | What to edit |
| --- | --- |
| `messages` | Chat, command help, permission errors and amulet charge notifications. |
| `challenge` (1.3.0) | Progress, completion help and the unlock notice use the server language. Keep `%progress%` and `%goal%` in the help lines and `%label%` in the recovery command. |
| `journal` (1.4.0-SNAPSHOT) | Journal labels, chapter buttons and milestone states follow the Chronicle language. The command help description uses the server language. Keep `%progress%` and `%goal%` in `journal.progress`. |
| `dash-action-bar` | Ready, cooldown and second-dash text. An empty string hides that state. |
| `resource-pack.prompt` | The prompt shown with the next pack offer. The pack URL, hash and delivery settings stay in `config.yml`. |
| `items.tear` and `items.amulet` | Display name and a YAML list of lore lines. Amulet lore can show current and maximum charges. |
| `chronicle` | Book title, author, delivery notice and story. Use a list of text blocks under `pages`. From 1.3.0, `epilogue-pages` uses the same format and book language. Blank lines separate paragraphs and the plugin wraps them for the Minecraft book. Keep the title within 32 characters. |

When updating a translation, compare its keys with the English catalogue shipped in the new JAR. Existing translation files are preserved on reload and upgrade. Use new copies of items and books to check changed text. Books already in players' inventories keep the text they received.

On upgrade from 1.2.1, 1.3.0 supplies missing challenge and epilogue entries from the matching bundled language where available. You can add those keys to your existing file to customise them.

## Upgrade a customized 1.1.8 server

Keep your existing `config.yml` when replacing the JAR. A customized legacy `messages.*`, `dash-action-bar.ready`, `dash-action-bar.cooldown`, `dash-action-bar.second-dash` or `resource-pack.prompt` takes precedence over the selected language. Values matching the original 1.1.8 defaults allow the translated text through. For example, a custom help heading remains visible after you select Spanish, while the other help lines change language.

To move a customized value into a translation, copy it to the same key in the appropriate language file, remove **only that text key** from `config.yml`, then run `/cdash reload`. Keep gameplay settings such as `dash-action-bar.enabled` and `resource-pack.url` in place. This lets each language use its own text for that key.

## Verification on 2026-11-28

The Java 17 Maven suite passed all 180 tests. The language tests cover malformed YAML, missing or incorrectly typed entries, blank text, client locale selection, the localized HUD and pack prompt, and compatibility with existing items.

On isolated Paper 1.20 and 26.3 servers, a headless player connected to each server while the administrator exercised the normal commands. Both passed the following checks.

- Started with the published 1.1.8 configuration, a custom help heading and a changed dash strength. Startup left the file byte-for-byte intact.
- Selected Spanish and reloaded. The custom help heading survived, the command confirmation appeared in Spanish, and newly issued Tears and Chronicles had Spanish text. The player's original English book remained in the inventory.
- Added a partial language file while the server was running. A new Tear had the custom name and English fallback lore. A new book contained the custom title and first page. Untranslated command help appeared in English.
- Edited that file again and reloaded. The new confirmation appeared immediately and the configuration file remained byte-for-byte intact.

The live checks read the actual inventory and written-book metadata on the servers. HUD and resource pack prompt translations were checked in the automated suite.
