package org.warnickwar.sentiencelib.api.core;

import org.warnickwar.sentiencelib.api.core.actions.Action;
import org.warnickwar.sentiencelib.api.core.beliefs.Belief;
import org.warnickwar.sentiencelib.api.core.beliefs.Query;
import org.warnickwar.sentiencelib.api.core.identifier.IdentifiedData;
import org.warnickwar.sentiencelib.api.core.identifier.Identity;

import java.util.Map;
import java.util.Optional;

@SuppressWarnings("unused")
public class ActionFactory extends FactoryUtil<Map<Identity<Belief>, IdentifiedData<Belief>>, Action> {

    public ActionFactory(Map<Identity<Belief>, IdentifiedData<Belief>> available) {
        super(available);
    }

    // Action Management

    public ActionFactory register(Identity<Action> id, Action action) {
        return register(IdentifiedData.of(id, action));
    }

    public ActionFactory register(IdentifiedData<Action> actionData) {
        throwIfLocked();
        results.add(actionData);
        return this;
    }

    // Belief Accessing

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
