package com.splitwise.service;

import com.splitwise.exception.EntityNotFoundException;
import com.splitwise.exception.InvalidSettlementException;
import com.splitwise.exception.InvalidSplitException;
import com.splitwise.model.SplitType;
import com.splitwise.model.User;
import com.splitwise.util.Money;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SplitwiseTest {
    private final Splitwise app = Splitwise.getInstance();

    @Test
    void singletonReturnsSameInstance() {
        assertSame(Splitwise.getInstance(), Splitwise.getInstance());
    }

    @Test
    void individualEqualExpenseOnlyChargesOtherPersonsShare() {
        User rohit = app.createUser("Rohit", "rohit@x.com");
        User saurav = app.createUser("Saurav", "saurav@x.com");

        app.addIndividualExpense("Coffee", Money.of("40"), rohit.getUserId(), saurav.getUserId(), SplitType.EQUAL);

        assertEquals(Money.of("20"), rohit.getBalanceWith(saurav.getUserId()));
        assertEquals(Money.of("-20"), saurav.getBalanceWith(rohit.getUserId()));
        assertEquals(Money.of("20"), rohit.getTotalOwedToYou());
        assertEquals(Money.of("20"), saurav.getTotalYouOwe());
    }

    @Test
    void individualExactSplitUsesPayersAndOthersShare() {
        User p = app.createUser("P", "p@x.com");
        User q = app.createUser("Q", "q@x.com");
        // values are [payer, other]
        app.addIndividualExpense("Cab", Money.of("100"), p.getUserId(), q.getUserId(), SplitType.EXACT,
                List.of(Money.of("70"), Money.of("30")));
        assertEquals(Money.of("30"), p.getBalanceWith(q.getUserId()));
    }

    @Test
    void individualSettlementCannotExceedDebt() {
        User p = app.createUser("P2", "p2@x.com");
        User q = app.createUser("Q2", "q2@x.com");
        app.addIndividualExpense("Tea", Money.of("50"), p.getUserId(), q.getUserId(), SplitType.EQUAL);

        assertThrows(InvalidSettlementException.class,
                () -> app.settleIndividualPayment(q.getUserId(), p.getUserId(), Money.of("25.01")));
        app.settleIndividualPayment(q.getUserId(), p.getUserId(), Money.of("25"));
        assertEquals(Money.ZERO, p.getBalanceWith(q.getUserId()));
        assertTrue(q.getBalances().isEmpty());
    }

    @Test
    void individualExpenseNeedsTwoDifferentUsers() {
        User p = app.createUser("Solo", "solo@x.com");
        assertThrows(InvalidSplitException.class,
                () -> app.addIndividualExpense("X", Money.of("10"), p.getUserId(), p.getUserId(), SplitType.EQUAL));
    }

    @Test
    void unknownUserOrGroupThrows() {
        assertThrows(EntityNotFoundException.class, () -> app.getUser("nope"));
        assertThrows(EntityNotFoundException.class, () -> app.getGroup("nope"));
    }
}
