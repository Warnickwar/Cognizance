package org.warnickwar.sentiencelib.api.debug.components;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.game.DebugEntityNameGenerator;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.warnickwar.sentiencelib.api.debug.DebugComponent;
import org.warnickwar.sentiencelib.api.debug.DebugComponentType;

public class MobNameComponent extends DebugComponent {

    private Component mobName = Component.empty();

    public MobNameComponent(DebugComponentType<?> type) {
        super(type);
    }

    public void setMobName(Entity mob) {
        this.mobName = mob.hasCustomName() ? mob.getCustomName() : Component.literal(DebugEntityNameGenerator.getEntityName(mob));
    }

    @NotNull
    public Component getMobName() {
        return mobName;
    }

    @Override
    public void write(ByteBuf networkBuffer) {
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(networkBuffer, this.mobName);
    }

    @Override
    public void read(ByteBuf networkBuffer) {
        mobName = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(networkBuffer);
    }

}
