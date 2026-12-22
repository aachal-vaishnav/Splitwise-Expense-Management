package com.splitwise.model;

import java.math.BigDecimal;

/** One participant's share of an expense. Immutable. */
public final class Split {
    private final String userId;
    private final BigDecimal amount;

    public Split(String userId, BigDecimal amount) {
        this.userId = userId;
        this.amount = amount;
    }

    public String getUserId() {
        return userId;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
