package org.warnickwar.cognizance.api.debug;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;
import org.warnickwar.cognizance.api.core.Agent;
import org.warnickwar.cognizance.api.core.Desire;
import org.warnickwar.cognizance.api.core.actions.Action;
import org.warnickwar.cognizance.api.core.identifier.Identity;
import org.warnickwar.cognizance.api.debug.components.BasicDetailsComponent;
import org.warnickwar.cognizance.api.debug.components.Vec3Component;
import org.warnickwar.cognizance.network.S2CDebugInformationPacket;
import org.warnickwar.cognizance.network.S2CRemoveDebugInformationPacket;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@SuppressWarnings("unused")
public final class DebugInformation {

    private static final StreamCodec<ByteBuf, AABB> AABB_CODEC = StreamCodec.of(
        (buf, area) -> {
            buf.writeDouble(area.minX);
            buf.writeDouble(area.minY);
            buf.writeDouble(area.minZ);
            buf.writeDouble(area.maxX);
            buf.writeDouble(area.maxY);
            buf.writeDouble(area.maxZ);
        },
        buf ->  new AABB(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble())
    );

    public static final StreamCodec<ByteBuf, DebugInformation> STREAM_CODEC = StreamCodec.of(
        (buff, info) -> {
            UUIDUtil.STREAM_CODEC.encode(buff, info.uuid);
            AABB_CODEC.encode(buff, info.interactionArea);
            ByteBufCodecs.FLOAT.encode(buff, info.timeToLive);
            ByteBufCodecs.INT.encode(buff, info.components.size());
            info.components.forEach((type, data) -> DebugComponent.STREAM_CODEC.encode(buff, data));
        },
        buff -> {
            DebugInformation.Builder builder = new Builder(UUIDUtil.STREAM_CODEC.decode(buff), AABB_CODEC.decode(buff), ByteBufCodecs.FLOAT.decode(buff));
            int mapSize = ByteBufCodecs.INT.decode(buff);
            for (int i = 0; i < mapSize; i++) {
                builder.addComponent(DebugComponent.STREAM_CODEC.decode(buff));
            }
            return builder.debugInformation;
        }
    );

    // 10 seconds
    public static final float DEFAULT_TTL = 10000f;

    final UUID uuid;
    final float timeToLive;
    final AABB interactionArea;
    final Map<Integer, DebugComponent> components;

    DebugInformation(@NotNull UUID id, @NotNull AABB interactionArea, float timeToLive) {
        this.uuid = id;
        this.interactionArea = interactionArea;
        this.timeToLive = Mth.clamp(timeToLive, 1F, 60F);
        this.components = new Int2ObjectOpenHashMap<>();
    }

    public @NotNull UUID getUUID() {
        return uuid;
    }

    public <T extends DebugComponent> T getComponentSafe(DebugComponentType<T> type) {
        T result = getComponent(type);
        if (result == null) throw new IllegalStateException("Component " + type + " not found");
        return result;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public <T extends DebugComponent> T getComponent(DebugComponentType<T> type) {
        return (T) components.get(DebugComponentType.getId(type));
    }

    public AABB getInteractionArea() {
        return interactionArea;
    }

    public float getTTL() {
        return timeToLive;
    }

    public boolean hasComponent(DebugComponentType<?> type) {
        return components.containsKey(DebugComponentType.getId(type));
    }

    public static DebugInformation.Builder start(UUID uuid, AABB interactionArea, float timeForClientRemoval) {
        return new DebugInformation.Builder(uuid, interactionArea, timeForClientRemoval);
    }

    public static DebugInformation.Removal removeFromClients(UUID uuid) {
        return new DebugInformation.Removal(uuid);
    }

    // DEFAULT CONFIGURATIONS

    public static <T extends Entity> void fromEntity(@NotNull T entity, @NotNull Agent<T> agent) {
        if (entity.level().isClientSide) return;
        DebugInformation.start(entity.getUUID(), entity.getBoundingBox(), DEFAULT_TTL)
            .addComponent(ModDebugComponents.MOB_NAME.construct(comp -> comp.setMobName(entity)))
            .addComponent(ModDebugComponents.MOB_TYPE.construct(comp -> comp.setEntityType(entity.getType())))
            .addComponent(ModDebugComponents.POSITION.construct(comp -> comp.setVector(entity.position())))
            .addComponent(ModDebugComponents.OLD_POSITION.construct(comp -> setOldPositionFromEntity(comp, entity)))
            .addComponent(ModDebugComponents.LEVEL.construct(comp -> comp.setLevelId(entity.level().dimension())))
            .addComponent(ModDebugComponents.BASIC_DETAILS.construct(comp -> setupBasicDetails(comp, agent)))
            .sendToChunk((ServerLevel) entity.level(), entity.chunkPosition());
    }

    private static void setOldPositionFromEntity(Vec3Component comp, Entity ent) {
        comp.setVector(
            new Vec3(
                ent.xo,
                ent.yo,
                ent.zo
            )
        );
    }

    private static void setupBasicDetails(BasicDetailsComponent component, Agent<?> agent) {
        Identity<Desire> currentDesire = agent.getCurrentPlanInformation().getFirst();
        // If no Desire is Current, there is no current plan
        if (currentDesire == null) return;

        component.setCurrentDesire(currentDesire.name);
        if (agent.hasRequestedNewPlan())
            component.setPlanning();

        // Collect Actions
        
        // Set current action separately
        Identity<Action> currentAction = agent.getCurrentAction();
        if (currentAction == null) return;
        component.setQueuedAction(currentAction.name, 0);

        // Collect other Action IDs in the plan
        List<Identity<Action>> actionQueue = agent.getActionPlanIDs();
        for (int i = 0; i < Math.min(4, actionQueue.size()); i++) {
            // Only update Action IDs for queued actions
            Identity<Action> currentElem = actionQueue.get(i);
            component.setQueuedAction(currentElem.name, i+1);
        }
    }

    public static class Removal extends PacketSender {

        private final UUID id;

        Removal(@NotNull UUID id) { this.id = id; }

        @Override
        boolean canSendTo(@NotNull ServerPlayer player, @NotNull MinecraftServer server) {
            // Always send to all Players in case they get de-opped when removal happens
            return true;
        }

        @Override
        CustomPacketPayload constructPayload() {
            return new S2CRemoveDebugInformationPacket(this.id);
        }

    }

    public static class Builder extends PacketSender {
        private final DebugInformation debugInformation;

        Builder(@NotNull UUID uuid, @NotNull AABB interactionArea, float timeForClientRemoval) {
            this.debugInformation = new DebugInformation(uuid, interactionArea, timeForClientRemoval);
        }

        public <T extends DebugComponent> Builder addComponent(T component) {
            debugInformation.components.put(DebugComponentType.getId(component.getType()), component);
            return this;
        }

        @Override
        CustomPacketPayload constructPayload() {
            return new S2CDebugInformationPacket(debugInformation);
        }

        @Override
        boolean canSendTo(@NotNull ServerPlayer player, @NotNull MinecraftServer server) {
            if (player.hasPermissions(2)) return true;
            GameProfile prof = player.getGameProfile();
            return server.isSingleplayerOwner(prof) || server.getPlayerList().isOp(prof);
        }

    }

    private static abstract class PacketSender {
        public final void sendToAll() {
            CustomPacketPayload payload = constructPayload();
            MinecraftServer server = Objects.requireNonNull(ServerLifecycleHooks.getCurrentServer());
            // Avoid over-allocating
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                // Send debug packets to only operators to prevent cheating for non-operators
                if (canSendTo(player, server)) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        public final void sendToChunk(@NotNull ServerLevel level, @NotNull ChunkPos chunkPos) {
            CustomPacketPayload payload = constructPayload();
            MinecraftServer server = level.getServer();
            for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(chunkPos, false)) {
                // Send debug packets to only operators to prevent cheating for non-operators
                if (canSendTo(player, server)) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        public final void sendToLevel(@NotNull ServerLevel level) {
            CustomPacketPayload payload = constructPayload();
            MinecraftServer server = level.getServer();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (canSendTo(player, server) &&
                    player.level().dimension() == level.dimension())  {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        }

        abstract boolean canSendTo(@NotNull ServerPlayer player, @NotNull MinecraftServer server);

        abstract CustomPacketPayload constructPayload();
    }
}
