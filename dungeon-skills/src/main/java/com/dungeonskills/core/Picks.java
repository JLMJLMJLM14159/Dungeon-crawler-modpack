package com.dungeonskills.core;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Class and subclass, worked out from the skills unlocked on the permanent tree. */
public final class Picks {
    public enum ClassPick { TANK, ROGUE }
    public enum SubPick { BULWARK, SHADOW, ARCHER, WIZARD }

    public record Choice(@Nullable ClassPick cls, @Nullable SubPick sub) {
        public boolean complete() { return cls != null && sub != null; }
    }

    /** The temporary trees (category paths in the dungeonskills namespace). */
    public static final List<String> TEMP_TREES = List.of("tank", "rogue", "bulwark", "shadow", "archer", "wizard");

    private Picks() {}

    public static Choice from(Set<String> unlockedPermanentSkillIds) {
        Set<String> s = unlockedPermanentSkillIds;
        ClassPick cls = s.contains("tank") ? ClassPick.TANK : s.contains("rogue") ? ClassPick.ROGUE : null;
        SubPick sub = null;
        if (cls == ClassPick.TANK) {
            if (s.contains("tank_bulwark")) sub = SubPick.BULWARK;
            else if (s.contains("tank_archer")) sub = SubPick.ARCHER;
            else if (s.contains("tank_wizard")) sub = SubPick.WIZARD;
        } else if (cls == ClassPick.ROGUE) {
            if (s.contains("rogue_shadow")) sub = SubPick.SHADOW;
            else if (s.contains("rogue_archer")) sub = SubPick.ARCHER;
            else if (s.contains("rogue_wizard")) sub = SubPick.WIZARD;
        }
        return new Choice(cls, sub);
    }

    public static Set<String> visibleTrees(Choice c) {
        Set<String> out = new LinkedHashSet<>();
        if (c.cls() != null) out.add(c.cls().name().toLowerCase(java.util.Locale.ROOT));
        if (c.sub() != null) out.add(c.sub().name().toLowerCase(java.util.Locale.ROOT));
        return out;
    }

    /** The run trees to show: your class and subclass trees, but only while you're in a run. */
    public static Set<String> visibleTrees(Choice c, boolean inRun) {
        return inRun ? visibleTrees(c) : Set.of();
    }

    /** The names (in the map's order) whose class or subclass isn't picked yet. */
    public static List<String> missing(Map<String, Choice> byName) {
        List<String> out = new ArrayList<>();
        byName.forEach((name, c) -> { if (!c.complete()) out.add(name); });
        return out;
    }
}
