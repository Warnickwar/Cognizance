package org.warnickwar.cognizance.client.events;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.warnickwar.cognizance.api.client.debug.DebugManagement;
import org.warnickwar.cognizance.network.S2CDebugInformationPacket;
import org.warnickwar.cognizance.network.S2CRemoveDebugInformationPacket;

public class ClientNetworkHandlers {

    public static void handleDebugInfo(S2CDebugInformationPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> DebugManagement.handleNewInformation(packet));
    }

    public static void handleDebugRemoval(S2CRemoveDebugInformationPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> DebugManagement.handleRemovingInformation(packet));
    }
}
