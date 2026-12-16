package com.rocky.breaktimer;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * All the settings, saved in config/breaktimer-client.toml.
 *
 * How it works: we describe each setting with a "builder", then build() turns the
 * description into a spec that NeoForge uses to read, validate and write the file.
 * Each value object (PLAY_MINUTES etc.) can be read anytime with .get().
 *
 * The minute values are decimals so you can test quickly:
 * playMinutes = 0.5 means 30 seconds of play.
 */
public class Config {
    /** Which corner the countdown shows in. A Java enum is like Python's enum.Enum. */
    public enum HudCorner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    /** FULL = always show the countdown. WARNING_ONLY = only in the last warningSeconds. */
    public enum CountdownMode { FULL, WARNING_ONLY }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Master switch. false = the mod does nothing.")
            .define("enabled", true);

    public static final ModConfigSpec.DoubleValue PLAY_MINUTES = BUILDER
            .comment("Minutes of play before a break. Decimals allowed (0.5 = 30 seconds) for testing.")
            .defineInRange("playMinutes", 30.0, 0.05, 1440.0);

    public static final ModConfigSpec.DoubleValue BREAK_MINUTES = BUILDER
            .comment("Length of the break in minutes. Decimals allowed (0.5 = 30 seconds) for testing.")
            .defineInRange("breakMinutes", 5.0, 0.05, 1440.0);

    public static final ModConfigSpec.EnumValue<CountdownMode> COUNTDOWN_MODE = BUILDER
            .comment("FULL: always show the play countdown. WARNING_ONLY: show it only near the end.")
            .defineEnum("countdownMode", CountdownMode.WARNING_ONLY);

    public static final ModConfigSpec.IntValue WARNING_SECONDS = BUILDER
            .comment("In WARNING_ONLY mode, the countdown appears when this many seconds are left.")
            .defineInRange("warningSeconds", 30, 1, 3600);

    public static final ModConfigSpec.EnumValue<HudCorner> HUD_CORNER = BUILDER
            .comment("Screen corner for the countdown.")
            .defineEnum("hudCorner", HudCorner.TOP_RIGHT);

    public static final String DEFAULT_MESSAGE = "Get up and move: stretch, walk around, drink some water.";

    // A list setting. In the in-game config screen this shows as a list with a "+"
    // button to add a message and a button on each row to remove it.
    // The arguments: default list, what a newly added row starts as, and a check
    // that each entry is text. "List<? extends String>" just means "a list of Strings".
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BREAK_MESSAGES = BUILDER
            .comment("Messages shown on the break screen. Each break uses the next one in the list.")
            .defineList("breakMessages", List.of(DEFAULT_MESSAGE), () -> "New message",
                    entry -> entry instanceof String);

    public static final ModConfigSpec.BooleanValue CHIME_ENABLED = BUILDER
            .comment("Play a chime at the warning time and when the break ends.")
            .define("chimeEnabled", true);

    // Package-private (no "public"): only BreakTimerMod needs it, to register the file.
    static final ModConfigSpec SPEC = BUILDER.build();
}
