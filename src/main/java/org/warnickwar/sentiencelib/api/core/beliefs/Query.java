package org.warnickwar.sentiencelib.api.core.beliefs;

import com.google.common.base.Objects;
import org.warnickwar.sentiencelib.api.core.identifier.IdentifiedData;

public final class Query {

    private final IdentifiedData<Belief> original;
    private QueryTransform transformer;

    Query(final IdentifiedData<Belief> original, QueryTransform transformer) {
        this.original = original;
        this.transformer = transformer;
    }

    public IdentifiedData<Belief> getBelief() {
        return original;
    }

    public boolean getExpectedResult() {
        return transformer.getExpectedResult();
    }

    public boolean isOpposite(Query other) {
        return other.original.equals(original) && transformer.getExpectedResult() != other.transformer.getExpectedResult();
    }

    public boolean evaluate() {
        return evaluate(original.getValue().evaluate());
    }

    public boolean evaluate(boolean value) {
        return transformer.apply(value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(original.getValue().hashCode(), transformer);
    }

    @Override
    public String toString() {
        return "Query{belief:\""+original.getIdentifier()+"\",operation:\""+transformer+"\"}";
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null || obj.getClass() != Query.class) return false;
        return Objects.equal(this.original, ((Query) obj).original) && Objects.equal(this.transformer, ((Query) obj).transformer);
    }

    public static Query.Configure configure(IdentifiedData<Belief> belief) {
        return new Configure(new Query(belief, QueryTransform.TRUE));
    }

    public static class Configure {
        private final Query query;

        private Configure(Query query) {
            this.query = query;
        }

        public Query withOperation(QueryTransform transformer) {
            query.transformer = transformer;
            return query;
        }
    }
}
