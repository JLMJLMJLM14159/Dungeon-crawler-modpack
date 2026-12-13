package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PartyBookTest {
    final UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();

    @Test
    void inviteMakesAPartyAndAcceptJoinsIt() {
        PartyBook book = new PartyBook();
        assertEquals(PartyBook.Result.OK, book.invite(a, b));
        assertEquals(a, book.partyOf(a).leader());
        assertNull(book.partyOf(b));
        assertEquals(PartyBook.Result.OK, book.accept(b));
        assertEquals(List.of(a, b), book.partyOf(b).members());
        assertEquals(PartyBook.Result.ALREADY_IN_PARTY, book.accept(b));
        assertEquals(PartyBook.Result.NO_INVITE, book.accept(c));
    }

    @Test
    void onlyTheLeaderInvitesKicksAndDisbands() {
        PartyBook book = new PartyBook();
        book.invite(a, b); book.accept(b);
        assertEquals(PartyBook.Result.NOT_LEADER, book.invite(b, c));
        assertEquals(PartyBook.Result.NOT_LEADER, book.kick(b, a));
        assertEquals(PartyBook.Result.NOT_LEADER, book.disband(b));
        assertEquals(PartyBook.Result.OK, book.kick(a, b));
        assertNull(book.partyOf(b));
    }

    @Test
    void onlyTheLeaderCanKickEvenSomeoneOffline() {
        PartyBook book = new PartyBook();
        book.invite(a, b); book.accept(b);
        book.invite(a, c); book.accept(c);
        assertEquals(PartyBook.Result.NOT_LEADER, book.kick(b, c));   // even if c is offline
        assertEquals(PartyBook.Result.OK, book.kick(a, c));
        assertNull(book.partyOf(c));
    }

    @Test
    void cantInviteSomeoneAlreadyInAPartyOrYourself() {
        PartyBook book = new PartyBook();
        book.invite(a, b); book.accept(b);
        assertEquals(PartyBook.Result.ALREADY_IN_PARTY, book.invite(c, a));
        assertEquals(PartyBook.Result.SELF, book.invite(a, a));
        assertEquals(PartyBook.Result.SELF, book.kick(a, a));
        assertEquals(PartyBook.Result.NOT_MEMBER, book.kick(a, c));
    }

    @Test
    void leaderLeavingHandsOverAndALonePartyEnds() {
        PartyBook book = new PartyBook();
        book.invite(a, b); book.accept(b);
        book.invite(a, c); book.accept(c);
        assertEquals(PartyBook.Result.OK, book.leave(a));
        assertNull(book.partyOf(a));
        assertEquals(b, book.partyOf(c).leader());
        assertEquals(PartyBook.Result.OK, book.leave(c));
        assertNull(book.partyOf(b));          // one member left: no party any more
        assertEquals(PartyBook.Result.NOT_IN_PARTY, book.leave(b));
    }

    @Test
    void disbandRemovesEveryone() {
        PartyBook book = new PartyBook();
        book.invite(a, b); book.accept(b);
        book.invite(a, c);
        assertEquals(PartyBook.Result.OK, book.disband(a));
        assertNull(book.partyOf(a));
        assertNull(book.partyOf(b));
        assertEquals(PartyBook.Result.NO_INVITE, book.accept(c));   // invites from the old party are gone
    }

    @Test
    void savesAndLoads() {
        PartyBook book = new PartyBook();
        book.invite(a, b); book.accept(b);
        PartyBook copy = PartyBook.fromLists(book.toLists());
        assertEquals(List.of(a, b), copy.partyOf(b).members());
        assertEquals(a, copy.partyOf(b).leader());
    }

    @Test
    void samePartyOnlyForForTwoDifferentMembersOfOneParty() {
        PartyBook book = new PartyBook();
        book.invite(a, b); book.accept(b);
        assertTrue(book.sameParty(a, b));
        assertTrue(book.sameParty(b, a));
        assertFalse(book.sameParty(a, a));     // hurting yourself (your own arrow, a fall) isn't friendly fire
        assertFalse(book.sameParty(a, c));     // c isn't in a party
        assertFalse(book.sameParty(c, c));
        UUID d = UUID.randomUUID();
        book.invite(c, d); book.accept(d);
        assertFalse(book.sameParty(a, d));     // two different parties
    }
}
