package org.warnickwar.sentiencelib.api.implementations.actions;

import org.warnickwar.sentiencelib.api.core.actions.IStrategy;

import java.util.function.Supplier;

public class ImpulseStrategy implements IStrategy {

    private static final Supplier<Boolean> CAN_ALWAYS_PERFORM = () -> true;

    private final Supplier<Boolean> predicate;
    private final Runnable exec;

   private ImpulseStrategy(Runnable exec, Supplier<Boolean> canPerform) {
       this.exec = exec;
       this.predicate = canPerform;
   }

    @Override
    public void start() {
        exec.run();
    }

    @Override
    public boolean canPerform() {
        return predicate.get();
    }

    @Override
    public boolean isComplete() {
        return true;
    }

    public static ImpulseStrategy of(Runnable executor, Supplier<Boolean> predicate) {
       return new ImpulseStrategy(executor, predicate);
    }

    public static ImpulseStrategy of(Runnable executor) {
       return of(executor, CAN_ALWAYS_PERFORM);
    }

}
