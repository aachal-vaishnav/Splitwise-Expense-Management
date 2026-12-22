package com.splitwise.strategy;

import com.splitwise.exception.InvalidAmountException;
import com.splitwise.exception.InvalidSplitException;
import com.splitwise.util.Money;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;

/** Shared validation rules for all split strategies. */
final class SplitValidator {
    private SplitValidator() {
    }

    /** Validates total and participants; returns the total normalised to 2 decimals. */
    static BigDecimal validateCommon(BigDecimal total, List<String> userIds) {
        BigDecimal normalised = Money.normalize(total);
        if (normalised.signum() <= 0) {
            throw new InvalidAmountException("Amount must be greater than zero");
        }
        if (userIds == null || userIds.isEmpty()) {
            throw new InvalidSplitException("At least one participant is required");
        }
        if (new HashSet<>(userIds).size() != userIds.size()) {
            throw new InvalidSplitException("Duplicate participants in split");
        }
        return normalised;
    }

    /** Values (amounts or percentages) must match participants one-to-one and be non-negative. */
    static void validateValues(List<String> userIds, List<BigDecimal> values) {
        if (values == null || values.size() != userIds.size()) {
            throw new InvalidSplitException("Number of split values must match number of participants");
        }
        for (BigDecimal v : values) {
            if (v == null || v.signum() < 0) {
                throw new InvalidSplitException("Split values must not be negative");
            }
        }
    }
}
