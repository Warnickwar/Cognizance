package org.warnickwar.sentiencelib.gametest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.warnickwar.sentiencelib.api.core.*;
import org.warnickwar.sentiencelib.api.core.actions.Action;
import org.warnickwar.sentiencelib.api.core.identifier.Identity;
import org.warnickwar.sentiencelib.api.core.memories.MemoryManager;
import org.warnickwar.sentiencelib.api.core.sense.SenseManager;
import org.warnickwar.sentiencelib.api.debug.DebugInformation;
import org.warnickwar.sentiencelib.api.implementations.SenseKeys;
import org.warnickwar.sentiencelib.api.implementations.actions.*;
import org.warnickwar.sentiencelib.api.implementations.senses.HurtSense;
import org.warnickwar.sentiencelib.api.implementations.senses.NearbyEntitiesSense;

import java.util.List;
import java.util.Optional;

public final class TestEntity extends PathfinderMob {

    private final Agent<TestEntity> agent;
    private final MemoryManager memories;

    public TestEntity(EntityType<? extends PathfinderMob> type, Level world) {
        super(type, world);
        this.memories = new MemoryManager();
        this.agent = Agent.start(this)
            .sensorSetup(this::setupSensors)
            .beliefSetup(this::setupBeliefs)
            .desireSetup(this::setupDesires)
            .actionSetup(this::setupActions)
            .setProfiler(() -> this.level().getProfiler())
            .build();
    }

    private void setupSensors(SenseManager manager) {
        manager.addSense(SenseKeys.HURT, new HurtSense(this, this.memories));
        manager.addSense(SenseKeys.NEARBY_ENTITIES, new NearbyEntitiesSense<>(1, this, this.memories, 30, 5));
    }

    private void setupBeliefs(BeliefFactory factory) {

        factory.register(
            Identity.of("is_recently_hurt_by_entity"),
            Belief
                .start()
                .withPrecondition(() -> memories.filterMemory(MemoryModuleType.HURT_BY_ENTITY, Optional::isPresent))
                .build()
        );

        factory.register(
            Identity.of("is_moving"),
            Belief
                .start()
                .withPrecondition(() -> !this.navigation.isDone())
                .build()
        );

        factory.register(
            Identity.of("is_attacking"),
            Belief.alwaysFalse()
        );

        factory.register(
            Identity.of("is_prey_nearby"),
            Belief
                .start()
                .withPrecondition(() -> memories.filterMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES, o -> o.isPresent() && o.get().stream().anyMatch(l -> l.getType().equals(EntityType.PIG))))
                .build()
        );

        factory.register(
            Identity.of("has_target"),
            Belief
                .start()
                .withPrecondition(() -> getTarget() != null)
                .build()
        );

        factory.register(
            Identity.of("nothing"),
            Belief.alwaysFalse()
        );
    }

    private void setupDesires(DesireFactory factory) {
        factory.register(
            Identity.of("idle"),
            Desire
                .start()
                .withBelief(factory.getBeliefSafe(
                    Identity.of("nothing")
                ))
                .withPriority(1.0D)
                .build()
        );

        factory.register(
            Identity.of("wander"),
            Desire
                .start()
                .withBelief(factory.getBeliefSafe(
                    Identity.of("is_moving")
                ))
                .withPriority(1.0D)
                .build()
        );

        factory.register(
            Identity.of("hunt_prey"),
            Desire
                .start()
                .withBelief(factory.getBeliefSafe(
                    Identity.of("is_attacking")
                ))
                .withBelief(factory.getBeliefSafe(
                    Identity.of("is_prey_nearby")
                ))
                .withPriority(() -> {
                    List<LivingEntity> entities = memories.getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES);
                    if (entities == null || entities.isEmpty()) return 0.0d;
                    LivingEntity firstPrey = entities.stream().filter(p -> p.getType().equals(EntityType.PIG)).findFirst().orElse(null);
                    if (firstPrey == null) return 0.0d;
                    return Math.clamp(20d/firstPrey.distanceToSqr(this), 0d, 2d);
                })
                .build()
        );
    }

    private void setupActions(ActionFactory factory) {

        factory.register(
            Identity.of("idle"),
            Action
                .start(new MobLookIdleStrategy<>(this, IdleStrategy.staticTime(30)))
                .withEffect(factory.getBeliefSafe(Identity.of("nothing")))
                .build()
        );

        factory.register(
            Identity.of("wander"),
            Action
                .start(new WanderStrategy<>(this, 0.5D))
                .withEffect(factory.getBeliefSafe(Identity.of("is_moving")))
                .build()
        );

        factory.register(
            Identity.of("melee_attack"),
            Action
                .start(new MeleeAttackStrategy<>(this, 0.8, true))
                .withPrecondition(factory.getBeliefSafe(Identity.of("has_target")))
                .withEffect(factory.getBeliefSafe(Identity.of("is_attacking")))
                .withCost(1.2d)
                .build()
        );

        factory.register(
            Identity.of("hunting_prey"),
            Action
                .start(new SetTargetStrategy<>(this, () -> {
                    List<LivingEntity> entities = memories.getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES);
                    assert entities != null;
                    for (LivingEntity entity : entities) {
                        if (entity.getType().equals(EntityType.PIG)) {
                            return entity;
                        }
                    }
                    // Should never reach here
                    return null;
                }))
                .withPrecondition(factory.getBeliefSafe(Identity.of("is_prey_nearby")))
                .withEffect(factory.getBeliefSafe(Identity.of("has_target")))
                .build()
        );
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        agent.tick();
    }

    @Override
    public boolean save(@NotNull CompoundTag tag) {
        memories.save("memories", tag);
        return super.save(tag);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        memories.load("memories", tag);
        super.load(tag);
    }

    @Override
    protected void sendDebugPackets() {
        DebugInformation.fromEntity(this, agent);
    }

    @Override
    public boolean hurt(@NotNull DamageSource p_21016_, float p_21017_) {
        boolean res = super.hurt(p_21016_, p_21017_);
        if (!(level() instanceof ServerLevel serverLev)) {
            return res;
        }
        // Remove from Clients so that they get immediately updated
        if (this.getHealth() <= 0) {
            DebugInformation.removalPacket(this.uuid).sendToChunk(serverLev, chunkPosition());
        }
        return res;
    }

    public static AttributeSupplier getDefaultAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.ATTACK_DAMAGE, 4)
            .add(Attributes.MAX_HEALTH, 6)
            .build();
    }
}
