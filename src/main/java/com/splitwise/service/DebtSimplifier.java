package com.splitwise.service;

import com.splitwise.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reduces the number of payments needed to settle a group.
 *
 * Approach: compute each person's net position, then repeatedly match the largest creditor with the
 * largest debtor (greedy). This always settles everyone correctly and is fast, but it is a heuristic:
 * finding the true minimum number of transactions is NP-hard, so in rare cases a smarter
 * (subset-sum based) algorithm could use fewer payments.
 *
 * Balance convention: balances[A][B] &gt; 0 means B owes A.
 */
public final class DebtSimplifier {
    private DebtSimplifier() {
    }

    public static Map<String, Map<String, BigDecimal>> simplify(Map<String, Map<String, BigDecimal>> balances) {
        // 1. Net position per person: positive = should receive, negative = should pay.
        Map<String, BigDecimal> net = new LinkedHashMap<>();
        balances.keySet().forEach(id -> net.put(id, Money.ZERO));
        for (Map.Entry<String, Map<String, BigDecimal>> row : balances.entrySet()) {
            for (Map.Entry<String, BigDecimal> cell : row.getValue().entrySet()) {
                BigDecimal amount = cell.getValue();
                if (amount.signum() > 0) { // count each pair once
                    net.merge(row.getKey(), amount, BigDecimal::add);
                    net.merge(cell.getKey(), amount.negate(), BigDecimal::add);
                }
            }
        }

        // 2. Split into creditors and debtors (store debts as positive amounts), largest first.
        List<Node> creditors = new ArrayList<>();
        List<Node> debtors = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> e : net.entrySet()) {
            if (e.getValue().signum() > 0) {
                creditors.add(new Node(e.getKey(), e.getValue()));
            } else if (e.getValue().signum() < 0) {
                debtors.add(new Node(e.getKey(), e.getValue().negate()));
            }
        }
        creditors.sort((a, b) -> b.amount.compareTo(a.amount));
        debtors.sort((a, b) -> b.amount.compareTo(a.amount));

        // 3. Greedy matching.
        Map<String, Map<String, BigDecimal>> result = new LinkedHashMap<>();
        balances.keySet().forEach(id -> result.put(id, new LinkedHashMap<>()));

        int i = 0;
        int j = 0;
        while (i < creditors.size() && j < debtors.size()) {
            Node creditor = creditors.get(i);
            Node debtor = debtors.get(j);
            BigDecimal settle = creditor.amount.min(debtor.amount);

            result.get(creditor.id).merge(debtor.id, settle, BigDecimal::add);
            result.get(debtor.id).merge(creditor.id, settle.negate(), BigDecimal::add);

            creditor.amount = creditor.amount.subtract(settle);
            debtor.amount = debtor.amount.subtract(settle);
            if (creditor.amount.signum() == 0) {
                i++;
            }
            if (debtor.amount.signum() == 0) {
                j++;
            }
        }
        return result;
    }

    private static final class Node {
        final String id;
        BigDecimal amount;

        Node(String id, BigDecimal amount) {
            this.id = id;
            this.amount = amount;
        }
    }
}
