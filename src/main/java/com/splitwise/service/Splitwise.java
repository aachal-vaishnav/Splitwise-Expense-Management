package com.splitwise.service;

import com.splitwise.exception.EntityNotFoundException;
import com.splitwise.exception.InvalidAmountException;
import com.splitwise.exception.InvalidSettlementException;
import com.splitwise.exception.InvalidSplitException;
import com.splitwise.factory.SplitFactory;
import com.splitwise.model.Expense;
import com.splitwise.model.Group;
import com.splitwise.model.Split;
import com.splitwise.model.SplitType;
import com.splitwise.model.User;
import com.splitwise.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Entry point of the application. Singleton (thread-safe, initialisation-on-demand holder)
 * and Facade (hides users, groups, expenses and settlements behind one simple API).
 */
public final class Splitwise {
    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final Map<String, Group> groups = new ConcurrentHashMap<>();
    private final Map<String, Expense> individualExpenses = new ConcurrentHashMap<>();

    private Splitwise() {
    }

    private static final class Holder {
        private static final Splitwise INSTANCE = new Splitwise();
    }

    public static Splitwise getInstance() {
        return Holder.INSTANCE;
    }

    // ---------------- users & groups ----------------

    public User createUser(String name, String email) {
        User user = new User(name, email);
        users.put(user.getUserId(), user);
        System.out.println("User created: " + name + " (ID: " + user.getUserId() + ")");
        return user;
    }

    public User getUser(String userId) {
        User user = users.get(userId);
        if (user == null) {
            throw new EntityNotFoundException("User not found: " + userId);
        }
        return user;
    }

    public Group createGroup(String name) {
        Group group = new Group(name);
        groups.put(group.getGroupId(), group);
        System.out.println("Group created: " + name + " (ID: " + group.getGroupId() + ")");
        return group;
    }

    public Group getGroup(String groupId) {
        Group group = groups.get(groupId);
        if (group == null) {
            throw new EntityNotFoundException("Group not found: " + groupId);
        }
        return group;
    }

    public void addUserToGroup(String userId, String groupId) {
        getGroup(groupId).addMember(getUser(userId));
    }

    public void removeUserFromGroup(String userId, String groupId) {
        Group group = getGroup(groupId);
        User user = getUser(userId);
        group.removeMember(userId);
        System.out.println(user.getName() + " successfully left " + group.getName());
    }

    // ---------------- group expenses ----------------

    public Expense addExpenseToGroup(String groupId, String description, BigDecimal amount, String paidByUserId,
                                     List<String> involvedUsers, SplitType splitType, List<BigDecimal> splitValues) {
        return getGroup(groupId).addExpense(description, amount, paidByUserId, involvedUsers, splitType, splitValues);
    }

    public Expense addExpenseToGroup(String groupId, String description, BigDecimal amount, String paidByUserId,
                                     List<String> involvedUsers, SplitType splitType) {
        return addExpenseToGroup(groupId, description, amount, paidByUserId, involvedUsers, splitType, new ArrayList<>());
    }

    public void settlePaymentInGroup(String groupId, String fromUserId, String toUserId, BigDecimal amount) {
        getGroup(groupId).settlePayment(fromUserId, toUserId, amount);
    }

    public void simplifyGroupDebts(String groupId) {
        getGroup(groupId).simplifyDebts();
    }

    public void showGroupBalances(String groupId) {
        getGroup(groupId).showBalances();
    }

    // ---------------- individual (non-group) expenses ----------------

    /**
     * {@code paidByUserId} pays {@code amount} for the two of them. The split is calculated over the pair
     * [payer, other] in that order (so for EXACT/PERCENTAGE, splitValues are [payer's share, other's share]),
     * and the other person owes only THEIR share - not the whole amount.
     */
    public Expense addIndividualExpense(String description, BigDecimal amount, String paidByUserId,
                                        String toUserId, SplitType splitType, List<BigDecimal> splitValues) {
        User payer = getUser(paidByUserId);
        User other = getUser(toUserId);
        if (paidByUserId.equals(toUserId)) {
            throw new InvalidSplitException("An individual expense needs two different users");
        }
        BigDecimal total = Money.normalize(amount);

        List<Split> splits = SplitFactory.getSplitStrategy(splitType)
                .calculateSplit(total, List.of(paidByUserId, toUserId), splitValues);
        Expense expense = new Expense(description, total, paidByUserId, splits);
        individualExpenses.put(expense.getExpenseId(), expense);

        BigDecimal otherShare = splits.stream()
                .filter(s -> s.getUserId().equals(toUserId))
                .map(Split::getAmount)
                .findFirst().orElse(Money.ZERO);
        payer.updateBalance(toUserId, otherShare);
        other.updateBalance(paidByUserId, otherShare.negate());

        System.out.println("Individual expense added: " + description + " (Rs " + Money.format(total)
                + ") paid by " + payer.getName() + ", " + other.getName() + "'s share: Rs " + Money.format(otherShare));
        return expense;
    }

    public Expense addIndividualExpense(String description, BigDecimal amount, String paidByUserId,
                                        String toUserId, SplitType splitType) {
        return addIndividualExpense(description, amount, paidByUserId, toUserId, splitType, new ArrayList<>());
    }

    public void settleIndividualPayment(String fromUserId, String toUserId, BigDecimal amount) {
        User from = getUser(fromUserId);
        User to = getUser(toUserId);
        BigDecimal payment = Money.normalize(amount);
        if (payment.signum() <= 0) {
            throw new InvalidAmountException("Settlement amount must be greater than zero");
        }
        if (fromUserId.equals(toUserId)) {
            throw new InvalidSettlementException("Cannot settle a payment with yourself");
        }
        BigDecimal outstanding = from.getBalanceWith(toUserId).negate(); // positive => from owes to
        if (outstanding.signum() < 0 || payment.compareTo(outstanding) > 0) {
            BigDecimal owed = outstanding.signum() < 0 ? Money.ZERO : outstanding;
            throw new InvalidSettlementException(from.getName() + " owes " + to.getName() + " only Rs "
                    + Money.format(owed) + ", cannot settle Rs " + Money.format(payment));
        }
        from.updateBalance(toUserId, payment);
        to.updateBalance(fromUserId, payment.negate());
        System.out.println(from.getName() + " settled Rs " + Money.format(payment) + " with " + to.getName());
    }

    public void showUserBalance(String userId) {
        User user = getUser(userId);
        System.out.println("\n=========== Balance for " + user.getName() + " ====================");
        System.out.println("Total you owe: Rs " + Money.format(user.getTotalYouOwe()));
        System.out.println("Total others owe you: Rs " + Money.format(user.getTotalOwedToYou()));
        System.out.println("Detailed balances:");
        for (Map.Entry<String, BigDecimal> balance : user.getBalances().entrySet()) {
            User other = getUser(balance.getKey());
            if (balance.getValue().signum() > 0) {
                System.out.println("  " + other.getName() + " owes you: Rs " + Money.format(balance.getValue()));
            } else {
                System.out.println("  You owe " + other.getName() + ": Rs " + Money.format(balance.getValue().negate()));
            }
        }
    }
}
