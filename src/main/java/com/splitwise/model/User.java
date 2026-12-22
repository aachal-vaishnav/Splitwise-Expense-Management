package com.splitwise.model;

import com.splitwise.exception.SplitwiseException;
import com.splitwise.observer.Observer;
import com.splitwise.util.Money;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A person using the app. Concrete Observer in the Observer pattern.
 * Balance sign convention: positive = the other user owes ME, negative = I owe them.
 * These balances only track individual (non-group) expenses; group balances live in {@link Group}.
 */
public class User implements Observer {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();

    private final String userId;
    private final String name;
    private final String email;
    private final Map<String, BigDecimal> balances = new LinkedHashMap<>();

    public User(String name, String email) {
        if (name == null || name.isBlank()) {
            throw new SplitwiseException("User name must not be empty");
        }
        if (email == null || !email.contains("@")) {
            throw new SplitwiseException("Invalid email: " + email);
        }
        this.userId = "user" + NEXT_ID.incrementAndGet();
        this.name = name;
        this.email = email;
    }

    @Override
    public void update(String message) {
        System.out.println("[NOTIFICATION to " + name + "]: " + message);
    }

    public synchronized void updateBalance(String otherUserId, BigDecimal delta) {
        BigDecimal updated = balances.getOrDefault(otherUserId, Money.ZERO).add(delta);
        if (updated.signum() == 0) {
            balances.remove(otherUserId);
        } else {
            balances.put(otherUserId, updated);
        }
    }

    public synchronized BigDecimal getBalanceWith(String otherUserId) {
        return balances.getOrDefault(otherUserId, Money.ZERO);
    }

    public synchronized Map<String, BigDecimal> getBalances() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(balances));
    }

    /** Total this user owes to others. */
    public synchronized BigDecimal getTotalYouOwe() {
        return balances.values().stream().filter(b -> b.signum() < 0)
                .map(BigDecimal::negate).reduce(Money.ZERO, BigDecimal::add);
    }

    /** Total others owe to this user. */
    public synchronized BigDecimal getTotalOwedToYou() {
        return balances.values().stream().filter(b -> b.signum() > 0)
                .reduce(Money.ZERO, BigDecimal::add);
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
}
