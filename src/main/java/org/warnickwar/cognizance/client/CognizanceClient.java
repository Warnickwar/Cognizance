package org.warnickwar.cognizance.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.warnickwar.cognizance.Cognizance;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.api.client.events.RegisterDebugDetailEvent;
import org.warnickwar.cognizance.api.client.events.RegisterDebugSystemEvent;
import org.warnickwar.cognizance.client.events.ClientLifecycleSubscribers;
import org.warnickwar.cognizance.client.events.ClientSubscribers;

/**
 * If you are looking for the Cognizance Common Class, see {@link Cognizance}
 * @see Cognizance
 */
@Mod(value = Constants.MODID, dist = Dist.CLIENT)
public class CognizanceClient {

    public CognizanceClient(IEventBus modEventBus) {
        // Register Client-only events
        modEventBus.register(ClientLifecycleSubscribers.class);
        NeoForge.EVENT_BUS.register(ClientSubscribers.class);

        // Post and request registration of DebugSystems
        //  Probably will move this elsewhere should it not be accessible to dependents from this position
        modEventBus.post(new RegisterDebugDetailEvent());
        modEventBus.post(new RegisterDebugSystemEvent());
    }
}
