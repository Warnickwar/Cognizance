package org.warnickwar.cognizance.api.client.events;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.NotNull;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.api.client.debug.DebugManagement;
import org.warnickwar.cognizance.api.client.debug.render.DebugSystem;

public final class RegisterDebugSystemEvent extends Event implements IModBusEvent {

    public RegisterDebugSystemEvent() {}

    public void register(@NotNull ResourceLocation id, @NotNull DebugSystem system, boolean defaultState) {
        DebugManagement.addNewSystem(id, system, defaultState);
        // Log afterwards so it doesn't log this if an error gets thrown
        if (!FMLEnvironment.production) Constants.LOG.debug("Registered new DebugSystem! ID: {}", id);
    }
}
