package com.splitwise.model;

import com.splitwise.exception.InvalidAmountException;
import com.splitwise.exception.InvalidSettlementException;
import com.splitwise.exception.InvalidSplitException;
import com.splitwise.exception.MembershipException;
import com.splitwise.exception.OutstandingBalanceException;
import com.splitwise.exception.SplitwiseException;
import com.splitwise.factory.SplitFactory;
import com.splitwise.observer.Observer;
import com.splitwise.service.DebtSimplifier;
import com.splitwise.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A group of users who share expenses. Concrete Observable: members are notified of new expenses/settlements.
 * Balance convention: balances[A][B] &gt; 0 means B owes A; balances[B][A] is always the exact negative.
 */
public class Group {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();

    private final String groupId;
    private final String name;
    private final Map<String, User> members = new LinkedHashMap<>();
    private final Map<String, Expense> expenses = new LinkedHashMap<>();
    private Map<String, Map<String, BigDecimal>> balances = new LinkedHashMap<>();

    public Group(String name) {
        if (name == null || name.isBlank()) {
            throw new SplitwiseException("Group name must not be empty");
        }
        this.groupId = "group" + NEXT_ID.incrementAndGet();
        this.name = name;
    }

    // ---------------- membership ----------------

    public synchronized void addMember(User user) {
        if (user == null) {
            throw new MembershipException("User must not be null");
        }
        if (members.containsKey(user.getUserId())) {
            throw new MembershipException(user.getName() + " is already a member of " + name);
        }
        members.put(user.getUserId(), user);
        balances.put(user.getUserId(), new LinkedHashMap<>());
        System.out.println(user.getName() + " added to group " + name);
    }

    public synchronized void removeMember(String userId) {
        requireMember(userId);
        if (hasOutstandingBalance(userId)) {
            throw new OutstandingBalanceException(
                    members.get(userId).getName() + " cannot leave " + name + " without clearing balances");
        }
        members.remove(userId);
        balances.remove(userId);
        for (Map<String, BigDecimal> row : balances.values()) {
            row.remove(userId);
        }
    }

    public synchronized boolean isMember(String userId) {
        return members.containsKey(userId);
    }

    public synchronized boolean hasOutstandingBalance(String userId) {
        requireMember(userId);
        return !balances.get(userId).isEmpty();
    }

    public synchronized List<User> getMembers() {
        return Collections.unmodifiableList(new ArrayList<>(members.values()));
    }

    public void notifyMembers(String message) {
        for (Observer observer : getMembers()) {
            observer.update(message);
        }
    }

    // ---------------- expenses ----------------

    public synchronized Expense addExpense(String description, BigDecimal amount, String paidByUserId,
                                           List<String> involvedUsers, SplitType splitType,
                                           List<BigDecimal> splitValues) {
        requireMember(paidByUserId);
        if (involvedUsers == null || involvedUsers.isEmpty()) {
            throw new InvalidSplitException("At least one participant is required");
        }
        for (String userId : involvedUsers) {
            requireMember(userId);
        }
        BigDecimal total = Money.normalize(amount);

        // Everything is validated before any state changes, so a bad request leaves balances untouched.
        List<Split> splits = SplitFactory.getSplitStrategy(splitType)
                .calculateSplit(total, involvedUsers, splitValues);
        Expense expense = new Expense(description, total, paidByUserId, splits, groupId);
        expenses.put(expense.getExpenseId(), expense);

        for (Split split : splits) {
            if (!split.getUserId().equals(paidByUserId)) {
                adjust(paidByUserId, split.getUserId(), split.getAmount());
            }
        }

        System.out.println("\n=========== Sending Notifications ====================");
        notifyMembers("New expense added: " + description + " (Rs " + Money.format(total) + ")");

        System.out.println("\n=========== Expense Message ====================");
        System.out.println("Expense added to " + name + ": " + description + " (Rs " + Money.format(total)
                + ") paid by " + nameOf(paidByUserId) + ". Shares:");
        for (Split split : splits) {
            System.out.println("  " + nameOf(split.getUserId()) + " : Rs " + Money.format(split.getAmount()));
        }
        return expense;
    }

    public Expense addExpense(String description, BigDecimal amount, String paidByUserId,
                              List<String> involvedUsers, SplitType splitType) {
        return addExpense(description, amount, paidByUserId, involvedUsers, splitType, new ArrayList<>());
    }

    /**
     * Records that {@code fromUserId} paid {@code toUserId}. The payment may not exceed what
     * {@code fromUserId} currently owes {@code toUserId}.
     */
    public synchronized void settlePayment(String fromUserId, String toUserId, BigDecimal amount) {
        requireMember(fromUserId);
        requireMember(toUserId);
        BigDecimal payment = Money.normalize(amount);
        if (payment.signum() <= 0) {
            throw new InvalidAmountException("Settlement amount must be greater than zero");
        }
        if (fromUserId.equals(toUserId)) {
            throw new InvalidSettlementException("Cannot settle a payment with yourself");
        }

        BigDecimal owed = getBalance(toUserId, fromUserId); // positive => from owes to
        BigDecimal outstanding = owed.signum() > 0 ? owed : Money.ZERO;
        if (payment.compareTo(outstanding) > 0) {
            throw new InvalidSettlementException(nameOf(fromUserId) + " owes " + nameOf(toUserId) + " only Rs "
                    + Money.format(outstanding) + ", cannot settle Rs " + Money.format(payment));
        }

        adjust(toUserId, fromUserId, payment.negate());

        notifyMembers("Settlement: " + nameOf(fromUserId) + " paid " + nameOf(toUserId) + " Rs " + Money.format(payment));
        System.out.println("Settlement in " + name + ": " + nameOf(fromUserId) + " settled Rs "
                + Money.format(payment) + " with " + nameOf(toUserId));
    }

    public synchronized void simplifyDebts() {
        balances = DebtSimplifier.simplify(balances);
        System.out.println("\nDebts have been simplified for group: " + name);
    }

    // ---------------- queries ----------------

    /** Positive => {@code otherUserId} owes {@code userId}; negative => {@code userId} owes them. */
    public synchronized BigDecimal getBalance(String userId, String otherUserId) {
        requireMember(userId);
        requireMember(otherUserId);
        return balances.get(userId).getOrDefault(otherUserId, Money.ZERO);
    }

    public synchronized Map<String, BigDecimal> getUserBalances(String userId) {
        requireMember(userId);
        return Collections.unmodifiableMap(new HashMap<>(balances.get(userId)));
    }

    public synchronized void showBalances() {
        System.out.println("\n=== Group Balances for " + name + " ===");
        for (Map.Entry<String, Map<String, BigDecimal>> row : balances.entrySet()) {
            String me = nameOf(row.getKey());
            System.out.println(me + "'s balances in group:");
            if (row.getValue().isEmpty()) {
                System.out.println("  No outstanding balances");
                continue;
            }
            for (Map.Entry<String, BigDecimal> cell : row.getValue().entrySet()) {
                String other = nameOf(cell.getKey());
                if (cell.getValue().signum() > 0) {
                    System.out.println("  " + other + " owes " + me + ": Rs " + Money.format(cell.getValue()));
                } else {
                    System.out.println("  " + me + " owes " + other + ": Rs " + Money.format(cell.getValue().negate()));
                }
            }
        }
    }

    // ---------------- helpers ----------------

    /** debtor owes creditor {@code amount} more (a negative amount reduces the debt). Keeps both sides in sync. */
    private void adjust(String creditorId, String debtorId, BigDecimal amount) {
        BigDecimal updated = balances.get(creditorId).getOrDefault(debtorId, Money.ZERO).add(amount);
        store(balances.get(creditorId), debtorId, updated);
        store(balances.get(debtorId), creditorId, updated.negate());
    }

    private static void store(Map<String, BigDecimal> row, String key, BigDecimal value) {
        if (value.signum() == 0) {
            row.remove(key);
        } else {
            row.put(key, value);
        }
    }

    private void requireMember(String userId) {
        if (!members.containsKey(userId)) {
            throw new MembershipException("User " + userId + " is not a member of group " + name);
        }
    }

    private String nameOf(String userId) {
        return members.get(userId).getName();
    }

    public String getGroupId() { return groupId; }
    public String getName() { return name; }
    public synchronized List<Expense> getExpenses() {
        return Collections.unmodifiableList(new ArrayList<>(expenses.values()));
    }
}
