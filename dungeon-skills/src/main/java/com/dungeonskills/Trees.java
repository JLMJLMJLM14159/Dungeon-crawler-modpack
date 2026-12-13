package com.dungeonskills;

import com.dungeonskills.core.Picks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.SkillsAPI;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** The skill trees, through Pufferfish's Skills. */
public final class Trees {
    public static final ResourceLocation PERMANENT = id("permanent");
    /** Points given at the start of a run (Head Start perk), on the class tree. */
    public static final ResourceLocation RUN_START = id("run_start");
    /** Permanent points for new deepest floors. */
    public static final ResourceLocation FLOORS = id("floors");

    private Trees() {}

    static ResourceLocation id(String path) { return new ResourceLocation(DungeonSkills.MOD_ID, path); }

    static Optional<Category> tree(String path) { return SkillsAPI.getCategory(id(path)); }

    public static Picks.Choice choice(ServerPlayer p) {
        Set<String> ids = SkillsAPI.getCategory(PERMANENT)
                .map(c -> c.streamUnlockedSkills(p).map(s -> s.getId()).collect(Collectors.toSet()))
                .orElse(Set.of());
        return Picks.from(ids);
    }

    /** Shows your class and subclass trees and hides the others; at the base ({@code inRun} false) hides them all. */
    public static void sync(ServerPlayer p, boolean inRun) {
        Set<String> visible = Picks.visibleTrees(choice(p), inRun);
        for (String path : Picks.TEMP_TREES) {
            tree(path).ifPresent(c -> {
                boolean want = visible.contains(path);
                if (want && !c.isUnlocked(p)) c.unlock(p);
                // Always, even if already locked: Pufferfish's resetSkills shows a tree to the client again.
                else if (!want) c.lock(p);
            });
        }
    }

    /** Back to level 0 with no skills, on every temporary tree. Call {@link #sync} after it. */
    public static void resetTemp(ServerPlayer p) {
        for (String path : Picks.TEMP_TREES) {
            tree(path).ifPresent(c -> {
                c.resetSkills(p);
                c.getExperience().ifPresent(e -> e.setTotal(p, 0));
                c.setPointsSilently(p, RUN_START, 0);
            });
        }
    }

    public static void addXp(ServerPlayer p, String path, int xp) {
        if (xp <= 0) return;
        tree(path).ifPresent(c -> {
            if (c.isUnlocked(p)) c.getExperience().ifPresent(e -> e.addTotal(p, xp));
        });
    }

    public static void setRunStartPoints(ServerPlayer p, String path, int points) {
        tree(path).ifPresent(c -> c.setPoints(p, RUN_START, points));
    }

    public static void addPermanentPoint(ServerPlayer p) {
        SkillsAPI.getCategory(PERMANENT).ifPresent(c -> c.addPoints(p, FLOORS, 1));
    }
}
