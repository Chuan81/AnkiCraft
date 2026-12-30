# Developing AnkiCraft

[README](../README.md) · [Cards](cards.md) · [Events](events.md) · [简体中文](development.zh-CN.md)

## Build and run

Install **JDK 21**, set `JAVA_HOME` to its root directory and open a terminal in the directory containing [settings.gradle](../settings.gradle). Use the checked-in [Gradle 9.2.1 wrapper](../gradle/wrapper/gradle-wrapper.properties). Check the JVM with `.\gradlew.bat --version` on Windows or `./gradlew --version` on macOS/Linux.

[build.gradle](../build.gradle) targets Minecraft Java 1.21.1 with NeoForge 21.1.269, ModDevGradle 2.0.152, Kotlin 2.5.0 and KotlinForForge NeoForge 5.14.0. Gradle supplies KotlinForForge for development runs. Install a compatible KotlinForForge 5.x separately in a regular NeoForge instance.

| Task | Windows (PowerShell) | macOS / Linux |
| --- | --- | --- |
| Run JUnit tests | `.\dev.cmd test` | `./gradlew test` |
| Build and test | `.\dev.cmd build` | `./gradlew build` |
| Launch the client | `.\dev.cmd runClient` | `./gradlew runClient` |
| Launch the server without a GUI | `.\dev.cmd runServer` | `./gradlew runServer` |

The first run downloads dependencies and game assets. If interrupted, rerun the same task. Review the Minecraft EULA before accepting it on the first server run.

A local build of 0.7.0 produces `build/libs/AnkiCraft-0.7.0.jar`. Check the project version in `build.gradle` first. It determines both the JAR name and the version in [mod metadata](../src/main/resources/META-INF/neoforge.mods.toml).

## OpenIDEA and proxies

Open the repository root in OpenIDEA. On Windows press **Alt+Shift+F10** and select a [run configuration](../.openidea/run.toml). **AnkiCraft Client (1.21.1)**, **AnkiCraft Build** and **AnkiCraft Server** invoke the Windows commands above. On a new machine select your local JDK and language server. Keep machine-specific paths in `.openidea/settings.toml`.

If dependency downloads fail, check which process is making the request.

- **Windows terminal and run configurations.** [dev.cmd](../dev.cmd) calls [dev.ps1](../dev.ps1), which prefers `.tools/jdk-21.0.13.1+2` when it contains `bin/javac.exe`. It reads an enabled Windows proxy in `host:port` or `http://host:port` form and sets HTTP and HTTPS properties through `JAVA_TOOL_OPTIONS` for that invocation. Use `.\gradlew.bat test` to bypass this script.
- **OpenIDEA.** Check **Settings → Appearance & Behavior → System Settings → HTTP Proxy**.
- **Kotlin language server.** Its Gradle Tooling API uses a separate daemon. Set `ANKICRAFT_IDE_PROXY` in the language server environment in `.openidea/settings.toml` to a URI with a scheme, host and explicit port, such as `http://127.0.0.1:7890`. [settings.gradle](../settings.gradle) reads it for both HTTP and HTTPS. Update it when the proxy port changes, or unset it for a direct connection.

[AnkiConnectSource](../src/main/kotlin/io/github/chuan81/ankicraft/review/AnkiConnectSource.kt) explicitly bypasses proxies for local AnkiConnect requests.

## Test a change

The [JUnit 5 tests](../src/test/kotlin/io/github/chuan81/ankicraft/review) cover the activity buffer, request gate, review groups and both card sources. The AnkiConnect tests use a loopback HTTP server on a temporary port. They require no running Anki instance.

To run one suite, use `.\dev.cmd test --tests "*ActivityBufferTest"` or `./gradlew test --tests "*ActivityBufferTest"`. Open `build/reports/tests/test/index.html` for results.

For a client smoke test, launch `runClient`, enter a world in `OFFLINE` mode and press **R**. The first read creates `run/config/ankicraft/cards.tsv` if missing. Flip with **Space**, grade with **1–4** and check `progress.json` beside the TSV. Pressing **Esc** should skip without grading. The client config is `run/config/ankicraft-client.toml`. Use a test deck for live AnkiConnect checks because grades change real cards.

### Check stats, daily goals and tag filtering in 0.7.0

1. Change the top-level `dailyGoal` from 10 to 2. Open two cards and submit Again after about 2 seconds and Good after about 4 seconds, respectively. After both saves succeed, press **U**. Expect one of each grade, about 6 seconds total and a 3-second average. Skips, failed saves and **K** practice should add no grades or time.
2. Rebind **U** and open the panel with the new key. Check that singleplayer keeps running and taking damage closes the panel. Leave the world and join another one. Session stats should reset.
3. Switch card sources and check that today’s progress persists in `run/config/ankicraft/daily-goal.json`. Further grades should not repeat the goal notification. On the next local date, the count should start fresh and reaching the goal should notify again. Set the goal to 0 and verify that grading leaves daily progress untouched with the goal disabled. Also check the upper limit of 1000.
4. In an AnkiConnect test deck, prepare cards tagged only `N5` and others tagged only `N5::verbs`. Add an `N5` card to another deck. Set the top-level `deck` to the test deck and `tag = "N5"`. For both due and new cards, only the first set should qualify. Restore the default `tag = ""` and verify that only the deck filter remains.

### Check study modes and practice

1. Use a temporary offline deck. Set `studyMode = "TYPING"`, open a card and type a digit and a space. Check that only Enter reveals the answer and that you still choose the grade. Grade it Again.
2. Choose `GUIDED` and use **H** on a second card with a long answer. Check the three-hint limit, then flip and grade it Hard. Single-character answers should offer no hint.
3. After saving, press **K**, browse both cards with the arrow keys, flip and try a rating key. Verify that the screen remains open, the progress file is unchanged and no reward is issued. Leave the world and verify that the list clears.

### Check the offline deck features

1. Start with the [example settings](../examples/ankicraft-client.toml). Confirm that `offlineDeck = ""` and `reverseCards = false` preserve the original files and forward progress.
2. Set `offlineDeck = "法语-CAFÉ"` and press **R**. Check `run/config/ankicraft/decks/法语-café/` for `cards.tsv` and, after grading, `progress.json`. Retry with a decomposed accent (`e` + U+0301). NFC normalization and lowercase conversion should select the same deck. Test 1 and 32 characters using Unicode letters, digits, combining marks, `_` and `-`. Reject 33 characters and path separators without writing to the original deck.
3. In a fresh deck, enable `reverseCards` and try a two-column translation plus a row containing only `{{c1::Paris::city}} is in {{c2::France}}.`. Expect two independently scheduled directions for the translation and two cloze cards with **no reverse copies**. Disable the switch and verify that both cloze groups remain available when due. Re-enable it to check that reverse progress survives.

## How a review reaches the screen

1. [AnkiCraft.kt](../src/main/kotlin/io/github/chuan81/ankicraft/AnkiCraft.kt) registers [ReviewClient](../src/main/kotlin/io/github/chuan81/ankicraft/client/ReviewClient.kt) only on the client. It sets up the config, key binding and event callbacks.
2. [ReviewEvents](../src/main/kotlin/io/github/chuan81/ankicraft/client/ReviewEvents.kt) tracks the local player, calls the travel, action and encounter detectors and collects NeoForge and [mixin signals](../src/main/kotlin/io/github/chuan81/ankicraft/client/mixin/Activities.kt). [ActivityBuffer](../src/main/kotlin/io/github/chuan81/ankicraft/review/ActivityBuffer.kt) coalesces the same ID for 100 ticks and waits up to 80 ticks for safe conditions.
3. [ReviewConfig](../src/main/kotlin/io/github/chuan81/ankicraft/client/ReviewConfig.kt) maps an ID to a risk tier and probability. [ReviewGate](../src/main/kotlin/io/github/chuan81/ankicraft/review/ReviewGate.kt) checks probability, cooldown and outstanding reads. **R** bypasses probability and cooldown. Logout invalidates pending reads.
4. A single worker runs [ReviewSource](../src/main/kotlin/io/github/chuan81/ankicraft/review/ReviewSource.kt) reads and grades. The client rechecks the player, settings and readiness before showing [ReviewScreen](../src/main/kotlin/io/github/chuan81/ankicraft/client/ReviewScreen.kt). The source that supplied the card saves its grade. Only successful grades count toward [ReviewGroup](../src/main/kotlin/io/github/chuan81/ankicraft/review/ReviewGroup.kt), once per card ID per group.

## Add an event

For example, to prompt after closing a brewing stand, use `close_brewing` consistently. This is an example extension.

1. In [ActionEvents.tick](../src/main/kotlin/io/github/chuan81/ankicraft/client/ActionEvents.kt), import `net.minecraft.client.gui.screens.inventory.BrewingStandScreen` and add `is BrewingStandScreen -> "close_brewing"` to the screen mapping before `else`. The existing transition check emits only on a direct return to gameplay. For other events, follow `TravelEvents` or `EncounterEvents` for state changes, or call `ReviewEvents.signal(id)` from a local-player callback. Keep per-player state in `Tracking`. Route signals through the buffer so safety checks and cooldowns apply.
2. In `ReviewConfig.risks`, add `register("close_brewing", Risk.OFF)` between `builder.push("interaction")` and its matching `builder.pop()`. New IDs double as TOML keys. Unknown IDs have zero chance.
3. Add `ankicraft.configuration.close_brewing` and `ankicraft.configuration.close_brewing.tooltip` in [en_us.json](../src/main/resources/assets/ankicraft/lang/en_us.json) and [zh_cn.json](../src/main/resources/assets/ankicraft/lang/zh_cn.json). Update [Events](events.md) and [its Chinese edition](events.zh-CN.md).
4. Run the tests. In the development client, leave an eligible offline card, enable only this event, set its tier to 100% and cooldown to zero. Stand safely on the ground. Opening the screen should do nothing. Closing it should prompt once. Skip with **Esc**, then try again after at least 100 client ticks. Verify that switching screens, loading a world and disabling the event produce no prompt.
