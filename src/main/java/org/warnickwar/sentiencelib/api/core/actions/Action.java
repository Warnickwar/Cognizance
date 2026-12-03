package org.warnickwar.sentiencelib.api.core.actions;

import org.jetbrains.annotations.NotNull;
import org.warnickwar.sentiencelib.api.core.beliefs.Query;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class Action {

    private static final Supplier<Double> DEFAULT_COST = () -> 1.0D;
    private static final Supplier<Double> DEFAULT_UTILITY = () -> 1.0D;

    private Supplier<Double> cost;
    private Supplier<Double> utility;

    private final Set<Query> preconditions;
    private final Set<Query> effects;

    private final Set<Query> preconditions$Unmodifiable;
    private final Set<Query> effects$Unmodifiable;

    private boolean forceEnd;

    @NotNull
    private final IStrategy strategy;

    Action(@NotNull IStrategy strategy,
           @NotNull Set<Query> preconditions,
           @NotNull Set<Query> effects) {
        this.strategy = strategy;

        cost = DEFAULT_COST;
        utility = DEFAULT_UTILITY;

        this.preconditions = preconditions;
        this.effects = effects;

        preconditions$Unmodifiable = Collections.unmodifiableSet(preconditions);
        effects$Unmodifiable = Collections.unmodifiableSet(effects);

        forceEnd = false;
    }

    public double getCost() {
        // Ensure we never get negative Cost scores to prevent
        //  Edge cases.
        //  And prevent Division by Zero.
        return Math.max(0.01D, cost.get());
    }

    public double getUtility() {
        // Ensure we never get negative Utility scores to prevent
        //  Edge cases.
        return Math.max(0.0D, utility.get());
    }

    public double getPrice() {
        double util = getUtility();
        return util <= 0D ? 0.0D : util / getCost();
    }

    public Set<Query> getPreconditions() {
        return preconditions$Unmodifiable;
    }

    public Set<Query> getEffects() {
        return effects$Unmodifiable;
    }

    public boolean isComplete() {
        return forceEnd || this.strategy.isComplete();
    }

    public void start() {
        forceEnd = !this.strategy.canPerform();
        this.strategy.start();
        // Stop is called by the Agent if it is forcibly ended,
        //  so don't worry about filtering when to call start here
    }

    public void tick() {
        if (this.strategy.canPerform()) {
            this.strategy.tick();
        } else {
            forceEnd = true;
        }
    }

    public void stop() { this.strategy.stop(); }

    public static Action.Builder start(IStrategy strategy) {
        return new Builder(strategy);
    }

    @Override
    public String toString() {
        return "Action{price:" + this.getPrice() + ",preconditions[" +
            this.getPreconditions().stream().map(s -> "{\"" + s.getBelief().getIdentifier() + "\":" + s.getExpectedResult() + "}").collect(Collectors.joining(",")) +
            "],effects[" +
            this.getEffects().stream().map(s -> "{\"" + s.getBelief().getIdentifier() + "\":" + s.getExpectedResult() + "}").collect(Collectors.joining(",")) +
            "]}";
    }

    @SuppressWarnings("unused")
    public static class Builder {

        private final Action action;

        Builder(IStrategy strategy) {
            action = new Action(strategy, new HashSet<>(), new HashSet<>());
        }

        /**
         * How much does it "cost" numerically to do this action.
         * The utility evaluation always gets divided by this number.
         * @param cost The function which determines how much this action will cost the agent
         * @return The same builder
         */
        public Builder withCost(Supplier<Double> cost) {
            action.cost = cost;
            return this;
        }

        /**
         * How much does it "cost" numerically to do this action.
         * The utility evaluation always gets divided by this number.
         * @param cost The static amount that it always costs, regardless of context
         * @return The same builder
         */
        public Builder withCost(double cost) {
            return withCost(() -> cost);
        }

        /**
         * How useful is this action numerically to the Agent.
         * This number will always get divided by the Cost.
         * @param utility The function which determines how beneficial this action is to the agent
         * @return The same builder
         */
        public Builder withUtility(Supplier<Double> utility) {
            action.utility = utility;
            return this;
        }

        /**
         * How useful is this action numerically to the Agent.
         * This number will always get divided by the Cost.
         * @param utility The static amount for how useful this action always is, regardless of context
         * @return The same builder
         */
        public Builder withUtility(double utility) {
            return withUtility(() -> utility);
        }

        public Builder withPrecondition(Query belief) {
            action.preconditions.add(belief);
            return this;
        }

        public Builder withEffect(Query belief) {
            action.effects.add(belief);
            return this;
        }

        public Action build() {
            return action;
        }
    }
}
