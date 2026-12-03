package org.warnickwar.sentiencelib.api.core.beliefs;

import java.util.function.UnaryOperator;

public enum QueryTransform {
    TRUE(b -> b == true, true),
    FALSE(b -> b == false, false);

    private final UnaryOperator<Boolean> transformer;
    // This value is used to determine how the state during Agent Planning mutates
    private final boolean expectedResult;

    QueryTransform(UnaryOperator<Boolean> transformer, boolean expectedResult) {
        this.transformer = transformer;
        this.expectedResult = expectedResult;
    }

    boolean getExpectedResult() {
        return expectedResult;
    }

    boolean apply(boolean original) {
        return transformer.apply(original);
    }

    @Override
    public String toString() {
        return this.name();
    }
}
