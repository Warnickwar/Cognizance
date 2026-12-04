package org.warnickwar.cognizance;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.warnickwar.cognizance.client.CognizanceClient;
import org.warnickwar.cognizance.events.CommonLifecycleSubscribers;

/**
 * If you are looking for the Cognizance Client, see {@link CognizanceClient}
 * @see CognizanceClient
 */
@Mod(Constants.MODID)
public class Cognizance {

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    @SuppressWarnings("unused")
    public Cognizance(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
//        modEventBus.addListener(this::commonSetup);
        modEventBus.register(CommonLifecycleSubscribers.class);
        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
//        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

}
