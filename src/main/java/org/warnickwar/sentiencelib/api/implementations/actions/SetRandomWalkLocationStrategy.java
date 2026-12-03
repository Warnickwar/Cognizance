package org.warnickwar.sentiencelib.api.implementations.actions;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.warnickwar.sentiencelib.api.core.memories.MemoryManager;

public class SetRandomWalkLocationStrategy<T extends PathfinderMob> extends EntityStrategy<T> {

    private final float speedMod;
    private final int radius;
    private final int height;

    private final MemoryManager memories;

    public SetRandomWalkLocationStrategy(T entity, MemoryManager memories, int radius, int height, float speedMod) {
        super(entity);
        this.speedMod = speedMod;
        this.memories = memories;
        this.radius = radius;
        this.height = height;
    }

    public SetRandomWalkLocationStrategy(T entity, MemoryManager memories, float speedMod) {
        this(entity, memories, 10, 7, speedMod);
    }

    @Override
    public boolean canPerform() {
        return true;
    }

    @Override
    public void start() {
        Vec3 target = DefaultRandomPos.getPos(entity, radius, height);
        if (target == null) return;
        memories.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, speedMod, 0));
    }

    @Override
    public boolean isComplete() {
        return true;
    }

}
