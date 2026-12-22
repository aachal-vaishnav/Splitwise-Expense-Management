package com.splitwise.model;

import com.splitwise.exception.InvalidSettlementException;
import com.splitwise.exception.InvalidSplitException;
import com.splitwise.exception.MembershipException;
import com.splitwise.exception.OutstandingBalanceException;
import com.splitwise.util.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GroupTest {
    private User a, b, c, outsider;
    private Group group;

    @BeforeEach
    void setUp() {
        a = new User("A", "a@x.com");
        b = new User("B", "b@x.com");
        c = new User("C", "c@x.com");
        outsider = new User("Z", "z@x.com");
        group = new Group("Trip");
        group.addMember(a);
        group.addMember(b);
        group.addMember(c);
    }

    private List<String> ids(User... users) {
        return java.util.Arrays.stream(users).map(User::getUserId).toList();
    }

    @Test
    void duplicateMemberIsRejected() {
        assertThrows(MembershipException.class, () -> group.addMember(a));
        assertEquals(3, group.getMembers().size());
    }

    @Test
    void equalExpenseCreatesBalancesOnBothSides() {
        group.addExpense("Lunch", Money.of("300"), a.getUserId(), ids(a, b, c), SplitType.EQUAL);
        assertEquals(Money.of("100"), group.getBalance(a.getUserId(), b.getUserId()));
        assertEquals(Money.of("-100"), group.getBalance(b.getUserId(), a.getUserId()));
        assertEquals(Money.of("100"), group.getBalance(a.getUserId(), c.getUserId()));
    }

    @Test
    void expenseWithNonMemberIsRejected() {
        assertThrows(MembershipException.class,
                () -> group.addExpense("Taxi", Money.of("90"), a.getUserId(), ids(a, outsider), SplitType.EQUAL));
        assertThrows(MembershipException.class,
                () -> group.addExpense("Taxi", Money.of("90"), outsider.getUserId(), ids(a, b), SplitType.EQUAL));
    }

    @Test
    void invalidSplitLeavesBalancesUntouched() {
        assertThrows(InvalidSplitException.class, () -> group.addExpense("Snacks", Money.of("100"), a.getUserId(),
                ids(a, b), SplitType.EXACT, List.of(Money.of("10"), Money.of("10"))));
        assertTrue(group.getUserBalances(a.getUserId()).isEmpty());
        assertTrue(group.getExpenses().isEmpty());
    }

    @Test
    void settlementClearsDebtExactly() {
        group.addExpense("Lunch", Money.of("200"), a.getUserId(), ids(a, b), SplitType.EQUAL);
        group.settlePayment(b.getUserId(), a.getUserId(), Money.of("100"));
        assertEquals(Money.ZERO, group.getBalance(a.getUserId(), b.getUserId()));
        assertTrue(group.getUserBalances(b.getUserId()).isEmpty());
    }

    @Test
    void partialSettlementReducesDebt() {
        group.addExpense("Lunch", Money.of("200"), a.getUserId(), ids(a, b), SplitType.EQUAL);
        group.settlePayment(b.getUserId(), a.getUserId(), Money.of("40"));
        assertEquals(Money.of("60"), group.getBalance(a.getUserId(), b.getUserId()));
    }

    @Test
    void cannotSettleMoreThanOwed() {
        group.addExpense("Lunch", Money.of("200"), a.getUserId(), ids(a, b), SplitType.EQUAL);
        assertThrows(InvalidSettlementException.class,
                () -> group.settlePayment(b.getUserId(), a.getUserId(), Money.of("100.01")));
        assertEquals(Money.of("100"), group.getBalance(a.getUserId(), b.getUserId()));
    }

    @Test
    void cannotSettleWhenNothingIsOwedOrDirectionIsWrong() {
        assertThrows(InvalidSettlementException.class,
                () -> group.settlePayment(b.getUserId(), c.getUserId(), Money.of("10")));
        group.addExpense("Lunch", Money.of("200"), a.getUserId(), ids(a, b), SplitType.EQUAL);
        // A is owed by B; A paying B is the wrong direction
        assertThrows(InvalidSettlementException.class,
                () -> group.settlePayment(a.getUserId(), b.getUserId(), Money.of("10")));
    }

    @Test
    void cannotSettleWithSelfOrZeroAmount() {
        assertThrows(InvalidSettlementException.class,
                () -> group.settlePayment(a.getUserId(), a.getUserId(), Money.of("10")));
        assertThrows(com.splitwise.exception.InvalidAmountException.class,
                () -> group.settlePayment(a.getUserId(), b.getUserId(), Money.ZERO));
    }

    @Test
    void memberWithOutstandingBalanceCannotLeave() {
        group.addExpense("Lunch", Money.of("200"), a.getUserId(), ids(a, b), SplitType.EQUAL);
        assertThrows(OutstandingBalanceException.class, () -> group.removeMember(b.getUserId()));
        assertTrue(group.isMember(b.getUserId()));

        group.settlePayment(b.getUserId(), a.getUserId(), Money.of("100"));
        group.removeMember(b.getUserId());
        assertFalse(group.isMember(b.getUserId()));
    }

    @Test
    void simplifyCollapsesChainOfDebts() {
        // B owes A 100, C owes B 100  ->  C owes A 100, B is out of the picture
        group.addExpense("E1", Money.of("200"), a.getUserId(), ids(a, b), SplitType.EQUAL);
        group.addExpense("E2", Money.of("200"), b.getUserId(), ids(b, c), SplitType.EQUAL);
        group.simplifyDebts();

        assertEquals(Money.of("100"), group.getBalance(a.getUserId(), c.getUserId()));
        assertTrue(group.getUserBalances(b.getUserId()).isEmpty());
    }
}
