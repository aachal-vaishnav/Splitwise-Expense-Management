package com.splitwise.strategy;

import com.splitwise.exception.InvalidSplitException;
import com.splitwise.model.Split;
import com.splitwise.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ExactSplit implements SplitStrategy {
    @Override
    public List<Split> calculateSplit(BigDecimal totalAmount, List<String> userIds, List<BigDecimal> values) {
        BigDecimal total = SplitValidator.validateCommon(totalAmount, userIds);
        SplitValidator.validateValues(userIds, values);

        BigDecimal sum = Money.ZERO;
        List<Split> splits = new ArrayList<>();
        for (int i = 0; i < userIds.size(); i++) {
            BigDecimal amount = Money.normalize(values.get(i));
            sum = sum.add(amount);
            splits.add(new Split(userIds.get(i), amount));
        }
        if (sum.compareTo(total) != 0) {
            throw new InvalidSplitException("Exact amounts add up to " + Money.format(sum)
                    + " but the expense total is " + Money.format(total));
        }
        return splits;
    }
}
