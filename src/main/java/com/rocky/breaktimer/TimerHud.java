package com.rocky.breaktimer;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The small countdown in a screen corner.
 *
 * The in-game HUD is drawn as a stack of "layers" (hotbar, health, chat, ...).
 * We add one more layer on top of all of them.
 */
public class TimerHud {
    private static final int MARGIN = 4;
    private static final int WHITE = 0xFFFFFF;
    private static final int RED = 0xFF5555;

    /** Startup event: registers our layer. Called once by NeoForge. */
    public static void registerLayer(RegisterGuiLayersEvent event) {
        // Every layer needs a unique id, written as "modid:name".
        // TimerHud::render passes our render method as the function that draws the layer.
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(BreakTimerMod.MODID, "countdown"),
                TimerHud::render);
    }

    /** Draws the countdown. Called every frame while in a world. */
    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();

        if (!Config.ENABLED.get()
                || BreakTimerState.getState() != BreakTimerState.State.PLAYING
                || !BreakTimerState.isInSingleplayerWorld(mc)) {
            return;
        }

        // Round up so the last second shows 0:01, not 0:00.
        long ticks = Math.max(0, BreakTimerState.getPlayTicksRemaining());
        long secondsLeft = (ticks + BreakTimerState.TICKS_PER_SECOND - 1) / BreakTimerState.TICKS_PER_SECOND;

        boolean inWarning = secondsLeft <= Config.WARNING_SECONDS.get();
        if (Config.COUNTDOWN_MODE.get() == Config.CountdownMode.WARNING_ONLY && !inWarning) {
            return;
        }

        String text = "Break in " + BreakTimerState.formatSeconds(secondsLeft);
        int color = inWarning ? RED : WHITE; // "a ? b : c" is Python's "b if a else c"

        int textWidth = mc.font.width(text);
        int textHeight = mc.font.lineHeight;
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();

        // Pick x/y for the configured corner. "switch" with "->" is like Python's match/case.
        int x = switch (Config.HUD_CORNER.get()) {
            case TOP_LEFT, BOTTOM_LEFT -> MARGIN;
            case TOP_RIGHT, BOTTOM_RIGHT -> screenWidth - textWidth - MARGIN;
        };
        int y = switch (Config.HUD_CORNER.get()) {
            case TOP_LEFT, TOP_RIGHT -> MARGIN;
            case BOTTOM_LEFT, BOTTOM_RIGHT -> screenHeight - textHeight - MARGIN;
        };

        // true = draw with a drop shadow so it's readable on any background.
        graphics.drawString(mc.font, text, x, y, color, true);
    }
}
