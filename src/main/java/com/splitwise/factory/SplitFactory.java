package com.splitwise.factory;

import com.splitwise.exception.InvalidSplitException;
import com.splitwise.model.SplitType;
import com.splitwise.strategy.EqualSplit;
import com.splitwise.strategy.ExactSplit;
import com.splitwise.strategy.PercentageSplit;
import com.splitwise.strategy.SplitStrategy;

/** Factory pattern: picks the right SplitStrategy for a SplitType. */
public final class SplitFactory {
    private SplitFactory() {
    }

    public static SplitStrategy getSplitStrategy(SplitType type) {
        if (type == null) {
            throw new InvalidSplitException("Split type must not be null");
        }
        return switch (type) {
            case EQUAL -> new EqualSplit();
            case EXACT -> new ExactSplit();
            case PERCENTAGE -> new PercentageSplit();
        };
    }
}
