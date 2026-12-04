package org.warnickwar.cognizance.api.debug.components;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.api.debug.DebugComponent;
import org.warnickwar.cognizance.api.debug.DebugComponentType;

@SuppressWarnings("unused")
public class BasicDetailsComponent extends DebugComponent {

    private static final Component NO_DESIRE_ID = Component.literal("{").append(Component.translatable("debug.cognizance.no_action")).append(Component.literal("}"));
    private static final Component NO_ACTION_ID = Component.literal("{").append(Component.translatable("debug.cognizance.no_action")).append(Component.literal("}"));

    private Component currentDesire = NO_DESIRE_ID;
    private final Component[] currentActions = {NO_ACTION_ID, NO_ACTION_ID, NO_ACTION_ID, NO_ACTION_ID, NO_ACTION_ID};
    private boolean isPlanning = false;

    public BasicDetailsComponent(DebugComponentType<?> type) {
        super(type);
    }

    public void setCurrentDesire(@NotNull String newDesire) {
        this.currentDesire = Component.literal(newDesire);
    }

    public void setQueuedAction(@NotNull String actionId, @Range(from = 0, to = 4) int queuedPosition) {
        // Done solely to prevent crashes via
        //  indices outside the Array size.
        //noinspection ConstantValue
        if (queuedPosition < 0 || queuedPosition > 4) {
            Constants.LOG.warn("Invalid queued position {} for Action ID {}!", queuedPosition, actionId);
            return;
        }
        currentActions[queuedPosition] = Component.literal(actionId);
    }

    public void setPlanning() {
        isPlanning = true;
    }

    public Component getCurrentDesire() {
        return currentDesire;
    }

    public boolean hasDesire() {
        return NO_DESIRE_ID.equals(currentDesire);
    }

    public Component[] getCurrentActions() {
        return currentActions;
    }

    public boolean isPlanning() {
        return isPlanning;
    }

    @Override
    public void write(ByteBuf networkBuffer) {
        // Write current Desire first
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(networkBuffer, currentDesire);

        // Write queued actions in order from 0 to 4 (newest to oldest).
        //  Will always have a Length of 5 due to it being a constant array.
        for (Component currentAction : currentActions) {
            ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(networkBuffer, currentAction);
        }

        networkBuffer.writeBoolean(isPlanning);
    }

    @Override
    public void read(ByteBuf networkBuffer) {
        // Read new Desire
        currentDesire = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(networkBuffer);

        // Read all new Actions
        //  This is Guaranteed due to the 5 Action limit.
        for (int i = 0; i < currentActions.length; i++) {
            currentActions[i] = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(networkBuffer);
        }

        isPlanning = networkBuffer.readBoolean();
    }

}
