package org.warnickwar.cognizance.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;
import org.warnickwar.cognizance.Constants;

import java.util.UUID;

public record S2CRemoveDebugInformationPacket(UUID id) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<S2CRemoveDebugInformationPacket> TYPE = new Type<>(Constants.loc("remove-debug-information-packet"));

    public static final StreamCodec<ByteBuf, S2CRemoveDebugInformationPacket> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, S2CRemoveDebugInformationPacket::id,
        S2CRemoveDebugInformationPacket::new
    );

    @Override
    @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

}
