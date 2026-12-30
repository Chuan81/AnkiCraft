# AnkiCraft

English · [简体中文](README.zh-CN.md)

Review flashcards while playing **Minecraft Java Edition 1.21.1**. Press **R** for one card or let activities like waking up trigger a review. Start with the included offline cards or connect to Anki on your computer.

[Download v0.7.0](https://github.com/Chuan81/AnkiCraft/releases/tag/v0.7.0) · [Build instructions](docs/development.md) · [Card sources](docs/cards.md) · [28 events](docs/events.md)

## Install v0.7.0

1. Set up a Minecraft 1.21.1 instance with Java 21 and **NeoForge 21.1.269 or later in the 21.1 series**.
2. Put `AnkiCraft-0.7.0.jar` and [Kotlin for Forge](https://www.curseforge.com/minecraft/mc-mods/kotlin-for-forge/files/10656689) (NeoForge build, version 5.14.0 or later in the 5.x series) in that instance’s `mods/` folder.
3. Launch the NeoForge profile and check that **AnkiCraft** appears under **Mods**. Only the client needs the mod.

## Review your first card

For fewer interruptions, enable `inviteOnly` in the mod settings. Events show a six-second reminder and only **R** fetches a card. In Survival, try `alertRadius = 12` to delay automatic prompts near visible enemies. Both options are off by default.

Join a world, stand somewhere safe and press **R**. The first offline review creates three sample cards. You can rebind **R**, **J**, **K** and **U** under **Options → Controls → Key Binds → AnkiCraft**.

| Control | Action |
| --- | --- |
| **R** | Request one card, bypassing the automatic chance and cooldown |
| **J** | Pause automatic reviews for 10 real minutes by default (set `quietMinutes` to adjust). Press again to resume early. The countdown appears at the top left. **R** still works. |
| **K** | Browse recent mistakes in read-only mode |
| **U** | View session stats and today’s goal |
| **Space** | Flip between the question and answer (use **Enter** when typing) |
| **Mouse wheel**, **Page Up** or **Page Down** | Scroll long cards |
| **1** / **2** / **3** / **4** | Grade the answer **Again** / **Hard** / **Good** / **Easy** |
| **Esc** | Close the card without grading it |

Each review opens one card. A group counts **3 distinct cards** by default, adjustable from 1 to 20. Both manual and automatic reviews count once the grade is saved. Leaving the world resets the group counter and keeps saved grades.

## Session stats and daily goal (0.7.0)

Press **U** (rebindable) to see stats for the current connection and today’s goal. The panel keeps the game running and closes if you take damage.

For successfully saved grades, the panel shows counts for **Again**, **Hard**, **Good** and **Easy**, plus total and average time from opening a card to submitting its grade. Leaving the world resets these session stats.

The top-level setting `dailyGoal = 10` sets a target of 10 successful grades per day. Choose 0–1000. Set it to `0` to disable the goal and stop recording daily progress. AnkiCraft uses your computer’s local date and shares `config/ankicraft/daily-goal.json` across card sources and worlds. You get one notification per day when you reach the goal. Reviewing mistakes with **K** counts toward neither session stats nor the goal.

## Study modes and recent mistakes (0.6.0)

Set `studyMode` in `config/ankicraft-client.toml`.

| Setting | How to review |
| --- | --- |
| `studyMode = "CLASSIC"` (default) | Press **Space** to flip the card. |
| `studyMode = "TYPING"` | The answer box gets focus automatically. Type your answer and press **Enter** to flip. Leave it blank to skip the comparison. You still grade yourself. |
| `studyMode = "GUIDED"` | Press **H** for up to three hints. At least one character stays hidden. Single-character answers have no hints. |

Typing ignores case, normalizes whitespace and uses Unicode NFC. For offline cloze cards, type only the answers hidden on this card. Enter each distinct answer once, in order of appearance, separated by spaces.

Press **K** (rebindable) to browse up to 32 distinct cards most recently graded **Again** or **Hard** this session. Only saved grades count. **Good** or **Easy** removes a card. Switching card sources or leaving the world clears the list.

This separate, read-only view always uses the classic layout. Press **←** / **→** to switch cards and **Space** to flip. You cannot grade cards or earn rewards here.

## Choose a card source

Open **Mods → AnkiCraft → Config → Reviews and events** to change the review mode. You can also edit `config/ankicraft-client.toml` with the game closed. All paths are relative to your Minecraft instance.

### Offline cards (default)

Replace the samples in `config/ankicraft/cards.tsv` with your own UTF-8 text. Use one card per line with a **Tab** between the front and back.

```tsv
apple	苹果
ありがとう	Thank you
```

AnkiCraft rereads the file on the next request and stores progress separately from Anki in `config/ankicraft/progress.json`. For an Anki deck, export plain text with tabs and HTML disabled. The mod displays text only and cannot open `.apkg` files directly.

### Offline decks, two-way cards and cloze (0.5.0)

In the [client TOML](examples/ankicraft-client.toml), leave `offlineDeck = ""` to keep using the original files. Set `offlineDeck = "日语-A1"` and press **R** to create `config/ankicraft/decks/日语-a1/cards.tsv` with its own `progress.json` alongside it. Names accept 1–32 Unicode letters, digits, combining marks, underscores or hyphens. AnkiCraft normalizes names to NFC and lowercase.

Set `reverseCards = true` to practice ordinary cards in both directions with separate schedules. The default is `false`. **Cloze cards never reverse.** Put the following in the first TSV column. The second column can hold an optional note.

```tsv
{{c1::Paris::city}} is in {{c2::France}}.
```

This makes two cards, one per number. Reuse a number to hide several answers together. Reveal the sentence with **Space** or **Enter** while typing. Both settings apply only to `OFFLINE`.

### AnkiConnect

**Grades are written to your Anki collection.** Try a test deck first.

1. Start desktop Anki with the AnkiConnect add-on. It must accept local API v6 requests without an API key.
2. Choose **AnkiConnect** as the review mode. The mod connects only to `127.0.0.1` on port `8765` by default. Match the port to your add-on settings.
3. Enter a deck name or leave it blank for all decks. Keep Anki running while reviewing.
4. Optionally set the top-level `tag` to one exact tag without whitespace. The default `tag = ""` disables tag filtering. With `deck = "Japanese"` and `tag = "N5"`, only cards in that deck tagged `N5` qualify. A child tag such as `N5::verbs` alone does not qualify.

AnkiCraft searches for due cards before new ones. The order can differ from Anki’s daily queue. If a save is unconfirmed, check Anki before grading again. See [Card files and AnkiConnect](docs/cards.md) for details.

## Automatic reviews and multiplayer

In **Reviews and events**, 10 of 28 events are enabled by default. Choose **Off** or assign each event a risk level. Events at the same level share one adjustable chance. The defaults are **30%** for low risk, **15%** for medium risk and **5%** for high risk. The default cooldown is **180 seconds**. For manual reviews only, set all three chances to **0%**. See [Events and settings](docs/events.md).

Automatic cards require an active game window, no other screen open and a player on the ground. Taking damage closes the review screen.

- **Private singleplayer** pauses during reviews by default. Completing a group awards a random named vanilla item. You can turn off pausing and rewards independently.
- **Multiplayer and worlds open to LAN** keep running during reviews and give no rewards. Automatic cards can still appear. AnkiCraft sends no card content or grades to the Minecraft server.

## Developer quick start

Set `JAVA_HOME` to a JDK 21 installation. From the repository root, run the Gradle Wrapper. The development client includes Kotlin for Forge.

| Task | Windows PowerShell | macOS / Linux |
| --- | --- | --- |
| Launch the client | `.\gradlew.bat runClient` | `./gradlew runClient` |
| Test and build | `.\gradlew.bat build` | `./gradlew build` |

The client uses `run/` as its instance directory. Build outputs go to `build/libs/`. See the [Development guide](docs/development.md) for project setup and other tasks.

## License

AnkiCraft is available under the [MIT License](LICENSE). See [third-party notices](THIRD_PARTY.md) for the Gradle Wrapper and separate runtime dependencies.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
