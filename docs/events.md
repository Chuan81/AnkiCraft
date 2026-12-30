# Reviews and events
[Home](../README.md) · [简体中文](events.zh-CN.md) · [Cards](cards.md) · [Development](development.md)

AnkiCraft 0.7.0 (local build) watches the local player. **10 of 28 events are enabled by default.** Each review shows one card. Press **R** for a manual review, **Space** to reveal the answer, **1–4** to grade it or **Esc** to skip. Rebind R, J, K and U under Options → Controls → Key Binds → AnkiCraft.

## Where to configure

Open **Mods → AnkiCraft → Config → Reviews and events**, or close the game and edit `config/ankicraft-client.toml` in your instance folder. See the [example file](../examples/ankicraft-client.toml). Keep all top-level keys **above the first section header**. Edit existing entries in place to avoid duplicate keys or headers.

## Top-level settings

| Key | Default | Values and behavior |
|---|---|---|
| `mode` | `"OFFLINE"` | `"OFFLINE"` reads the selected local TSV. `"ANKI_CONNECT"` uses desktop Anki and **writes real grades**. |
| `offlineDeck` | `""` | Offline only. Empty uses `config/ankicraft/cards.tsv` and its original progress. |
| `reverseCards` | `false` | Offline only. Set to `true` to add reverse cards for ordinary rows with different sides. Cloze cards never reverse. |
| `deck` | `""` | AnkiConnect deck name. Empty includes all decks. |
| `tag` | `""` | AnkiConnect only. Leave empty for all tags or enter one exact tag without whitespace. Both `deck` and `tag` apply. Child tags alone do not match. |
| `port` | `8765` | AnkiConnect port on `127.0.0.1` only, 1–65535. |
| `studyMode` | `"CLASSIC"` | Classic cards, typed answers (`"TYPING"`) or progressive hints (`"GUIDED"`). |
| `groupSize` | `3` | 1–20 distinct cards graded per group. |
| `dailyGoal` | `10` | Target of 0–1000 successful grades per day. Zero disables the goal and daily tracking. |
| `pauseSingleplayer` | `true` | `true` or `false`. Pause a private singleplayer world while a card is open. |
| `rewards` | `true` | `true` or `false`. Give an item for completing a group in private singleplayer. |
| `cooldown` | `180` | 0–86400 seconds before another automatic request can start. |
| `quietMinutes` | `10` | Duration of quiet mode after pressing **J**, in real minutes (1–120). |
| `alertRadius` | `0` | Monster alert radius in blocks (0–32). Set to 0 to disable. Try 12 in survival. |
| `inviteOnly` | `false` | Enable **Gentle reminders** to show a 6-second HUD prompt. Press the review key (default **R**) to fetch a card. Ignoring it leaves gameplay uninterrupted. |
| `lowChance` | `30` | 0–100% for all `LOW` events. |
| `mediumChance` | `15` | 0–100% for all `MEDIUM` events. |
| `highChance` | `5` | 0–100% for all `HIGH` events. |

### Session stats and daily goal (0.7.0)

Press **U** (rebindable) to see stats for the current connection and today’s goal. The panel keeps the game running and closes if you take damage.

For successfully saved grades, the panel shows counts for **Again**, **Hard**, **Good** and **Easy**, plus total and average time from opening a card to submitting its grade. Leaving the world resets these session stats.

The top-level setting `dailyGoal = 10` sets a target of 10 successful grades per day. Choose 0–1000. Set it to `0` to disable the goal and stop recording daily progress. AnkiCraft uses your computer’s local date and shares `config/ankicraft/daily-goal.json` across card sources and worlds. You get one notification per day when you reach the goal. Reviewing mistakes with **K** counts toward neither session stats nor the goal.

### Study modes and recent mistakes in 0.6.0

The top-level setting `studyMode = "CLASSIC"` is the default. Press **Space** to flip. To change how you review, set `studyMode` to one of the following values.

- `"TYPING"` focuses the answer box automatically. Press **Enter** to flip. Empty or whitespace-only input skips the comparison. You choose the grade yourself.
- `"GUIDED"` gives up to three hints with **H**. At least one character stays hidden, so single-character answers have no hints.

Typed answers are compared after normalizing whitespace and applying Unicode NFC. Case is ignored. For offline cloze cards, only the currently hidden answers count. Enter distinct answers in order of first appearance, separated by spaces. For example, if the hidden answers are `red`, `blue` and `red`, type `red blue`.

Press **K** to browse recent mistakes. Rebind it under Options → Controls → Key Binds → AnkiCraft. The list keeps up to 32 distinct cards most recently graded **Again** or **Hard** this session. **Good** or **Easy** removes a card. The list changes only when a grade is saved successfully and clears when you switch card sources or leave the world.

Regardless of `studyMode`, this separate, read-only view uses the classic layout. Press **←** / **→** to switch cards and **Space** to flip. Grading and rewards are disabled here.

### Offline settings in 0.5.0

A deck name accepts 1–32 Unicode letters, digits, combining marks, underscores (`_`) or hyphens (`-`). Names are normalized to NFC and lowercase. For example, `offlineDeck = "日语-A1"` stores `cards.tsv` and `progress.json` in `config/ankicraft/decks/日语-a1/`. Paths and reserved Windows device names are invalid. An invalid name does not select the original deck.

Each direction has its own schedule and counts separately toward a group. Turning off `reverseCards` retains reverse progress. For cloze, use `{{c1::answer}}` or `{{c1::answer::hint}}` in the first column. Each distinct number has its own schedule. Repeated numbers hide together. Neither offline setting affects AnkiConnect.

## All 28 events

Set each event to `"OFF"` (disabled), `"LOW"`, `"MEDIUM"` or `"HIGH"`. Risk selects a shared probability. **Higher risk means fewer interruptions with the defaults.** Changing a percentage affects every event in that tier. Use the exact key in its listed TOML section. Only `wakeUp` and `levelUp` differ from their internal IDs.

### Main page (top level)

| Key | Default | Trigger |
|---|---|---|
| `wakeUp` | `"LOW"` | Wake from sleep. The internal ID is `wake_up`. |
| `eat` | `"MEDIUM"` | Finish using an item with the eating animation. |
| `levelUp` | `"HIGH"` | Experience level rises, even by several levels at once (`level_up`). |

### Exploration and travel `[exploration]`

| Key | Default | Trigger |
|---|---|---|
| `biome_change` | `"HIGH"` | Stay in a different biome for 100 player ticks (about 5 seconds). Crossing another boundary restarts the wait. The initial biome sets the baseline. |
| `walk_distance` | `"OFF"` | Every 500 horizontal blocks walked or sprinted with movement input on the ground. Teleports and steps over 1 block per tick are excluded. |
| `dismount` | `"MEDIUM"` | Stop riding a mount or vehicle, including boats and minecarts. |
| `land` | `"OFF"` | Land on the ground after falling at least 3 blocks. Riding, flight, gliding, water and lava are excluded. |
| `stop_swimming` | `"OFF"` | Leave the swimming state, even if still in water. |
| `stop_gliding` | `"OFF"` | End elytra flight. The prompt may wait for landing. |
| `dimension_change` | `"OFF"` | Change dimensions, including a respawn in another dimension. |
| `respawn` | `"OFF"` | Respawn after death in the same dimension. |

### Everyday interactions `[interaction]`

These events require a direct return to gameplay with the menu closed. Switching to another screen does not count. You do not need to complete an action in the menu.

| Key | Default | Trigger |
|---|---|---|
| `close_inventory` | `"OFF"` | Close the survival or creative inventory. |
| `close_container` | `"OFF"` | Close a chest, barrel, shulker box, hopper, dispenser, dropper or mount inventory. |
| `close_crafting` | `"OFF"` | Close a crafting table. The inventory crafting grid counts under `close_inventory`. |
| `close_furnace` | `"OFF"` | Close a furnace, smoker or blast furnace. |
| `close_trade` | `"MEDIUM"` | Close a trading screen, even without a purchase. |
| `close_enchant` | `"LOW"` | Close an enchanting table. |
| `close_anvil` | `"LOW"` | Close an anvil. |
| `close_book` | `"LOW"` | Close a book reader or editor. |

### Survival `[survival]`

| Key | Default | Trigger |
|---|---|---|
| `combat_end` | `"HIGH"` | Go 200 player ticks (about 10 seconds) after the last detected hit or health loss. Environmental damage counts. Another hit restarts the timer. |
| `recover_health` | `"OFF"` | Health rises from below maximum to full. |
| `effect_end` | `"OFF"` | One or more status effect types disappear, including removal by milk. Refreshing an effect does not count. |
| `tool_break` | `"OFF"` | An item breaks in the main hand. Offhand and armor breaks are excluded. |
| `full_hunger` | `"OFF"` | The food bar goes from below full to full. |
| `drink` | `"OFF"` | Finish using an item with the drinking animation. |

### Gathering `[gathering]`

| Key | Default | Trigger |
|---|---|---|
| `mine_blocks` | `"OFF"` | Every 16 successful client-side block breaks. Drops are irrelevant. |
| `pickup` | `"OFF"` | Pick up a dropped item. Experience orbs do not count. |
| `fish` | `"OFF"` | Use a fishing rod with the hook already out to reel in. No catch is required. |

## When a card can appear

**Quiet mode takes priority.** Press **J** to dismiss any reminder and discard outstanding automatic results. While quiet, automatic events are dropped before monster checks. The timer appears at the top left. Press **J** again to resume early or leave the world to reset it. Manual **R** reviews still use the basic safety checks. A reminder alone never reads a card or contacts Anki.

1. **Detect a change.** Initial travel and health readings establish a baseline. Dismounting, landing, ending a swim and ending a glide each have a separate 10-player-tick filter. Changing dimensions or respawning rebuilds tracking, including walking and mining counters.
2. **Merge repeats.** After a signal, the same event is ignored for 100 client tracking ticks (about 5 seconds), even with `cooldown = 0`. Repeats do not extend the window. Different events are tracked separately.
3. **Wait briefly for safe conditions.** A signal can wait up to 80 tracking ticks (about 4 seconds) for the checks below, then expires. For example, a glide ending high above the ground may never produce a card. Tracking advances while the local player is alive and outside the world loading screen.
4. **Try once.** Once safe, the event gets one chance. A failed roll, active cooldown or busy card reader or writer discards the attempt. Simultaneous events cannot start multiple reads. The 80-tick window does not wait out cooldowns.
5. **Start the shared cooldown.** The timer starts when a reminder appears or a normal read starts, even if no card is available. Pressing **R** during the countdown accepts the reminder without restarting the timer. After expiry **R** works as usual. Reminders require a visible HUD and a bound review key. Leaving the world clears the reminder, pending signals and cooldown.

### Safety and manual reviews

- **Both modes** require an active game window, no open screen or overlay, and a living, awake player outside spectator mode and the hurt animation. AnkiCraft checks again after fetching, discarding results if the player or card source settings changed. Taking a hit closes an open card without submitting a grade.
- **Automatic reviews** also require standing on the ground, not on fire, with your head above water, off vehicles and mounts, and outside elytra flight.
- **Monster alert** uses the same 80-tick window. Outside Creative, nearby enemies with a clear line of sight (even behind you) delay the attempt. Neutral mobs such as endermen need a visible aggression signal. The client can miss threats. If danger appears during a read, the result is discarded and the cooldown still applies.
- **R** bypasses probability, cooldown and the extra automatic checks. It cannot interrupt a read or save. Use it in a safe spot. If there are no eligible cards, manual review shows a message and automatic review stays silent.

### Groups, pause and rewards

Manual and automatic reviews share a group. Only successfully saved grades on distinct card IDs count. Skips, failed saves and repeat grades on the same card add nothing. Leaving the world resets the group. Changing the source settings or group size starts a fresh group when the next card opens. Saved grades remain.

**Private singleplayer** can pause during review and award one randomly selected vanilla item with a custom name per completed group (wheat seeds, feather, stick or paper). The two switches are independent. The integrated server checks again that the world is private and the same owner is alive, connected and alone.

**Multiplayer and worlds open to LAN** can still show cards. They never pause or give rewards, even if both switches are enabled. The server needs no AnkiCraft installation and receives no cards or grades.

## Settings to try

### Manual only on a busy server

Set all three percentages to zero at the top level. This preserves event assignments so you can restore them by changing just three numbers. Press **R** when ready.

```toml
lowChance = 0
mediumChance = 0
highChance = 0
```

### Only after crafting or trading

Starting from the defaults, apply the edits below. This disables the other nine active events and gives each eligible close a 50% chance with a shared five-minute cooldown. If you already customized events, turn off any other enabled ones too.

```toml
cooldown = 300
lowChance = 50
wakeUp = "OFF"
eat = "OFF"
levelUp = "OFF"

[exploration]
biome_change = "OFF"
dismount = "OFF"

[interaction]
close_crafting = "LOW"
close_trade = "LOW"
close_enchant = "OFF"
close_anvil = "OFF"
close_book = "OFF"

[survival]
combat_end = "OFF"
```

### Test one event in singleplayer

For a quick check, set `wakeUp = "LOW"`, `lowChance = 100` and `cooldown = 0`. Set other events to `"OFF"` to isolate the test. Sleep, wake up and stay on the ground with menus closed. If nothing appears, press **R** to check card availability. Restore your preferred probability and cooldown afterwards.
