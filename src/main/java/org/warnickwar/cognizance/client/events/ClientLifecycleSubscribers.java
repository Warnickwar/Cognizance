package org.warnickwar.cognizance.client.events;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.api.client.debug.render.details.SelectorDetail;
import org.warnickwar.cognizance.api.client.events.RegisterDebugDetailEvent;
import org.warnickwar.cognizance.api.client.events.RegisterDebugSystemEvent;
import org.warnickwar.cognizance.api.client.debug.render.system.BasicEntityDebugRenderer;
import org.warnickwar.cognizance.client.CognizanceClient;
import org.warnickwar.cognizance.gametest.render.TestEntityRenderer;
import org.warnickwar.cognizance.registries.ModEntities;
import org.warnickwar.cognizance.registries.ModKeybinds;

/**
 * Only runs on the Logical Client;
 * Handles SENTIENCE Bus Lifecycle Events
 * @see CognizanceClient
 */
public class ClientLifecycleSubscribers {

    @SubscribeEvent
    public static void FMLClientSetup(FMLClientSetupEvent evt) {
        EntityRenderers.register(ModEntities.DEFAULT_TEST, TestEntityRenderer::new);
    }

    // TODO Deprecate this in favor of registering it directly before posting the event
    @SubscribeEvent
    public static void debugRegistration$test(RegisterDebugSystemEvent evt) {
        evt.register(Constants.loc("default-entity-renderer"), new BasicEntityDebugRenderer(), true);
    }

    @SubscribeEvent
    public static void debugDetails$test(RegisterDebugDetailEvent evt) {
        evt.register(SelectorDetail.ID, new SelectorDetail());
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent evt) {
        for (KeyMapping modKey : ModKeybinds.MOD_KEYS) {
            evt.register(modKey);
        }
    }

}
