package org.warnickwar.sentiencelib.api.implementations.actions;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.function.Supplier;

public class SetTargetStrategy<T extends Mob> extends EntityStrategy<T> {

    private final Supplier<LivingEntity> targetProvider;

    public SetTargetStrategy(T entity, Supplier<LivingEntity> targetProvider) {
        super(entity);
        this.targetProvider = targetProvider;
    }

    @Override
    public void start() {
        this.entity.setTarget(targetProvider.get());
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
