# Cards and scheduling

[README](../README.md) · [简体中文](cards.zh-CN.md) · [Events](events.md) · [Development](development.md)

AnkiCraft v0.6.0 (`AnkiCraft-0.6.0.jar`) defaults to **OFFLINE**. Choose **ANKI_CONNECT** if you want grades to update your **real Anki collection**. The two modes keep separate schedules. Switching modes does not transfer progress.

Select the source under **Mods → AnkiCraft → Config**, or close Minecraft and edit `config/ankicraft-client.toml`. All paths below start at the Minecraft instance directory (`run/` for the development client). Worlds in the same instance share the offline files.

In a world, press **R** to request one card, **Space** (or **Enter** while typing) to reveal the answer, then **1–4** to grade. Scroll or use **Page Up / Page Down** for long text. **Esc** skips without grading, so the same card may appear again.

## Import an offline deck

Leave **Offline deck ID** empty to use the original files below. To switch decks, enter an ID such as `spanish-1` in the mod settings or set `offlineDeck = "spanish-1"` at the top level of the client TOML. Press **R** to create sample cards in `config/ankicraft/decks/spanish-1/cards.tsv`. Use this directory for the steps below. Each deck saves its own `progress.json` beside the TSV, even for identical cards. Clear the ID to return to the original deck.

Use 1–32 Unicode letters, decimal digits, combining marks, `_` or `-`. A combining mark cannot come first. AnkiCraft lowercases names and normalizes them to NFC, so `日语-A1` opens `日语-a1`. Windows device names (`con`, `prn`, `aux`, `nul`, `com0`–`com9` and `lpt0`–`lpt9`), paths and symbolic links are rejected. Invalid IDs do not fall back to the original deck.

1. Set `mode = "OFFLINE"` and press **R** in a world. If `config/ankicraft/cards.tsv` is missing, AnkiCraft creates a small sample. An existing empty file stays empty.
2. Close the card. Back up existing files before replacing them. Copy [cards.tsv](../examples/cards.tsv) to that path or save your own UTF-8 text there. From Anki, export plain text with Tab separators and HTML disabled. Put the front and back in the first two columns. AnkiCraft reads neither `.apkg` packages nor media.
3. Save the file and press **R** again. Each request rereads the files. No restart is needed for TSV edits.

### Tabs, quotes and line breaks

Use a **real Tab** between fields. Spaces and the two characters `\t` cannot separate columns. The following example contains six cards. Both `two lines` and `multiline` produce the same two-line answer.

```tsv
# Front	Back
apple	苹果
"#1"	first
"She said ""Hi"""	她说“嗨”
two lines	line one\nline two
multiline	"line one
line two"
path	"C:\new\test"
```

- The parser accepts an initial UTF-8 BOM. It skips blank lines and lines whose first non-whitespace character is `#` outside quoted fields. Quote a front that starts with `#`. A plain header such as `Front` and `Back` becomes a card.
- For ordinary cards, both sides must contain non-whitespace text. Incomplete rows are skipped. Extra columns are ignored. Leading and trailing spaces in card text are preserved.
- **Unquoted fields** decode `\n` as a newline, `\t` as a Tab and `\\` as one backslash. Other escapes such as `\q` stay unchanged.
- **Quoted fields** start with `"` at the very beginning of the field. Use actual Tabs and line breaks inside the quotes, and `""` for one double quote. Backslashes stay literal, which is useful for paths. An unclosed quote prevents the whole file from loading.

### Fill in the blanks

In offline mode, put `{{c1::answer}}` or `{{c1::answer::hint}}` in the first column. The second column is an optional note shown after the complete sentence. Save the TSV and press **R**.

```tsv
{{c1::Paris::city}} is in {{c2::France}}. Visit {{c1::Paris}}!	Europe
```

This creates two cards in order of first appearance. The first reads `[city] is in France. Visit [...]!` and the second reads `Paris is in [...]. Visit Paris!`. Press **Space** (or **Enter** while typing) to reveal all answers. Repeated numbers hide together. Each distinct number has its own schedule. The first group keeps the original row ID. Editing the row's text or note changes all its IDs.

Use positive numbers starting at 1 without leading zeros. Nested markers and braces inside answers or hints are unsupported. Invalid patterns fall back to ordinary two-column cards.

## Two-way offline cards

Under **Mods → AnkiCraft → Config**, enable **Two-way offline cards** or set `reverseCards = true` in the client configuration. It defaults to off and only affects **OFFLINE**. For a row with `apple` and `苹果`, you can now be asked for either the translation or the original word. Rows with identical sides appear once. Cloze cards never reverse, so the complete answer cannot become the question.

The original direction keeps its progress. The optional `reviewOrder` field in `progress.json` records the order of grades for alternating directions. Older progress files work without it. The reverse card has its own ID and interval and counts separately toward a group. Turning the option off hides reverse cards and keeps their progress. Back up the same two files as usual.

When both directions have cards available, each successful grade gives the other direction the next turn, even across restarts. If only one direction has cards, it continues. The selection rules below apply within each direction. For new cards, a different row takes precedence over immediately asking the same pair backwards when possible.

## Offline progress and backups

AnkiCraft picks the earliest due card first. Ties follow file order. If nothing is due, it takes the first unseen card in file order. If all cards are scheduled for later, wait until one becomes due.

The next interval starts when you grade. Let `d` be the previous interval in days, initially zero. A day lasts 24 hours. Intervals are capped at 3,650 days.

| Key | Grade | First grade or after Again | Subsequent rule |
| --- | --- | --- | --- |
| 1 | Again | 1 minute | Always 1 minute, reset `d` to 0 |
| 2 | Hard | 1 day | Multiply `d` by 1.2 and round up, minimum 1 day |
| 3 | Good | 3 days | Double `d`, minimum 3 days |
| 4 | Easy | 7 days | Triple `d`, minimum 7 days |

For example, **Good** on a new card schedules it in three days. **Hard** at the next review schedules it in four days (3 × 1.2 rounded up).

`config/ankicraft/progress.json` stores the due time (`dueMillis`, Unix milliseconds) and `intervalDays` for each graded card. IDs depend on the parsed front and back. Reordering preserves progress. Changing either side, even its spacing, can create a new card. Identical pairs get separate numbers in file order. Removing a row leaves its saved schedule available if the same ID returns.

**Back up both files together.** Wait for grading to finish, close Minecraft and copy `cards.tsv` and `progress.json` (if present) outside `config/ankicraft/`. To restore, close the game, keep a copy of the current pair and put the matching backup in its place. To start over with the same cards, move only `progress.json` out of the directory. A successful offline grade writes a temporary file and atomically replaces the progress file.

## Connect to desktop Anki

**Back up your Anki collection and try a test deck first.** Open the intended profile in desktop Anki on the same computer. AnkiConnect must accept local API v6 requests without an API key. Edit the existing top-level settings, replacing the example deck with yours.

```toml
mode = "ANKI_CONNECT"
deck = "Study::English"
tag = ""
port = 8765
```

To limit both due and new cards to one tag, set `tag = "Study::Verbs"` or use **Anki tag** in the mod settings. This requires Anki 2.1.50+ and matches the full tag, excluding child tags. Enter a single name without spaces. Leave it blank to disable filtering. If you also select a deck, both filters apply.

A blank `deck` searches all decks. AnkiCraft trims the name and escapes search metacharacters such as `*` and `_`. Enter a deck name, not a search expression. The client sends HTTP POST requests directly to `127.0.0.1` on the configured port (1–65535, default 8765). It bypasses proxies and refuses redirects. AnkiCraft sends no cards or grades to the Minecraft server.

### What appears and what gets saved

For this example, `findCards` runs the first search, then the second only if it finds no usable due card. You can paste each line separately into Anki's browser. Both searches exclude suspended and buried cards.

```text
"deck:Study::English" is:due -is:suspended -is:buried
"deck:Study::English" is:new -is:suspended -is:buried
```

AnkiCraft calls `cardsInfo` for individual IDs in the order returned. It extracts plain text from the rendered question and answer, decodes HTML entities, removes styles, scripts and sound markers, and collapses whitespace. On the back, `<hr id="answer">` discards the repeated front before it. Cards with either side empty after conversion are skipped. Image-only and audio-only cards may therefore disappear. Search order and counts can differ from Anki's daily study queue.

Each grade sends one `answerCards` request with the card ID and `ease` (1 Again, 2 Hard, 3 Good, 4 Easy). Only `[true]` with no API error confirms success. Anki handles scheduling. Offline backups cannot restore Anki grades.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| **R** does nothing | Check the key binding, focus the game and close other screens. Wait for damage or a pending request or save to finish. |
| No cards ready to review | Press **R** for the manual status message. Offline, check real Tabs, both columns and due times. In Anki, try the searches above and check for text on both sides. |
| Cannot read cards or progress | Check the instance path, UTF-8 encoding, closing quotes and file permissions. Back up both files before testing with `progress.json` moved aside. If that helps, restore a known good backup. |
| Anki connection error | Check the active profile, add-on, port and key requirements. Connection timeout is 2 seconds, with a 5-second limit per API call. Checking many unusable cards can take several calls. |
| Grade not confirmed | **Check the record before grading again.** Anki may have saved the grade before a timeout. AnkiCraft does not retry automatically. Offline, check free space and permission to create and replace files in the directory. |
