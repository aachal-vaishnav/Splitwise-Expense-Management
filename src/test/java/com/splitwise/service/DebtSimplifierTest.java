package com.splitwise.service;

import com.splitwise.util.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DebtSimplifierTest {

    private static Map<String, Map<String, BigDecimal>> emptyBook(String... ids) {
        Map<String, Map<String, BigDecimal>> book = new HashMap<>();
        for (String id : ids) {
            book.put(id, new HashMap<>());
        }
        return book;
    }

    /** debtor owes creditor amount. */
    private static void owes(Map<String, Map<String, BigDecimal>> book, String debtor, String creditor, String amount) {
        BigDecimal value = Money.of(amount);
        book.get(creditor).merge(debtor, value, BigDecimal::add);
        book.get(debtor).merge(creditor, value.negate(), BigDecimal::add);
    }

    private static BigDecimal net(Map<String, Map<String, BigDecimal>> book, String id) {
        return book.get(id).values().stream().reduce(Money.ZERO, BigDecimal::add);
    }

    private static long paymentCount(Map<String, Map<String, BigDecimal>> book) {
        return book.values().stream().flatMap(row -> row.values().stream()).filter(v -> v.signum() > 0).count();
    }

    @Test
    void emptyBookStaysEmpty() {
        Map<String, Map<String, BigDecimal>> result = DebtSimplifier.simplify(emptyBook("a", "b"));
        assertEquals(0, paymentCount(result));
    }

    @Test
    void chainCollapsesIntoOnePayment() {
        Map<String, Map<String, BigDecimal>> book = emptyBook("a", "b", "c");
        owes(book, "b", "a", "100");
        owes(book, "c", "b", "100");

        Map<String, Map<String, BigDecimal>> result = DebtSimplifier.simplify(book);
        assertEquals(1, paymentCount(result));
        assertEquals(Money.of("100"), result.get("a").get("c"));
        assertEquals(Money.of("-100"), result.get("c").get("a"));
    }

    @Test
    void everyonesNetPositionIsPreserved() {
        Map<String, Map<String, BigDecimal>> book = emptyBook("a", "b", "c", "d");
        owes(book, "b", "a", "250.50");
        owes(book, "c", "a", "75.25");
        owes(book, "a", "d", "40");
        owes(book, "d", "b", "120.10");
        owes(book, "c", "d", "33.33");

        Map<String, Map<String, BigDecimal>> result = DebtSimplifier.simplify(book);
        for (String id : List.of("a", "b", "c", "d")) {
            assertEquals(net(book, id), net(result, id), "net position changed for " + id);
        }
        assertTrue(paymentCount(result) <= paymentCount(book));
    }

    @Test
    void resultIsSymmetric() {
        Map<String, Map<String, BigDecimal>> book = emptyBook("a", "b", "c");
        owes(book, "b", "a", "70");
        owes(book, "c", "a", "30");
        Map<String, Map<String, BigDecimal>> result = DebtSimplifier.simplify(book);
        result.forEach((x, row) -> row.forEach((y, amount) ->
                assertEquals(amount.negate(), result.get(y).get(x))));
    }
}
