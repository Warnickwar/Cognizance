package org.warnickwar.sentiencelib.api.core;

import org.warnickwar.sentiencelib.api.core.beliefs.Query;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

@SuppressWarnings("unused")
public class Desire {

    private static final Supplier<Double> DEFAULT_PRIORITY = () -> 1.0D;

    private final HashSet<Query> desires = new HashSet<>();
    private Supplier<Double> prioritySupplier = DEFAULT_PRIORITY;

    Desire() {}

    public double getPriority() {
        return prioritySupplier.get();
    }

    // Create a separate version to preserve the original Desires
    public Set<Query> getDesires() {
        return new HashSet<>(desires);
    }

    public static Desire.Builder start() {
        return new Builder();
    }

    public static class Builder {
        private final Desire desire;

        Builder() {
            desire = new Desire();
        }

        public Builder withPriority(double priority) {
            desire.prioritySupplier = () -> priority;
            return this;
        }

        public Builder withPriority(Supplier<Double> prioritySupplier) {
            desire.prioritySupplier = prioritySupplier;
            return this;
        }

        public Builder withBelief(Query belief) {
            desire.desires.add(belief);
            return this;
        }

        public Desire build() {
            return desire;
        }

    }
}
