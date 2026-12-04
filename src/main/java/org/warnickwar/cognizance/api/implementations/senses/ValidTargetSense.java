package org.warnickwar.cognizance.api.implementations.senses;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.warnickwar.cognizance.api.core.memories.MemoryManager;
import org.warnickwar.cognizance.api.core.sense.Sense;

public class ValidTargetSense extends Sense {

    private final MemoryManager memories;

    public ValidTargetSense(MemoryManager memories) {
        super(1);
        this.memories = memories;
    }

    @Override
    protected void onTick() {
        if (!memories.hasMemory(MemoryModuleType.ATTACK_TARGET)) return;

        LivingEntity target = memories.getMemory(MemoryModuleType.ATTACK_TARGET);
        assert target != null;
        if (target.isDeadOrDying() || target.isRemoved()) memories.removeMemory(MemoryModuleType.ATTACK_TARGET);
    }

}
