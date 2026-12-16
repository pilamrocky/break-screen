package com.rocky.breaktimer;

import net.minecraft.client.Minecraft;
import java.util.List;

import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * The state machine and all the timing. No drawing happens here.
 *
 * Everything is "static", meaning it belongs to the class itself and there is only
 * one copy, like module-level variables in Python. That's fine because there is
 * only ever one player and one timer on a client.
 *
 * How play time is measured: by counting client ticks. The client ticks 20 times a
 * second, and we only subtract a tick when the game is not paused, so pausing
 * freezes the timer for free. That's simpler than measuring real time while unpaused.
 *
 * How break time is measured: by the real clock (System.currentTimeMillis()).
 * The break pauses the game, so it can't depend on game ticks or the play timer.
 */
public class BreakTimerState {
    public enum State { PLAYING, ON_BREAK }

    public static final int TICKS_PER_SECOND = 20;

    private static State state = State.PLAYING;
    private static long playTicksRemaining = 0;
    /** Real-clock time (milliseconds since 1970) when the current break ends. */
    private static long breakEndsAtMillis = 0;
    /** Has the warning chime played yet for this play session? */
    private static boolean warningChimed = false;
    /** Which break message to show next (an index into Config.BREAK_MESSAGES). */
    private static int nextMessageIndex = 0;
    /** The message picked for the current break. */
    private static String currentMessage = Config.DEFAULT_MESSAGE;

    // ---- Called by ClientEvents ----

    /** World join: fresh play timer, no break. */
    public static void resetForNewWorld() {
        state = State.PLAYING;
        resetPlayTimer();
    }

    /** Runs once per client tick (20 times a second), paused or not. */
    public static void tick(Minecraft mc) {
        // Master switch turned off (e.g. the config file was edited).
        if (!Config.ENABLED.get()) {
            if (state == State.ON_BREAK) {
                endBreak(mc);
            }
            return;
        }

        switch (state) {
            case PLAYING -> tickPlaying(mc);
            case ON_BREAK -> tickOnBreak(mc);
        }
    }

    // ---- The two states ----

    private static void tickPlaying(Minecraft mc) {
        if (!isInSingleplayerWorld(mc)) {
            return; // title screen, multiplayer server, etc.
        }
        if (mc.isPaused()) {
            return; // Esc menu or any other pausing screen: timer frozen
        }

        playTicksRemaining--;

        // Warning chime, once per session, when the countdown reaches warningSeconds.
        // This plays in both countdown modes, even when the HUD timer is always shown.
        long warningTicks = (long) Config.WARNING_SECONDS.get() * TICKS_PER_SECOND;
        if (!warningChimed && playTicksRemaining <= warningTicks) {
            warningChimed = true;
            playChime(1.0f);
        }

        if (playTicksRemaining <= 0) {
            startBreak(mc);
        }
    }

    private static void tickOnBreak(Minecraft mc) {
        // Left the world somehow (shouldn't happen, there are no buttons). Stand down.
        if (mc.level == null) {
            state = State.PLAYING;
            return;
        }

        if (System.currentTimeMillis() >= breakEndsAtMillis) {
            endBreak(mc);
            return;
        }

        // Guard: if anything replaced our screen (another mod, a keybind), put it back.
        // "instanceof" checks the object's type, like Python's isinstance().
        if (!(mc.screen instanceof BreakScreen)) {
            mc.setScreen(new BreakScreen());
        }
    }

    // ---- Transitions ----

    private static void startBreak(Minecraft mc) {
        state = State.ON_BREAK;
        long breakMillis = (long) (Config.BREAK_MINUTES.get() * 60_000);
        breakEndsAtMillis = System.currentTimeMillis() + breakMillis;
        currentMessage = pickNextMessage();
        mc.setScreen(new BreakScreen());
        BreakTimerMod.LOGGER.info("Break started for {} ms", breakMillis);
    }

    private static void endBreak(Minecraft mc) {
        state = State.PLAYING;
        // Reset now. The pause menu keeps the game paused, so this doesn't start
        // counting down until the player clicks "Back to Game".
        resetPlayTimer();
        playChime(1.5f); // a bit higher than the warning chime
        // true = the full pause menu with all its buttons.
        mc.setScreen(new PauseScreen(true));
        BreakTimerMod.LOGGER.info("Break over");
    }

    // ---- Helpers, also used by the HUD and the break screen ----

    public static State getState() {
        return state;
    }

    public static long getPlayTicksRemaining() {
        return playTicksRemaining;
    }

    /** Seconds left in the break, rounded up so it shows 0:01 rather than 0:00 at the end. */
    public static long getBreakSecondsRemaining() {
        long millisLeft = Math.max(0, breakEndsAtMillis - System.currentTimeMillis());
        return (millisLeft + 999) / 1000;
    }

    public static boolean isInSingleplayerWorld(Minecraft mc) {
        // hasSingleplayerServer() is true only when the world runs inside this game
        // (single player). On a multiplayer server it's false, so the mod does nothing.
        return mc.level != null && mc.player != null && mc.hasSingleplayerServer();
    }

    /** Formats seconds as m:ss, for example 125 -> "2:05". */
    public static String formatSeconds(long totalSeconds) {
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        // %d = whole number, %02d = whole number padded to 2 digits with zeros.
        return String.format("%d:%02d", minutes, seconds);
    }

    public static String getCurrentMessage() {
        return currentMessage;
    }

    /** Full play time again, and the warning chime can play again. */
    private static void resetPlayTimer() {
        playTicksRemaining = fullPlayTicks();
        warningChimed = false;
    }

    /** Returns the next message in the list, wrapping back to the first at the end. */
    private static String pickNextMessage() {
        List<? extends String> messages = Config.BREAK_MESSAGES.get();
        if (messages.isEmpty()) {
            return Config.DEFAULT_MESSAGE;
        }
        // % is the remainder, same as Python. It keeps the index inside the list
        // even if messages were removed since the last break.
        int index = nextMessageIndex % messages.size();
        nextMessageIndex = index + 1;
        return messages.get(index);
    }

    /**
     * Plays a bell. "forUI" sounds aren't placed in the world, and they play even
     * while the game is paused (like button clicks). Pitch 1.0 is normal.
     */
    private static void playChime(float pitch) {
        if (!Config.CHIME_ENABLED.get()) {
            return;
        }
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, pitch));
    }

    private static long fullPlayTicks() {
        // (long) converts the decimal to a whole number, like int() in Python.
        return (long) (Config.PLAY_MINUTES.get() * 60 * TICKS_PER_SECOND);
    }
}
