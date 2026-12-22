package com.splitwise.util;

import com.splitwise.exception.InvalidAmountException;

import java.math.BigDecimal;

/**
 * Helper for monetary values. All amounts are BigDecimal with exactly 2 decimal places
 * (paise), so comparisons and sums are exact and no epsilon checks are needed.
 */
public final class Money {
    public static final int SCALE = 2;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE);
    public static final BigDecimal ONE_PAISA = new BigDecimal("0.01");
    public static final BigDecimal HUNDRED = new BigDecimal("100");

    private Money() {
    }

    public static BigDecimal of(String value) {
        try {
            return normalize(new BigDecimal(value));
        } catch (NumberFormatException | NullPointerException e) {
            throw new InvalidAmountException("Not a valid amount: " + value);
        }
    }

    public static BigDecimal of(double value) {
        return normalize(BigDecimal.valueOf(value));
    }

    /** Forces scale 2; rejects values with more than 2 significant decimals instead of silently rounding. */
    public static BigDecimal normalize(BigDecimal value) {
        if (value == null) {
            throw new InvalidAmountException("Amount must not be null");
        }
        try {
            return value.setScale(SCALE);
        } catch (ArithmeticException e) {
            throw new InvalidAmountException("Amount cannot have more than 2 decimal places: " + value.toPlainString());
        }
    }

    public static String format(BigDecimal value) {
        return value.toPlainString();
    }
}
