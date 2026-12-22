package com.splitwise.strategy;

import com.splitwise.model.Split;

import java.math.BigDecimal;
import java.util.List;

/**
 * Strategy pattern: how a total is divided among participants.
 * Implementations validate their inputs and always return splits that add up to exactly {@code totalAmount}.
 */
public interface SplitStrategy {
    List<Split> calculateSplit(BigDecimal totalAmount, List<String> userIds, List<BigDecimal> values);
}
