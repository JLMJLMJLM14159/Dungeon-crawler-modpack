package com.dungeonskills;

import com.dungeonskills.core.FloorPoints;
import com.dungeonskills.core.Picks;
import com.dungeonskills.core.Resets;
import com.dungeonskills.rewards.RunStartPoints;
import com.endlessgeneration.api.DungeonRunEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.puffish.skillsmod.api.SkillsAPI;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Endless Generation runs and the skill trees. */
public final class RunHooks {
    private RunHooks() {}

    static void registerSkillEvents() {
        SkillsAPI.registerSkillUnlockEvent((p, category, skill) -> { if (category.equals(Trees.PERMANENT)) Trees.sync(p, Eg.inAnyRun(p)); });
        SkillsAPI.registerSkillLockEvent((p, category, skill) -> { if (category.equals(Trees.PERMANENT)) Trees.sync(p, Eg.inAnyRun(p)); });
    }

    /** No class and subclass, no dungeon (for every member of a party). */
    @SubscribeEvent
    public static void onStarting(DungeonRunEvent.Starting e) {
        ServerPlayer leader = e.getPlayer();
        Map<String, Picks.Choice> byName = new LinkedHashMap<>();
        Map<String, ServerPlayer> players = new LinkedHashMap<>();
        for (ServerPlayer p : e.getPlayers()) {
            String name = p.getGameProfile().getName();
            byName.put(name, Trees.choice(p));
            players.put(name, p);
        }
        List<String> missing = Picks.missing(byName);
        if (missing.isEmpty()) return;
        String leaderName = leader.getGameProfile().getName();
        if (missing.equals(List.of(leaderName))) {
            e.refuse(Component.translatable("dungeonskills.pick_first"));
            return;
        }
        e.refuse(Component.translatable("dungeonskills.pick_first_party", String.join(", ", missing)));
        for (String name : missing) {
            // The action bar: a start pad can try every tick, and chat would fill up.
            if (!name.equals(leaderName)) players.get(name).displayClientMessage(Component.translatable("dungeonskills.pick_first"), true);
        }
    }

    /** A new run: fresh trees, and the Head Start points on the class tree. */
    @SubscribeEvent
    public static void onEntered(DungeonRunEvent.Entered e) {
        ServerPlayer p = e.getPlayer();
        Trees.resetTemp(p);
        Trees.sync(p, true);
        Picks.Choice c = Trees.choice(p);
        if (c.cls() != null) Trees.setRunStartPoints(p, Picks.visibleTrees(c).iterator().next(), RunStartPoints.total(p));
    }

    @SubscribeEvent
    public static void onLeft(DungeonRunEvent.Left e) {
        if (Resets.resetsOn(e.getReason().name())) {
            Trees.resetTemp(e.getPlayer());
            Trees.sync(e.getPlayer(), false);
        }
    }

    /** A permanent point for each boss beaten on a floor deeper than any before. */
    @SubscribeEvent
    public static void onFloorCleared(DungeonRunEvent.FloorCleared e) {
        ServerPlayer p = e.getPlayer();
        int cleared = e.getFloor() - 1;
        SkillsData data = SkillsData.get(p.getServer());
        if (FloorPoints.earns(data.deepest(p.getUUID()), cleared)) {
            data.setDeepest(p.getUUID(), cleared);
            Trees.addPermanentPoint(p);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) clearIfStale(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) clearIfStale(p);
    }

    /** Runs that end with no Left event for you still reset your trees, once you're back. */
    private static void clearIfStale(ServerPlayer p) {
        boolean inRun = Eg.inAnyRun(p);
        if (Resets.clearAtBase(inRun)) Trees.resetTemp(p);
        Trees.sync(p, inRun);
    }
}
