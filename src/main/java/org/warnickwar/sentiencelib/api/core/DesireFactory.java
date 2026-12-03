package org.warnickwar.sentiencelib.api.core;

import org.warnickwar.sentiencelib.api.core.beliefs.Belief;
import org.warnickwar.sentiencelib.api.core.beliefs.Query;
import org.warnickwar.sentiencelib.api.core.identifier.IdentifiedData;
import org.warnickwar.sentiencelib.api.core.identifier.Identity;

import java.util.Map;
import java.util.Optional;

@SuppressWarnings("unused")
public class DesireFactory extends FactoryUtil<Map<Identity<Belief>, IdentifiedData<Belief>>, Desire> {

    DesireFactory(Map<Identity<Belief>, IdentifiedData<Belief>> beliefs) {
        super(beliefs);
    }

    // <---> Desire Management <--->

    public DesireFactory register(Identity<Desire> id, Desire belief) {
        return register(IdentifiedData.of(id, belief));
    }

    public DesireFactory register(IdentifiedData<Desire> beliefData) {
        throwIfLocked();
        results.add(beliefData);
        return this;
    }

    // <---> Belief Management <--->

    public Optional<Query.Configure> getBelief(Identity<Belief> key) {
        return availableData.containsKey(key) ?
            Optional.of(Query.configure(availableData.get(key))) :
            Optional.empty();
    }

    public Query.Configure getBeliefSafe(Identity<Belief> key) {
        IdentifiedData<Belief> res = availableData.get(key);
        if (res == null) throw new RuntimeException(String.format("No Belief data for name %s has been found!", key.name));
        return Query.configure(res);
    }
}
