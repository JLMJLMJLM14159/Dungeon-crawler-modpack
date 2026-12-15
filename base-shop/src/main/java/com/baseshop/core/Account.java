package com.baseshop.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A player's balance and their recent sales, which can be undone. {@code S} is the sold stack. */
public final class Account<S> {
    public static final int HISTORY = 20;

    public record Sale<S>(long id, S stack, long cents) {}

    public enum Status { OK, NOT_FOUND, TOO_POOR, BAD_AMOUNT, SAME_ACCOUNT }

    public record UndoResult<S>(Status status, S stack) {}

    private long balance;
    private long nextId;
    private final List<Sale<S>> sales = new ArrayList<>();   // newest first

    public Account() {}

    public Account(long balance, long nextId, List<Sale<S>> newestFirst) {
        this.balance = Math.max(0, balance);
        this.nextId = nextId;
        sales.addAll(newestFirst);
        while (sales.size() > HISTORY) sales.remove(sales.size() - 1);
    }

    public long balance() { return balance; }

    public long nextId() { return nextId; }

    /** Adds (or with a negative amount, takes) money; the balance never goes below zero. */
    public void add(long cents) { balance = Math.max(0, balance + cents); }

    public boolean spend(long cents) {
        if (cents < 0 || cents > balance) return false;
        balance -= cents;
        return true;
    }

    /** Moves money from one account to another; nothing changes unless the giver has enough. */
    public static <S> Status give(Account<S> from, Account<S> to, long cents) {
        if (from == to) return Status.SAME_ACCOUNT;
        if (cents <= 0) return Status.BAD_AMOUNT;
        if (!from.spend(cents)) return Status.TOO_POOR;
        to.add(cents);
        return Status.OK;
    }

    public Sale<S> recordSale(S stack, long cents) {
        Sale<S> s = new Sale<>(nextId++, stack, cents);
        balance += cents;
        sales.add(0, s);
        while (sales.size() > HISTORY) sales.remove(sales.size() - 1);
        return s;
    }

    public List<Sale<S>> sales() { return Collections.unmodifiableList(sales); }

    /** Takes the sale back: the money goes, the stack is handed back to the caller to return to the player. */
    public UndoResult<S> undo(long id) {
        for (int i = 0; i < sales.size(); i++) {
            Sale<S> s = sales.get(i);
            if (s.id() != id) continue;
            if (balance < s.cents()) return new UndoResult<>(Status.TOO_POOR, null);
            balance -= s.cents();
            sales.remove(i);
            return new UndoResult<>(Status.OK, s.stack());
        }
        return new UndoResult<>(Status.NOT_FOUND, null);
    }
}
