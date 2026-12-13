package com.endlessgeneration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who is in which party, and who has been invited. The first member is the leader. Plain Java (no Minecraft types)
 * so the rules can be tested on their own; DungeonData saves it, the /party commands use it.
 */
public final class PartyBook {
    public enum Result { OK, NOT_LEADER, ALREADY_IN_PARTY, SELF, NO_INVITE, NOT_IN_PARTY, NOT_MEMBER }

    public static final class Party {
        private final List<UUID> members = new ArrayList<>();

        public UUID leader() { return members.get(0); }
        public List<UUID> members() { return List.copyOf(members); }
    }

    private final Map<UUID, Party> byMember = new HashMap<>();
    /** Invited player -> the leader who invited them. Not saved: invites don't survive a restart. */
    private final Map<UUID, UUID> invites = new HashMap<>();

    public Party partyOf(UUID player) {
        return byMember.get(player);
    }

    /** Two different players in the same party (a player and themselves isn't). */
    public boolean sameParty(UUID a, UUID b) {
        if (a.equals(b)) return false;
        Party p = partyOf(a);
        return p != null && p == partyOf(b);
    }

    public Result invite(UUID from, UUID to) {
        if (from.equals(to)) return Result.SELF;
        Party party = byMember.get(from);
        if (party != null && !party.leader().equals(from)) return Result.NOT_LEADER;
        if (byMember.containsKey(to)) return Result.ALREADY_IN_PARTY;
        if (party == null) {
            party = new Party();
            party.members.add(from);
            byMember.put(from, party);
        }
        invites.put(to, from);
        return Result.OK;
    }

    /** The leader whose invite is waiting for this player, or null. */
    public UUID inviteFor(UUID player) {
        UUID leader = invites.get(player);
        Party party = leader == null ? null : byMember.get(leader);
        return party != null && party.leader().equals(leader) ? leader : null;
    }

    public Result accept(UUID player) {
        if (byMember.containsKey(player)) return Result.ALREADY_IN_PARTY;
        UUID leader = inviteFor(player);
        invites.remove(player);
        if (leader == null) return Result.NO_INVITE;
        Party party = byMember.get(leader);
        party.members.add(player);
        byMember.put(player, party);
        return Result.OK;
    }

    public Result leave(UUID player) {
        Party party = byMember.get(player);
        if (party == null) return Result.NOT_IN_PARTY;
        remove(party, player);
        return Result.OK;
    }


    /** Only the leader can kick, whether the member is online or not. */
    public Result kick(UUID by, UUID target) {
        Party party = byMember.get(by);
        if (party == null) return Result.NOT_IN_PARTY;
        if (!party.leader().equals(by)) return Result.NOT_LEADER;
        if (by.equals(target)) return Result.SELF;
        if (!party.members.contains(target)) return Result.NOT_MEMBER;
        remove(party, target);
        return Result.OK;
    }

    public Result disband(UUID by) {
        Party party = byMember.get(by);
        if (party == null) return Result.NOT_IN_PARTY;
        if (!party.leader().equals(by)) return Result.NOT_LEADER;
        for (UUID m : party.members) byMember.remove(m);
        invites.values().removeIf(by::equals);
        return Result.OK;
    }

    private void remove(Party party, UUID player) {
        boolean wasLeader = party.leader().equals(player);
        party.members.remove(player);
        byMember.remove(player);
        if (wasLeader) invites.values().removeIf(player::equals);
        if (party.members.size() == 1) {          // a party of one is no party
            UUID last = party.members.get(0);
            byMember.remove(last);
            invites.values().removeIf(last::equals);
        }
    }

    /** Every party as a list of members, leader first. */
    public List<List<UUID>> toLists() {
        List<List<UUID>> out = new ArrayList<>();
        for (Party p : new java.util.LinkedHashSet<>(byMember.values())) out.add(p.members());
        return out;
    }

    public static PartyBook fromLists(List<List<UUID>> parties) {
        PartyBook book = new PartyBook();
        for (List<UUID> members : parties) {
            if (members.size() < 2) continue;
            Party p = new Party();
            p.members.addAll(members);
            for (UUID m : members) book.byMember.put(m, p);
        }
        return book;
    }
}
