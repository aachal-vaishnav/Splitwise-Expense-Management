package com.splitwise.strategy;

import com.splitwise.exception.InvalidAmountException;
import com.splitwise.exception.InvalidSplitException;
import com.splitwise.factory.SplitFactory;
import com.splitwise.model.Split;
import com.splitwise.model.SplitType;
import com.splitwise.util.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SplitStrategyTest {
    private static final List<String> THREE = List.of("a", "b", "c");

    private static BigDecimal sum(List<Split> splits) {
        return splits.stream().map(Split::getAmount).reduce(Money.ZERO, BigDecimal::add);
    }

    @Test
    void equalSplitHandsOutLeftoverPaiseSoTotalIsExact() {
        List<Split> splits = new EqualSplit().calculateSplit(Money.of("100"), THREE, List.of());
        assertEquals(Money.of("33.34"), splits.get(0).getAmount());
        assertEquals(Money.of("33.33"), splits.get(1).getAmount());
        assertEquals(Money.of("33.33"), splits.get(2).getAmount());
        assertEquals(Money.of("100"), sum(splits));
    }

    @Test
    void equalSplitEvenAmount() {
        List<Split> splits = new EqualSplit().calculateSplit(Money.of("800"), List.of("a", "b", "c", "d"), List.of());
        splits.forEach(s -> assertEquals(Money.of("200"), s.getAmount()));
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(InvalidAmountException.class, () -> new EqualSplit().calculateSplit(Money.ZERO, THREE, List.of()));
        assertThrows(InvalidAmountException.class, () -> new EqualSplit().calculateSplit(Money.of("-5"), THREE, List.of()));
    }

    @Test
    void rejectsMoreThanTwoDecimalPlaces() {
        assertThrows(InvalidAmountException.class, () -> Money.of("10.555"));
    }

    @Test
    void rejectsEmptyAndDuplicateParticipants() {
        assertThrows(InvalidSplitException.class, () -> new EqualSplit().calculateSplit(Money.of("10"), List.of(), List.of()));
        assertThrows(InvalidSplitException.class, () -> new EqualSplit().calculateSplit(Money.of("10"), List.of("a", "a"), List.of()));
    }

    @Test
    void exactSplitAcceptsMatchingAmounts() {
        List<Split> splits = new ExactSplit().calculateSplit(Money.of("700"), List.of("a", "b", "c"),
                List.of(Money.of("200"), Money.of("300"), Money.of("200")));
        assertEquals(Money.of("700"), sum(splits));
    }

    @Test
    void exactSplitMustAddUpToTotal() {
        assertThrows(InvalidSplitException.class, () -> new ExactSplit().calculateSplit(Money.of("700"), THREE,
                List.of(Money.of("200"), Money.of("300"), Money.of("100"))));
    }

    @Test
    void exactSplitRejectsNegativeAndCountMismatch() {
        assertThrows(InvalidSplitException.class, () -> new ExactSplit().calculateSplit(Money.of("100"), THREE,
                List.of(Money.of("150"), Money.of("-50"), Money.of("0"))));
        assertThrows(InvalidSplitException.class, () -> new ExactSplit().calculateSplit(Money.of("100"), THREE,
                List.of(Money.of("50"), Money.of("50"))));
        assertThrows(InvalidSplitException.class, () -> new ExactSplit().calculateSplit(Money.of("100"), THREE, List.of()));
    }

    @Test
    void percentageSplitComputesShares() {
        List<Split> splits = new PercentageSplit().calculateSplit(Money.of("1000"), THREE,
                List.of(new BigDecimal("50"), new BigDecimal("30"), new BigDecimal("20")));
        assertEquals(Money.of("500"), splits.get(0).getAmount());
        assertEquals(Money.of("300"), splits.get(1).getAmount());
        assertEquals(Money.of("200"), splits.get(2).getAmount());
    }

    @Test
    void percentageSplitStillAddsUpExactlyWhenRoundingIsNeeded() {
        List<Split> splits = new PercentageSplit().calculateSplit(Money.of("100.01"), THREE,
                List.of(new BigDecimal("33.33"), new BigDecimal("33.33"), new BigDecimal("33.34")));
        assertEquals(Money.of("100.01"), sum(splits));
    }

    @Test
    void percentageMustAddUpTo100AndBeNonNegative() {
        assertThrows(InvalidSplitException.class, () -> new PercentageSplit().calculateSplit(Money.of("100"), THREE,
                List.of(new BigDecimal("50"), new BigDecimal("30"), new BigDecimal("10"))));
        assertThrows(InvalidSplitException.class, () -> new PercentageSplit().calculateSplit(Money.of("100"), THREE,
                List.of(new BigDecimal("120"), new BigDecimal("-10"), new BigDecimal("-10"))));
    }

    @Test
    void factoryReturnsMatchingStrategy() {
        assertInstanceOf(EqualSplit.class, SplitFactory.getSplitStrategy(SplitType.EQUAL));
        assertInstanceOf(ExactSplit.class, SplitFactory.getSplitStrategy(SplitType.EXACT));
        assertInstanceOf(PercentageSplit.class, SplitFactory.getSplitStrategy(SplitType.PERCENTAGE));
        assertThrows(InvalidSplitException.class, () -> SplitFactory.getSplitStrategy(null));
    }
}
