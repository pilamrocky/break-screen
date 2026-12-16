# Break Timer Mod — Project Plan

A small, client-side NeoForge mod that forces a break from Minecraft. After a set amount of play time it locks the game behind a break screen that can't be closed for a set number of minutes. Personal use, single player only, not planned for public release.

## Target environment

- Minecraft **1.21.1**
- NeoForge **21.1.265** (match the player's pack, ATM10: To the Sky 2.5.0)
- Java **21** JDK to build
- Started from the NeoForge MDK template `NeoForgeMDKs/MDK-1.21.1-ModDevGradle`
- In `gradle.properties`, set `neo_version=21.1.265`
- Editor: **VS Code** (Extension Pack for Java and Gradle for Java). Do not suggest IntelliJ.
- The developer knows Python well and is new to Java and Minecraft modding. Keep the code simple and well commented, and explain any Java or NeoForge idioms that aren't obvious.
- Launcher for real testing: Prism Launcher. Put the built jar in the instance's mods folder.

## Behavior

### Play timer
- Counts down from the configured play time (default **30 min**).
- Counts **only while in a world and the game is not paused**.
  - Esc or pause menu open: timer frozen.
  - Inventory or a machine GUI open: those don't pause the game, so the timer keeps running. That's intended.
- **Resets to full each time a world is loaded.** Quitting and reloading takes longer than the break, so it isn't worth guarding against.
- **Single player only.** On a multiplayer server the mod does nothing, because the world can't be paused there.

### Countdown display (config option)
- **FULL**: a small timer in a screen corner shows the remaining play time the whole session.
- **WARNING_ONLY**: nothing shows until the last N seconds (default **30**). Then a countdown appears in the corner.
- No "safe spot" or combat detection. The visible timer is all the warning the player gets, and that's on purpose.

### Break (lockout)
- When the play timer hits 0, open a custom `BreakScreen`:
  - `isPauseScreen()` returns true, so single player freezes the world.
  - `shouldCloseOnEsc()` returns false, so Esc does nothing.
  - No buttons or widgets, so clicks do nothing.
  - Shows a large countdown of the break time remaining (default **5 min**), plus a short "get up and move" message.
- The break countdown runs on the **real clock** (`System.currentTimeMillis()` or `nanoTime`), **not** game ticks or the play timer. This is so the break's own pause can't freeze its countdown.
- **Guard:** every client tick during a break, if the current screen isn't `BreakScreen`, reopen it. This covers other mods or keybinds that might swap the screen.
- Accepted escape routes: Alt+F4 or killing the game, since restarting ATM10 takes longer than the break.

### Ending the break
- When the break countdown hits 0, **do not return to the world.** Replace `BreakScreen` with the normal vanilla pause menu (`new PauseScreen(true)`).
- Reset the play timer to full right then. The game is paused, so the timer doesn't start until the player clicks "Back to Game". That way a 15-minute break doesn't eat into the next session, and nothing can kill an unattended player.

## State machine

Use two states with an explicit field, `BreakState { PLAYING, ON_BREAK }`. That's the "is this a timer pause or a user pause" flag.

```
PLAYING:
  if not in a single-player world -> do nothing
  if game paused                  -> do nothing (timer frozen)
  else                            -> playRemaining -= tick delta
  if playRemaining <= 0           -> state = ON_BREAK, breakEndsAt = now + breakLength, open BreakScreen

ON_BREAK:
  if current screen != BreakScreen -> reopen BreakScreen
  if now >= breakEndsAt            -> state = PLAYING, playRemaining = full,
                                      setScreen(new PauseScreen(true))

On world join (logging in) -> state = PLAYING, playRemaining = full
```

Play time can be tracked by counting ticks (20 per second) or by real time measured only while not paused. Either works. Pick the simpler one and explain it.

## Config (NeoForge `ModConfigSpec`, type CLIENT)

| Key | Default | Notes |
|---|---|---|
| `playMinutes` | 30 | Play time before a break |
| `breakMinutes` | 5 | Lockout length |
| `countdownMode` | `WARNING_ONLY` | `FULL` or `WARNING_ONLY` |
| `warningSeconds` | 30 | When the countdown appears in WARNING_ONLY mode |
| `hudCorner` | `TOP_RIGHT` | Optional, nice to have |
| `enabled` | true | Master switch |

The config file lives at `config/<modid>-client.toml` in the instance.

For testing, the timer values should accept small numbers (for example decimals, or a debug option in seconds) so a full cycle can be tested in about a minute.

## Suggested code layout

```
src/main/java/<package>/
  BreakTimerMod.java      // @Mod entry point (client dist), registers config + events
  Config.java             // ModConfigSpec definitions
  BreakTimerState.java    // state machine + timing logic (no rendering)
  ClientEvents.java       // ClientTickEvent.Post, world-join event, HUD layer registration
  BreakScreen.java        // the lockout screen
  TimerHud.java           // corner countdown rendering
```

Useful NeoForge 1.21.1 hooks (check them against the MDK and NeoForge docs):
- `ClientTickEvent.Post`: per-tick logic
- `ClientPlayerNetworkEvent.LoggingIn`: reset the timer on world join
- `RegisterGuiLayersEvent`: HUD countdown overlay
- `Minecraft.getInstance()`: `.isPaused()`, `.hasSingleplayerServer()`, `.level`, `.player`, `.screen`, `.setScreen(...)`

## Build and test

1. `./gradlew runClient` (or `gradlew.bat runClient` on Windows) launches a dev Minecraft with the mod.
2. Test with tiny timers: 1 min play, 1 min break.
3. Test checklist:
   - Timer freezes on the Esc menu and keeps running in the inventory.
   - Timer resets when a world is reloaded.
   - HUD shows correctly in both countdown modes.
   - The break screen can't be closed with Esc or clicks.
   - The world is frozen during the break (mobs don't move).
   - The break ends on the pause menu, not in the world.
   - The play timer doesn't run until "Back to Game".
   - On multiplayer, the mod does nothing.
4. `./gradlew build` builds the jar into `build/libs/`. Copy it into the Prism instance's mods folder and test in the real pack.

## Later / maybe
- If a loophole shows up in real use, patch it then. Don't over-engineer up front.
- An optional sound or chime when the break ends.
- Rotating suggestions on the break screen (push-ups, stretch, water).
