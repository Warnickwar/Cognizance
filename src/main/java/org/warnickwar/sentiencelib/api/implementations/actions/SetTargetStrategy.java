package org.warnickwar.sentiencelib.api.implementations.actions;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.warnickwar.sentiencelib.api.core.memories.MemoryManager;

import java.util.function.Supplier;

public class SetTargetStrategy<T extends Mob> extends EntityStrategy<T> {

    private final Supplier<LivingEntity> targetProvider;
    private final MemoryManager memories;

    public SetTargetStrategy(T entity, Supplier<LivingEntity> targetProvider, MemoryManager memories) {
        super(entity);
        this.targetProvider = targetProvider;
        this.memories = memories;
    }

    @Override
    public void start() {
       LivingEntity res = targetProvider.get();

       if (res == null) return;

       memories.setMemory(MemoryModuleType.ATTACK_TARGET, res);
    }

    @Override
    public boolean canPerform() {
        return true;
    }

    @Override
    public boolean isComplete() {
        return true;
    }

}
