package com.rocky.breaktimer;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Event handlers. BreakTimerMod hooks these up with NeoForge.EVENT_BUS.addListener(...).
 * NeoForge works out which event each method wants from its parameter type.
 */
public class ClientEvents {

    /** Fires at the end of every client tick, 20 times a second. */
    public static void onClientTick(ClientTickEvent.Post event) {
        BreakTimerState.tick(Minecraft.getInstance());
    }

    /** Fires when the player joins a world (single player or a server). */
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        BreakTimerState.resetForNewWorld();
    }
}
