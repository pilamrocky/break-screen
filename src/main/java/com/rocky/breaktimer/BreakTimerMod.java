package com.rocky.breaktimer;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Entry point of the mod. NeoForge finds this class through the @Mod annotation
 * and calls its constructor once while the game is starting up.
 *
 * Java note: an "annotation" (the @Something lines) is a label the loader reads,
 * a bit like a Python decorator, except it doesn't wrap the code. It's just metadata.
 *
 * dist = Dist.CLIENT means this class only loads on the game client, never on a
 * dedicated server. The whole mod is client side, so that's all we need.
 */
@Mod(value = BreakTimerMod.MODID, dist = Dist.CLIENT)
public class BreakTimerMod {
    // Must match mod_id in gradle.properties.
    // "static final" is Java's way of saying "constant that belongs to the class".
    public static final String MODID = "breaktimer";

    // Logger for messages in the game log (logs/latest.log). Like Python's logging module.
    public static final Logger LOGGER = LogUtils.getLogger();

    /**
     * NeoForge fills in these parameters for us when it creates the mod.
     *
     * There are two "event buses" (places that broadcast events to listeners):
     *  - modEventBus: startup events for this mod (register config, HUD layers, ...).
     *  - NeoForge.EVENT_BUS: events that happen while the game runs (ticks, joining a world, ...).
     */
    public BreakTimerMod(IEventBus modEventBus, ModContainer container) {
        // Register our config. CLIENT type -> file is config/breaktimer-client.toml
        container.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);

        // Adds a "Config" button for this mod in the Mods list, so settings can be
        // changed in game. NeoForge builds the screen from the config spec for us.
        // "ConfigurationScreen::new" is a method reference: it passes the constructor
        // itself as a function, like passing a class to a Python function that calls it.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        // Startup event: add our corner countdown to the HUD.
        modEventBus.addListener(TimerHud::registerLayer);

        // Runtime events: tick handler and world join.
        NeoForge.EVENT_BUS.addListener(ClientEvents::onClientTick);
        NeoForge.EVENT_BUS.addListener(ClientEvents::onLoggingIn);

        LOGGER.info("Break Timer loaded");
    }
}
