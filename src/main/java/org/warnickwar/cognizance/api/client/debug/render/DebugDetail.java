package org.warnickwar.cognizance.api.client.debug.render;

import net.minecraft.client.Minecraft;
import org.warnickwar.cognizance.api.debug.DebugInformation;

import java.util.Collection;

public abstract class DebugDetail {

    abstract public void process(Minecraft client, Collection<DebugInformation> fullList);
}
