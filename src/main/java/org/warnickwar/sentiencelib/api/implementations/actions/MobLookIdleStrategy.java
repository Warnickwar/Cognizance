package org.warnickwar.sentiencelib.api.implementations.actions;

import net.minecraft.world.entity.Mob;

public class MobLookIdleStrategy<T extends Mob> extends EntityStrategy<T> {

    private final IdleStrategy strategyData;

    private double relX = 0.0D;
    private double relZ = 0.0D;

    public MobLookIdleStrategy(T entity, IdleStrategy idleData) {
        super(entity);
        this.strategyData = idleData;
    }

    @Override
    public void start() {
        strategyData.start();
        double d0 = (Math.PI * 2D) * entity.getRandom().nextDouble();
        relX = Math.cos(d0);
        relZ = Math.sin(d0);
    }

    @Override
    public void tick() {
        strategyData.tick();
        entity.getLookControl().setLookAt(entity.getX() + relX, entity.getEyeY(), entity.getZ() + relZ);
    }

    @Override
    public void stop() {
        strategyData.stop();
    }

    @Override
    public boolean canPerform() {
        return strategyData.canPerform();
    }

    @Override
    public boolean isComplete() {
        return strategyData.isComplete();
    }

}
