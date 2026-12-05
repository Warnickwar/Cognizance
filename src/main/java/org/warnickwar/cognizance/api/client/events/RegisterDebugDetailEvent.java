package org.warnickwar.cognizance.api.client.events;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.NotNull;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.api.client.debug.DebugManagement;
import org.warnickwar.cognizance.api.client.debug.render.DebugDetail;
import org.warnickwar.cognizance.api.core.identifier.Identity;

public class RegisterDebugDetailEvent extends Event implements IModBusEvent {

    public RegisterDebugDetailEvent() {}

    public <T extends DebugDetail> void register(@NotNull Identity<T> id, @NotNull T detail) {
        DebugManagement.addNewDetail(id, detail);
        // Log afterwards so it doesn't log this if an error gets thrown
        if (!FMLEnvironment.production) Constants.LOG.debug("Registered new DebugDetail! ID: {}", id);
    }

    public <T extends DebugDetail> void register(@NotNull ResourceLocation id, @NotNull T detail) {
        register(Identity.of(id.getNamespace(), id.getPath()), detail);
    }

}
