package com.rocky.breaktimer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The lockout screen. It has no buttons, so clicks do nothing, and Esc is disabled.
 *
 * Java note: "extends Screen" means BreakScreen is a subclass of Minecraft's Screen,
 * like "class BreakScreen(Screen):" in Python. "@Override" marks a method that
 * replaces one from the parent class; the compiler complains if the name is wrong.
 */
public class BreakScreen extends Screen {
    private static final int WHITE = 0xFFFFFF;
    private static final int LIGHT_GRAY = 0xCCCCCC;

    public BreakScreen() {
        super(Component.literal("Break time"));
    }

    /** true = single player freezes the world while this screen is open. */
    @Override
    public boolean isPauseScreen() {
        return true;
    }

    /** false = Esc does nothing. */
    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Draws the dimmed/blurred background (and any widgets, of which we have none).
        super.render(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        graphics.drawCenteredString(this.font, "Break time!", centerX, centerY - 60, WHITE);

        // Big countdown: scale the drawing up 4x. pushPose/popPose save and restore
        // the drawing transform so the scaling doesn't leak into anything else.
        String timeLeft = BreakTimerState.formatSeconds(BreakTimerState.getBreakSecondsRemaining());
        float scale = 4.0f;
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0f);
        // After scaling, coordinates are multiplied by 4, so divide our position by 4.
        // drawCenteredString always adds a drop shadow, which looks smeared at 4x,
        // so we center it ourselves and use drawString with shadow = false.
        int textX = (int) (centerX / scale) - this.font.width(timeLeft) / 2;
        int textY = (int) ((centerY - 30) / scale);
        graphics.drawString(this.font, timeLeft, textX, textY, WHITE, false);
        graphics.pose().popPose();

        graphics.drawCenteredString(this.font, "Get up and move: stretch, walk around, drink some water.",
                centerX, centerY + 20, LIGHT_GRAY);
        graphics.drawCenteredString(this.font, "The game will pause when the break ends.",
                centerX, centerY + 34, LIGHT_GRAY);
    }
}
