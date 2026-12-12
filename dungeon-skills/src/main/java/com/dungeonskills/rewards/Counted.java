package com.dungeonskills.rewards;

import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.reward.Reward;
import net.puffish.skillsmod.api.reward.RewardDisposeContext;
import net.puffish.skillsmod.api.reward.RewardUpdateContext;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A reward that remembers, per player, how many of its skills are unlocked. Live instances are kept in a set so the
 * totals can be added up; a /reload disposes the old ones. */
abstract class Counted implements Reward {
    private final Map<UUID, Integer> counts = new ConcurrentHashMap<>();
    private final Set<Counted> live;

    Counted(Set<Counted> live) {
        this.live = live;
        live.add(this);
    }

    int count(ServerPlayer p) { return counts.getOrDefault(p.getUUID(), 0); }

    @Override
    public void update(RewardUpdateContext ctx) {
        counts.put(ctx.getPlayer().getUUID(), ctx.getCount());
        changed(ctx.getPlayer());
    }

    void changed(ServerPlayer p) {}

    @Override
    public void dispose(RewardDisposeContext ctx) {
        live.remove(this);
        counts.clear();
    }

    static Set<Counted> newLiveSet() { return ConcurrentHashMap.newKeySet(); }
}
