package org.warnickwar.sentiencelib.api.core.planning;

import org.warnickwar.sentiencelib.api.core.Belief;
import org.warnickwar.sentiencelib.api.core.Desire;
import org.warnickwar.sentiencelib.api.core.actions.Action;
import org.warnickwar.sentiencelib.api.core.actions.ActionPlan;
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
                    return new ActionPlan(desire, actionStack, goalPost.appeal);
                }
            }
        } catch (Exception ignored) {

        }


        return null;
    }

    private static boolean findPathDFS(Node parent, Set<IdentifiedData<Action>> actions, Map<IdentifiedData<Belief>, Boolean> evals) {
        SortedSet<IdentifiedData<Action>> sorted = new TreeSet<>((d1, d2) -> Planners.compareActions(d1.getValue(), d2.getValue()));
        sorted.addAll(actions);
        // No need to rerun this for every action, the previous iteration is already true
        HashSet<IdentifiedData<Belief>> originalRequired = new HashSet<>(parent.requiredEffects);
        originalRequired.removeIf(belief -> getBeliefResult(belief, evals));
        for (IdentifiedData<Action> action : sorted) {
            HashSet<IdentifiedData<Belief>> required = new HashSet<>(parent.requiredEffects);
            required.removeIf(belief -> getBeliefResult(belief, evals));

            // Return early if all preconditions are met
            if (required.isEmpty()) {
                return true;
            }

            // Evaluate this action
            if (action.getValue().getEffects().stream().anyMatch(required::contains)) {
                HashSet<IdentifiedData<Belief>> newRequired = new HashSet<>(required);
                newRequired.removeAll(action.getValue().getEffects());
                newRequired.addAll(action.getValue().getPreconditions());

                Node newNode = new Node(parent, action, newRequired, parent.appeal + action.getValue().getPrice());

                if (findPathDFS(newNode, actions, evals)) {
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
        return one.getPrice() <= two.getPrice() ? -1 : 1;
    }

    private static int compareNodes(Node one, Node two) {
        return one.appeal <= two.appeal ? -1 : 1;
    }

    private static boolean getBeliefResult(IdentifiedData<Belief> belief, Map<IdentifiedData<Belief>, Boolean> evaluations) {
        // Don't use getOrDefault, it will evaluate the Belief for the Default Value before checking the map existence
        if (!evaluations.containsKey(belief)) {
            // Cache so we don't deal with evaluating the value AGAIN, as it can be potentially costly and not thread-safe.
            // Ideally, all Beliefs should be cached before planning.
            evaluations.put(belief, belief.getValue().evaluate());
        }
        return evaluations.get(belief);
    }

    private static class Node {

        // TODO: Why is this here?
        @Nullable
        @SuppressWarnings("FieldCanBeLocal")
        private final Node parent;
        @Nullable
        private final IdentifiedData<Action> action;
        private final Set<IdentifiedData<Belief>> requiredEffects;
        private final List<Node> leaves;

        private final double appeal;

        public Node(@Nullable Node parent, @Nullable IdentifiedData<Action> action, Set<IdentifiedData<Belief>> requiredEffects, double appeal) {
            this.parent = parent;
            this.action = action;
            this.requiredEffects = requiredEffects;
            this.leaves = new ArrayList<>();
            this.appeal = appeal;
        }

        public boolean isLeafDead() {
            return leaves.isEmpty() && action == null;
        }
    }
}
