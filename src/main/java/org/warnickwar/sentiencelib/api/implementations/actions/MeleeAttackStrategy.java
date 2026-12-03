package org.warnickwar.sentiencelib.api.implementations.actions;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.warnickwar.sentiencelib.api.core.memories.MemoryManager;

@SuppressWarnings({"unused"})
public class MeleeAttackStrategy<T extends PathfinderMob> extends EntityStrategy<T> {

    protected final int attackInterval;

    protected final MemoryManager memories;

    protected boolean outOfRange;

    public MeleeAttackStrategy(T entity, MemoryManager memories, int attackInterval) {
        super(entity);

        this.memories = memories;
        this.attackInterval = attackInterval;

        outOfRange = false;
    }

    public MeleeAttackStrategy(T entity, MemoryManager memories) {
        this(entity, memories, 20);
    }

    @Override
    public void start() {
        outOfRange = false;
    }

    @Override
    public void tick() {

        LivingEntity target = memories.getMemory(MemoryModuleType.ATTACK_TARGET);
        assert target != null;

        if (!entity.isWithinMeleeAttackRange(target)) outOfRange = true;

        if (outOfRange) return;


        entity.getLookControl().setLookAt(target, 30.0F, 30.0F);

        checkAndPerformAttack(target);
    }

    @Override
    public boolean canPerform() {
        // Check if entity has Target and is in range
        return !outOfRange && isTargetAlive();
    }

    @Override
    public boolean isComplete() {
        return !isTargetAlive();
    }

    private boolean isTargetAlive() {
        LivingEntity target = memories.getMemory(MemoryModuleType.ATTACK_TARGET);
        return target != null &&
            target.isAlive();
    }

    protected void checkAndPerformAttack(LivingEntity target) {
        if (!canPerformAttack(target)) return;

        memories.setMemory(MemoryModuleType.ATTACK_COOLING_DOWN, true, attackInterval);

        entity.swing(InteractionHand.MAIN_HAND);
        entity.doHurtTarget(target);
    }

    protected boolean canPerformAttack(LivingEntity target) {
        return !memories.hasMemory(MemoryModuleType.ATTACK_COOLING_DOWN) &&
            entity.isWithinMeleeAttackRange(target) &&
            entity.getSensing().hasLineOfSight(target);
    }

}
