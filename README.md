# AnkiCraft

English · [简体中文](README.zh-CN.md)

Review flashcards while playing **Minecraft Java Edition 1.21.1**. Press **R** for one card or let activities like waking up trigger a review. Start with the included offline cards or connect to Anki on your computer.

[Download v0.3.0](https://github.com/Chuan81/AnkiCraft/releases/tag/v0.3.0) · [Card sources](docs/cards.md) · [28 events](docs/events.md) · [Development](docs/development.md)

## Install v0.3.0

1. Set up a Minecraft 1.21.1 instance with Java 21 and **NeoForge 21.1.269 or later in the 21.1 series**.
2. Put `AnkiCraft-0.3.0.jar` and [Kotlin for Forge](https://www.curseforge.com/minecraft/mc-mods/kotlin-for-forge/files/10656689) (NeoForge build, version 5.14.0 or later in the 5.x series) in that instance’s `mods/` folder.
3. Launch the NeoForge profile and check that **AnkiCraft** appears under **Mods**. Only the client needs the mod.

## Review your first card

Join a world, stand somewhere safe and press **R**. The first offline review creates three sample cards. You can rebind **R** under **Options → Controls → Key Binds → AnkiCraft**.

| Control | Action |
| --- | --- |
| **R** | Request one card, bypassing the automatic chance and cooldown |
| **K** | Practice this session’s **Again** and **Hard** cards locally |
| **Space** | Flip between the question and answer |
| **Mouse wheel**, **Page Up** or **Page Down** | Scroll long cards |
| **1** / **2** / **3** / **4** | Grade the answer **Again** / **Hard** / **Good** / **Easy** |
| **Esc** | Close the card without grading it |

Each review opens one card. A group counts **3 distinct cards** by default, adjustable from 1 to 20. Both manual and automatic reviews count once the grade is saved. Leaving the world resets the group counter and keeps saved grades.

### Practice difficult cards

Press **K** in the world to browse up to 32 cards, newest first. Use **← / →** to switch cards, **Space** to flip and **Esc** to close. Rebind K under **Controls → Key Binds → AnkiCraft**. Practice uses in-memory copies only. It never contacts Anki, submits grades, advances groups or grants rewards.

Only saved grades count. Grading the same card **Good** or **Easy** in a normal review removes it. Leaving the world or changing the mode, deck or port clears the list.

## Choose a card source

Open **Mods → AnkiCraft → Config → Reviews and events** to change the review mode. You can also edit `config/ankicraft-client.toml` with the game closed. All paths are relative to your Minecraft instance.

### Offline cards (default)

Replace the samples in `config/ankicraft/cards.tsv` with your own UTF-8 text. Use one card per line with a **Tab** between the front and back.

```tsv
apple	苹果
ありがとう	Thank you
```

AnkiCraft rereads the file on the next request and stores progress separately from Anki in `config/ankicraft/progress.json`. For an Anki deck, export plain text with tabs and HTML disabled. The mod displays text only and cannot open `.apkg` files directly.

### AnkiConnect

**Grades are written to your Anki collection.** Try a test deck first.

1. Start desktop Anki with the AnkiConnect add-on. It must accept local API v6 requests without an API key.
2. Choose **AnkiConnect** as the review mode. The mod connects only to `127.0.0.1` on port `8765` by default. Match the port to your add-on settings.
3. Enter a deck name or leave it blank for all decks. Keep Anki running while reviewing.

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
