package com.splitwise.strategy;

import com.splitwise.exception.InvalidSplitException;
import com.splitwise.model.Split;
import com.splitwise.util.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class PercentageSplit implements SplitStrategy {
    /**
     * Each share is rounded down to whole paise; the paise lost to rounding are then handed out one each
     * to the first participants so the shares add up to the total exactly.
     */
    @Override
    public List<Split> calculateSplit(BigDecimal totalAmount, List<String> userIds, List<BigDecimal> values) {
        BigDecimal total = SplitValidator.validateCommon(totalAmount, userIds);
        SplitValidator.validateValues(userIds, values);

        BigDecimal percentSum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (percentSum.compareTo(Money.HUNDRED) != 0) {
            throw new InvalidSplitException("Percentages must add up to 100 but add up to " + percentSum.toPlainString());
        }

        List<BigDecimal> shares = new ArrayList<>();
        BigDecimal allocated = Money.ZERO;
        for (BigDecimal percent : values) {
            BigDecimal share = total.multiply(percent).divide(Money.HUNDRED, Money.SCALE, RoundingMode.DOWN);
            shares.add(share);
            allocated = allocated.add(share);
        }

        int leftoverPaise = total.subtract(allocated).movePointRight(Money.SCALE).intValueExact();
        List<Split> splits = new ArrayList<>();
        for (int i = 0; i < userIds.size(); i++) {
            BigDecimal share = i < leftoverPaise ? shares.get(i).add(Money.ONE_PAISA) : shares.get(i);
            splits.add(new Split(userIds.get(i), share));
        }
        return splits;
    }
}
