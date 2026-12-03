package org.warnickwar.sentiencelib.api.core.planning;

import org.warnickwar.sentiencelib.api.core.Desire;
import org.warnickwar.sentiencelib.api.core.actions.Action;
import org.warnickwar.sentiencelib.api.core.actions.ActionPlan;
import org.warnickwar.sentiencelib.api.core.beliefs.Belief;
import org.warnickwar.sentiencelib.api.core.beliefs.Query;
import org.warnickwar.sentiencelib.api.core.identifier.IdentifiedData;

import javax.annotation.Nullable;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 *     A static Class holding various default methods provided by the Library.
 * </p>
 * <p>
 *     All available methods within this class follow the contract of {@link PlanBuilder PlanBuilders}.
 * </p>
 */
public final class Planners {

    // <---> Depth-First-Search Pattern <--->

    @Nullable
    public static ActionPlan DFSPlan(Set<IdentifiedData<Desire>> desires,
                                     Set<IdentifiedData<Action>> actions,
                                     Map<IdentifiedData<Belief>, Boolean> beliefEvaluations,
                                     @Nullable IdentifiedData<Desire> lastDesire) {
        List<IdentifiedData<Desire>> orderedDesires = desires.stream().filter(d -> isDesireIncomplete(d.getValue(), beliefEvaluations)).sorted((d1, d2) -> compareDesires(d1.getValue(), d2.getValue(), lastDesire != null ?
            lastDesire.getValue() :
            null)).collect(Collectors.toCollection(LinkedList::new));

        try {
            for (IdentifiedData<Desire> desire : orderedDesires) {
                Node goalPost = new Node(null, null, desire.getValue().getDesires(), 0);

                if (findPathDFS(goalPost, actions, beliefEvaluations)) {
                    if (goalPost.isLeafDead()) continue;

                    LinkedList<IdentifiedData<Action>> actionStack = new LinkedList<>();
                    Node currentNode = goalPost;
                    while (!currentNode.leaves.isEmpty()) {
                        currentNode.leaves.sort(Planners::compareNodes);
                        currentNode = currentNode.leaves.getFirst();
                        actionStack.addFirst(currentNode.action);
                    }
                    return new ActionPlan(desire, actionStack, currentNode.price);
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static boolean findPathDFS(Node parent, Set<IdentifiedData<Action>> actions, Map<IdentifiedData<Belief>, Boolean> evals) {
        SortedSet<IdentifiedData<Action>> sorted = new TreeSet<>((d1, d2) -> Planners.compareActions(d1.getValue(), d2.getValue()));
        sorted.addAll(actions);

        // No need to rerun this for every action, the previous iteration is already true
        //  This removes all queries that are already met
        HashSet<Query> required = new HashSet<>(parent.requiredEffects);
        required.removeIf(belief -> getBeliefResult(belief, evals));
        // Make a new Map of the State of the world that we expect
        for (IdentifiedData<Action> action : sorted) {
//            // Return early if all preconditions are met
            if (required.isEmpty()) {
                return true;
            }

            // Evaluate this action
            //  If the current prerequisites are met in any case by this action, go forward
            //  (This is done because of the Equals contract supported by Query)
            if (action.getValue().getPreconditions().stream().noneMatch(q -> hasOpposingQuery(q, required)) &&
                action.getValue().getEffects().stream().anyMatch(required::contains)) {

                // Mutate State now that we know this action works
                HashSet<Query> newRequired = new HashSet<>(required);

                // Update the map to properly
                Map<IdentifiedData<Belief>, Boolean> newEvals = new IdentityHashMap<>(evals);
                action.getValue().getEffects().forEach(q -> newEvals.put(q.getBelief(), q.getExpectedResult()));

                newRequired.removeAll(action.getValue().getEffects());
                newRequired.addAll(action.getValue().getPreconditions());


                Node newNode = new Node(parent, action, newRequired, parent.price + action.getValue().getPrice());

                if (findPathDFS(newNode, actions, newEvals)) {
                    parent.leaves.addFirst(newNode);
                    newRequired.removeAll(action.getValue().getPreconditions());
                }

                if (newRequired.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    // <---> Utility Functions <--->

    private static boolean isDesireIncomplete(Desire desire, Map<IdentifiedData<Belief>, Boolean> evaluations) {
        return !desire.getDesires().isEmpty() && desire.getDesires().stream().anyMatch(d -> !getBeliefResult(d, evaluations));
    }

    private static int compareDesires(Desire one, Desire two, @Nullable Desire recent) {
        double priority1 = one.getPriority() - (one == recent ? 0.01D : 0D);
        double priority2 = two.getPriority() - (two == recent ? 0.01D : 0D);
        return priority1 <= priority2 ? 1 : -1;
    }

    private static int compareActions(Action one, Action two) {
        return one.getPrice() <= two.getPrice() ? 1 : -1;
    }

    private static int compareNodes(Node one, Node two) {
        return one.price <= two.price ? 1 : -1;
    }

    private static boolean hasOpposingQuery(Query requested, HashSet<Query> set) {
        for (Query query : set) {
            if (requested.isOpposite(query)) {
                return true;
            }
        }
        return false;
    }
    private static boolean getBeliefResult(Query belief, Map<IdentifiedData<Belief>, Boolean> evaluations) {
        // Don't use getOrDefault, it will evaluate the Belief for the Default Value before checking the map existence
        if (!evaluations.containsKey(belief.getBelief())) {
            // Cache so we don't deal with evaluating the value AGAIN, as it can be potentially costly and not thread-safe.
            // Ideally, all Beliefs should be cached before planning.
            evaluations.put(belief.getBelief(), belief.getBelief().getValue().evaluate());
        }
        return belief.evaluate(evaluations.get(belief.getBelief()));
    }

    private static class Node {

        // This is here for following the tree during planning, for debug purposes
        //  I'll probably implement Object#toString for this.
        @Nullable
        @SuppressWarnings("FieldCanBeLocal")
        private final Node parent;
        @Nullable
        private final IdentifiedData<Action> action;
        private final Set<Query> requiredEffects;
        private final List<Node> leaves;

        private final double price;

        Node(@Nullable Node parent, @Nullable IdentifiedData<Action> action, Set<Query> requiredEffects, double price) {
            this.parent = parent;
            this.action = action;
            this.requiredEffects = requiredEffects;
            this.leaves = new ArrayList<>();
            this.price = price;
        }

        public boolean isLeafDead() {
            return leaves.isEmpty() && action == null;
        }

        @Override
        public String toString() {
            if (parent == null) {
                return  String.format("Node{id:Root,prereq:[%s]}", requiredEffects.stream().map(Query::toString).collect(Collectors.joining(",")));
            } else {
                assert action != null;
                return String.format("Node{id:%s,prereq:[%s]}", action.getIdentifier(), requiredEffects.stream().map(Query::toString).collect(Collectors.joining(",")));
            }
        }

    }
}
