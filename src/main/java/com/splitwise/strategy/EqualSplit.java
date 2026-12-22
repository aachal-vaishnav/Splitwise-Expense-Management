package com.splitwise.strategy;

import com.splitwise.model.Split;
import com.splitwise.util.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class EqualSplit implements SplitStrategy {
    /**
     * Divides in whole paise. Any leftover paise (e.g. 100.00 / 3) are handed out one each to the first
     * participants, so the shares always add up to the total exactly: 33.34 + 33.33 + 33.33.
     */
    @Override
    public List<Split> calculateSplit(BigDecimal totalAmount, List<String> userIds, List<BigDecimal> values) {
        BigDecimal total = SplitValidator.validateCommon(totalAmount, userIds);
        BigDecimal count = BigDecimal.valueOf(userIds.size());

        BigDecimal base = total.divide(count, Money.SCALE, RoundingMode.DOWN);
        int leftoverPaise = total.subtract(base.multiply(count)).movePointRight(Money.SCALE).intValueExact();

        List<Split> splits = new ArrayList<>();
        for (int i = 0; i < userIds.size(); i++) {
            BigDecimal share = i < leftoverPaise ? base.add(Money.ONE_PAISA) : base;
            splits.add(new Split(userIds.get(i), share));
        }
        return splits;
    }
}
