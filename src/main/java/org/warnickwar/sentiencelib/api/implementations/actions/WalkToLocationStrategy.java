package org.warnickwar.sentiencelib.api.implementations.actions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.pathfinder.Path;
import org.warnickwar.sentiencelib.api.core.memories.MemoryManager;

import javax.annotation.Nullable;

// TODO: Optimize; When Agents are unable to reach their location BUT are not "stuck"
//  they constantly recalculate paths whenever the cooldown expires, taking a considerable performance hike.
//  Try to fix this, and catch when Entities aren't making considerable progress to their goal.
public class WalkToLocationStrategy<T extends PathfinderMob> extends EntityStrategy<T> {

    @Nullable
    private Path path;
    // Used to track moving targets, like Entities
    @Nullable
    private BlockPos lastPos;

    private final MemoryManager memories;

    private final int recalcCooldown;
    private int currentCooldown = 0;

    private boolean giveUp;

    public WalkToLocationStrategy(T entity, MemoryManager memories, int recalculationCooldown) {
        super(entity);
        this.memories = memories;
        recalcCooldown = recalculationCooldown;
    }

    @Override
    public void start() {
        giveUp = false;
        currentCooldown = recalcCooldown;
        WalkTarget target = memories.getMemory(MemoryModuleType.WALK_TARGET);
        assert target != null;
        this.path = entity.getNavigation().createPath(target.getTarget().currentBlockPosition(), 0);
        if (path == null) {
            giveUp = true;
            return;
        }
        lastPos = target.getTarget().currentBlockPosition();
        memories.setMemory(MemoryModuleType.PATH, path);
        entity.getNavigation().moveTo(path, target.getSpeedModifier());
    }

    @Override
    public void tick() {
        // Ensures we are updated for the path the Entity is taking
        Path navPath = entity.getNavigation().getPath();
        if (path != navPath) {
            path = navPath;
            if (path == null) {
                memories.removeMemory(MemoryModuleType.PATH);
                giveUp = true;
            }
            else memories.setMemory(MemoryModuleType.PATH, path);
        }

        // Queries a new Path if the Target is moved
        if (path != null && --currentCooldown <= 0) {
            currentCooldown = recalcCooldown;
            WalkTarget target = memories.getMemory(MemoryModuleType.WALK_TARGET);
            assert target != null;
            assert lastPos != null;
            if (target.getTarget().currentBlockPosition().distSqr(lastPos) > target.getCloseEnoughDist() &&
                tryNewPath(target)) {
                lastPos = target.getTarget().currentBlockPosition();
                memories.setMemory(MemoryModuleType.PATH, path);
                entity.getNavigation().moveTo(path, target.getSpeedModifier());
            }
        }
        if (entity.getNavigation().isStuck()) {
            giveUp = true;
        }
    }

    @Override
    public void stop() {
        this.path = null;
        lastPos = null;
        entity.getNavigation().stop();
        memories.removeMemory(MemoryModuleType.WALK_TARGET);
        memories.removeMemory(MemoryModuleType.PATH);
    }

    @Override
    public boolean canPerform() {
        if (!memories.hasMemory(MemoryModuleType.WALK_TARGET)) return false;
        WalkTarget memory = memories.getMemory(MemoryModuleType.WALK_TARGET);
        assert memory != null;
        return !giveUp && !isTargetSpectator(memory);
    }

    @Override
    public boolean isComplete() {
        WalkTarget memory = memories.getMemory(MemoryModuleType.WALK_TARGET);
        assert memory != null;
        return entity.getNavigation().isDone() || hasReachedLocation(memory);
    }

    /**
     *
     * @param target The target destination for the entity
     * @return whether a path was able to be made to the requested location
     */
    private boolean tryNewPath(WalkTarget target) {
        if (hasReachedLocation(target)) return false;

        BlockPos targetPos = target.getTarget().currentBlockPosition();
        this.path = entity.getNavigation().createPath(targetPos, 0);


        // TODO: Check to make sure this works, I'm unsure
        return path != null;
    }

    private boolean hasReachedLocation(WalkTarget target) {
        return target.getTarget().currentBlockPosition().distManhattan(entity.blockPosition()) <= target.getCloseEnoughDist();
    }

    @SuppressWarnings("SimplifiableConditionalExpression")
    private static boolean isTargetSpectator(WalkTarget target) {
        return target.getTarget() instanceof EntityTracker eTracker ? eTracker.getEntity().isSpectator() :
            false;
    }

}
