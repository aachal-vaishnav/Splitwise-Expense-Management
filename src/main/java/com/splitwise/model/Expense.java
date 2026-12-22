package com.splitwise.model;

import com.splitwise.exception.InvalidAmountException;
import com.splitwise.exception.InvalidSplitException;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Immutable record of who paid how much and how it was split. */
public final class Expense {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();

    private final String expenseId;
    private final String description;
    private final BigDecimal totalAmount;
    private final String paidByUserId;
    private final List<Split> splits;
    private final String groupId;

    public Expense(String description, BigDecimal totalAmount, String paidByUserId,
                   List<Split> splits, String groupId) {
        if (description == null || description.isBlank()) {
            throw new InvalidSplitException("Expense description must not be empty");
        }
        if (totalAmount == null || totalAmount.signum() <= 0) {
            throw new InvalidAmountException("Expense amount must be greater than zero");
        }
        this.expenseId = "expense" + NEXT_ID.incrementAndGet();
        this.description = description;
        this.totalAmount = totalAmount;
        this.paidByUserId = paidByUserId;
        this.splits = Collections.unmodifiableList(splits);
        this.groupId = groupId;
    }

    /** Individual (non-group) expense. */
    public Expense(String description, BigDecimal totalAmount, String paidByUserId, List<Split> splits) {
        this(description, totalAmount, paidByUserId, splits, "");
    }

    public String getExpenseId() { return expenseId; }
    public String getDescription() { return description; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getPaidByUserId() { return paidByUserId; }
    public List<Split> getSplits() { return splits; }
    public String getGroupId() { return groupId; }
}
