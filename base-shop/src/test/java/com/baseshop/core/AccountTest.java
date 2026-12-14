package com.baseshop.core;

import com.baseshop.core.Account.Sale;
import com.baseshop.core.Account.Status;
import com.baseshop.core.Account.UndoResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AccountTest {
    @Test
    void saleAddsMoney() {
        Account<String> a = new Account<>();
        a.recordSale("sword", 250);
        assertEquals(250, a.balance());
        assertEquals("sword", a.sales().get(0).stack());
    }

    @Test
    void keepsTheNewestTwentySales() {
        Account<String> a = new Account<>();
        for (int i = 0; i < 21; i++) a.recordSale("s" + i, 1);
        assertEquals(Account.HISTORY, a.sales().size());
        assertEquals("s20", a.sales().get(0).stack());
        assertEquals("s1", a.sales().get(19).stack());
        assertEquals(21, a.balance());
    }

    @Test
    void undoGivesTheExactStackBackAndTakesTheMoney() {
        Account<Object> a = new Account<>();
        Object stack = new Object();
        Sale<Object> s = a.recordSale(stack, 300);
        UndoResult<Object> r = a.undo(s.id());
        assertEquals(Status.OK, r.status());
        assertSame(stack, r.stack());
        assertEquals(0, a.balance());
        assertTrue(a.sales().isEmpty());
    }

    @Test
    void undoIsRefusedWhenTheMoneyIsSpent() {
        Account<String> a = new Account<>();
        Sale<String> s = a.recordSale("sword", 300);
        assertTrue(a.spend(200));
        UndoResult<String> r = a.undo(s.id());
        assertEquals(Status.TOO_POOR, r.status());
        assertNull(r.stack());
        assertEquals(100, a.balance());
        assertEquals(1, a.sales().size());
    }

    @Test
    void undoTwiceIsNotFound() {
        Account<String> a = new Account<>();
        Sale<String> s = a.recordSale("sword", 300);
        a.undo(s.id());
        assertEquals(Status.NOT_FOUND, a.undo(s.id()).status());
    }

    @Test
    void cannotSpendMoreThanTheBalance() {
        Account<String> a = new Account<>();
        a.add(100);
        assertFalse(a.spend(101));
        assertEquals(100, a.balance());
    }

    @Test
    void idsKeepIncreasingAfterAReload() {
        Account<String> a = new Account<>();
        Sale<String> s = a.recordSale("x", 1);
        Account<String> b = new Account<>(a.balance(), a.nextId(), a.sales());
        assertTrue(b.recordSale("y", 1).id() > s.id());
        assertEquals(List.of("y", "x"), b.sales().stream().map(Sale::stack).toList());
    }

    @Test
    void addNeverGoesBelowZero() {
        Account<String> a = new Account<>();
        a.add(300);
        a.add(-500);
        assertEquals(0, a.balance());
    }
}
