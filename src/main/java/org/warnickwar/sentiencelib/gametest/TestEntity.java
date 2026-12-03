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
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.warnickwar.sentiencelib.api.core.*;
import org.warnickwar.sentiencelib.api.core.actions.Action;
import org.warnickwar.sentiencelib.api.core.beliefs.Belief;
import org.warnickwar.sentiencelib.api.core.beliefs.QueryTransform;
import org.warnickwar.sentiencelib.api.core.identifier.Identity;
import org.warnickwar.sentiencelib.api.core.memories.MemoryManager;
import org.warnickwar.sentiencelib.api.core.sense.SenseManager;
import org.warnickwar.sentiencelib.api.debug.DebugInformation;
import org.warnickwar.sentiencelib.api.implementations.SenseKeys;
import org.warnickwar.sentiencelib.api.implementations.actions.*;
import org.warnickwar.sentiencelib.api.implementations.senses.HurtSense;
import org.warnickwar.sentiencelib.api.implementations.senses.NearbyEntitiesSense;
import org.warnickwar.sentiencelib.api.implementations.senses.ValidTargetSense;

import java.util.List;

public final class TestEntity extends PathfinderMob {

    // Identifiers
    private static final Identity<Belief> Belief$RecentHurtByEntity = Identity.of("is_recently_hurt_by_entity");
    private static final Identity<Belief> Belief$HasMoveDestination = Identity.of("has_move_destination");
    private static final Identity<Belief> Belief$IsMoving = Identity.of("is_approaching_destination");
    private static final Identity<Belief> Belief$IsAttacking = Identity.of("is_attacking");
    private static final Identity<Belief> Belief$IsHostile = Identity.of("is_hostile");
    private static final Identity<Belief> Belief$HasAttackTarget = Identity.of("has_attack_target");
    private static final Identity<Belief> Belief$AttackTargetInRange = Identity.of("attack_target_in_melee");
    private static final Identity<Belief> Belief$PreyNearby = Identity.of("is_prey_nearby");
    private static final Identity<Belief> Belief$Nothing = Identity.of("nothing");

    private static final Identity<Desire> Desire$Idle = Identity.of("idle");
    private static final Identity<Desire> Desire$Wander = Identity.of("wander");
    private static final Identity<Desire> Desire$HuntPrey = Identity.of("hunt_prey");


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
        manager.addSense(SenseKeys.NEARBY_ENTITIES, new NearbyEntitiesSense<>(1, this, this.memories, 20, 5));
        manager.addSense(SenseKeys.TARGET_ALIVE, new ValidTargetSense(memories));
    }

    private void setupBeliefs(BeliefFactory factory) {

        factory.register(
            Belief$RecentHurtByEntity,
            Belief
                .start()
                .withPrecondition(() -> memories.hasMemory(MemoryModuleType.HURT_BY_ENTITY))
                .build()
        );

        factory.register(
            Belief$HasMoveDestination,
            Belief
                .start()
                .withPrecondition(() -> memories.hasMemory(MemoryModuleType.WALK_TARGET))
                .build()
        );

        factory.register(
            Belief$IsMoving,
            Belief
                .start()
                .withPrecondition(() -> !this.navigation.isDone())
                .build()
        );

        factory.register(
            Belief$IsHostile,
            Belief
                .start()
                .withPrecondition(this::isAggressive)
                .build()
        );

        // Always have attacks be available
        factory.register(
            Belief$IsAttacking,
            Belief.alwaysFalse()
        );

        factory.register(
            Belief$PreyNearby,
            Belief
                .start()
                .withPrecondition(() -> memories.filterMemoryIfPresent(MemoryModuleType.NEAREST_LIVING_ENTITIES, o -> o.stream().anyMatch(l -> l.getType().equals(EntityType.PIG))))
                .build()
        );

        factory.register(
            Belief$HasAttackTarget,
            Belief
                .start()
                .withPrecondition(() -> memories.hasMemory(MemoryModuleType.ATTACK_TARGET))
                .build()
        );

        factory.register(
            Belief$AttackTargetInRange,
            Belief
                .start()
                .withPrecondition(() -> memories.filterMemoryIfPresent(MemoryModuleType.ATTACK_TARGET, this::isWithinMeleeAttackRange))
                .build()
        );

        factory.register(
            Belief$Nothing,
            Belief.alwaysFalse()
        );
    }

    private void setupDesires(DesireFactory factory) {
        factory.register(
            Desire$Idle,
            Desire
                .start()
                .withBelief(factory.getBeliefSafe(Belief$Nothing)
                        .withOperation(QueryTransform.TRUE))
                .withBelief(factory.getBeliefSafe(Belief$IsHostile)
                    .withOperation(QueryTransform.FALSE))
                .withPriority(1.0D)
                .build()
        );

        factory.register(
            Desire$Wander,
            Desire
                .start()
                .withBelief(factory.getBeliefSafe(Belief$IsMoving)
                    .withOperation(QueryTransform.TRUE))
                .withBelief(factory.getBeliefSafe(Belief$IsHostile)
                    .withOperation(QueryTransform.FALSE))
                .withPriority(1.0D)
                .build()
        );

        factory.register(
            Desire$HuntPrey,
            Desire
                .start()
                .withBelief(factory.getBeliefSafe(Belief$IsAttacking)
                    .withOperation(QueryTransform.TRUE))
                .withBelief(factory.getBeliefSafe(Belief$PreyNearby)
                    .withOperation(QueryTransform.TRUE))
                .withPriority(2.0d)
                // Ignore for now I don't want to do maths
//                .withPriority(() -> {
//                    List<LivingEntity> entities = memories.getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES);
//                    if (entities == null || entities.isEmpty()) return 0.0d;
//                    LivingEntity firstPrey = entities.stream().filter(p -> p.getType().equals(EntityType.PIG)).findFirst().orElse(null);
//                    if (firstPrey == null) return 0.0d;
//                    return Math.clamp(20d/firstPrey.distanceToSqr(this), 0d, 2d);
//                })
                .build()
        );
    }

    private void setupActions(ActionFactory factory) {

        factory.register(
            Identity.of("idle"),
            Action
                .start(new MobLookIdleStrategy<>(this, IdleStrategy.staticTime(30)))
                .withEffect(factory.getBeliefSafe(Belief$Nothing)
                    .withOperation(QueryTransform.TRUE))
                .build()
        );

        factory.register(
            Identity.of("set_wander_target"),
            Action
                .start(new SetRandomWalkLocationStrategy<>(this, memories,0.2f))
                .withPrecondition(factory.getBeliefSafe(Belief$IsHostile)
                    .withOperation(QueryTransform.FALSE))
                .withEffect(factory.getBeliefSafe(Belief$HasMoveDestination)
                    .withOperation(QueryTransform.TRUE))
                .build()
        );

        factory.register(
            Identity.of("move_to_location"),
            Action
                .start(new WalkToLocationStrategy<>(this, memories, 120)) // 6 Seconds
                .withPrecondition(factory.getBeliefSafe(Belief$HasMoveDestination)
                    .withOperation(QueryTransform.TRUE))
                .withEffect(factory.getBeliefSafe(Belief$IsMoving)
                    .withOperation(QueryTransform.TRUE))
                // Done so that the planner understands the enemy is at the move destination
                .withEffect(factory.getBeliefSafe(Belief$AttackTargetInRange)
                    .withOperation(QueryTransform.TRUE))
                .build()
        );

        factory.register(
            Identity.of("become_aggressive"),
            Action
                .start(ImpulseStrategy.of(
                    () -> this.setAggressive(true)
                ))
                .withEffect(factory.getBeliefSafe(Belief$IsHostile)
                    .withOperation(QueryTransform.TRUE))
                .build()
        );

        factory.register(
            Identity.of("become_passive"),
            Action
                .start(ImpulseStrategy.of(
                    () -> this.setAggressive(false)
                ))
                .withEffect(factory.getBeliefSafe(Belief$IsHostile)
                    .withOperation(QueryTransform.FALSE))
                .build()
        );

        factory.register(
            Identity.of("melee_attack"),
            Action
                .start(new MeleeAttackStrategy<>(this, memories))
                .withPrecondition(factory.getBeliefSafe(Belief$IsHostile)
                    .withOperation(QueryTransform.TRUE))
                .withPrecondition(factory.getBeliefSafe(Belief$IsMoving)
                    .withOperation(QueryTransform.TRUE))
                .withPrecondition(factory.getBeliefSafe(Belief$AttackTargetInRange)
                    .withOperation(QueryTransform.TRUE))
                .withPrecondition(factory.getBeliefSafe(Belief$HasAttackTarget)
                    .withOperation(QueryTransform.TRUE))
                .withEffect(factory.getBeliefSafe(Belief$IsAttacking)
                    .withOperation(QueryTransform.TRUE))
                .withCost(1.0d)
                .build()
        );

        factory.register(
            Identity.of("target_prey"),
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
                },
                    memories))
                .withPrecondition(factory.getBeliefSafe(Belief$IsHostile)
                    .withOperation(QueryTransform.TRUE))
                .withPrecondition(factory.getBeliefSafe(Belief$PreyNearby)
                .withOperation(QueryTransform.TRUE))
                .withEffect(factory.getBeliefSafe(Belief$HasAttackTarget)
                    .withOperation(QueryTransform.TRUE))
                .withCost(0.5d)
                .build()
        );

        factory.register(
            Identity.of("set_walk_target_to_attack_target"),
            Action
                .start(ImpulseStrategy.of(() -> {
                    LivingEntity target = memories.getMemory(MemoryModuleType.ATTACK_TARGET);
                    if (target == null) return;
                    memories.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 0.5f, 1));
                }))
                .withPrecondition(factory.getBeliefSafe(Belief$IsHostile)
                    .withOperation(QueryTransform.TRUE))
                .withPrecondition(factory.getBeliefSafe(Belief$HasAttackTarget)
                    .withOperation(QueryTransform.TRUE))
                .withEffect(factory.getBeliefSafe(Belief$HasMoveDestination)
                    .withOperation(QueryTransform.TRUE))
                // Always be cheaper than Wandering due to percieved advantage of killing enemy
                .withCost(0.5d)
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
