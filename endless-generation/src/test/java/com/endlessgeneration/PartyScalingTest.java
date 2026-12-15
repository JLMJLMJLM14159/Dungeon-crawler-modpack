package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartyScalingTest {
    @Test
    void soloIsEasierAndEachPlayerAddsHealth() {
        assertEquals(0.75, PartyScaling.health(1, 0.75, 0.35), 1e-9);
        assertEquals(1.10, PartyScaling.health(2, 0.75, 0.35), 1e-9);
        assertEquals(1.80, PartyScaling.health(4, 0.75, 0.35), 1e-9);
        assertEquals(0.75, PartyScaling.health(0, 0.75, 0.35), 1e-9);   // never fewer than one player
    }

    @Test
    void damageGrowsSlowerThanHealth() {
        assertEquals(0.75, PartyScaling.damage(1, 0.75, 0.10), 1e-9);
        assertEquals(0.85, PartyScaling.damage(2, 0.75, 0.10), 1e-9);
        assertEquals(1.05, PartyScaling.damage(4, 0.75, 0.10), 1e-9);
    }

    @Test
    void optionalMobsShowUpMoreOftenButNeverPastCertain() {
        assertEquals(0.4f, PartyScaling.chance(0.4f, 1, 0.25), 1e-6);
        assertEquals(0.6f, PartyScaling.chance(0.4f, 3, 0.25), 1e-6);
        assertEquals(1f, PartyScaling.chance(0.9f, 4, 0.25), 1e-6);
        assertEquals(1f, PartyScaling.chance(1f, 4, 0.25), 1e-6);
    }

    @Test
    void runCountsItsMembersUnlessToldToCountAsOne() {
        Run run = new Run(UUID.randomUUID(), 0, 1L);
        assertEquals(1, run.difficultyPlayers());
        run.members.add(UUID.randomUUID());
        run.members.add(UUID.randomUUID());
        assertEquals(3, run.difficultyPlayers());
        run.countAsOnePlayer = true;
        assertEquals(1, run.difficultyPlayers());
    }

    @Test
    void countAsOneSurvivesSaveAndLoad() {
        Run run = new Run(UUID.randomUUID(), 0, 1L);
        run.members.add(UUID.randomUUID());
        run.countAsOnePlayer = true;
        assertEquals(1, Run.load(run.save()).difficultyPlayers());
        run.countAsOnePlayer = false;
        assertEquals(2, Run.load(run.save()).difficultyPlayers());
    }

    @Test
    void mobsOverTheHealthCapTakeLessDamageInstead() {
        assertEquals(1.0, PartyScaling.damageTaken(800, 1024), 1e-9);
        assertEquals(1.0, PartyScaling.damageTaken(1024, 1024), 1e-9);
        assertEquals(0.5, PartyScaling.damageTaken(2048, 1024), 1e-9);
    }

    @Test
    void uncappedHealthMultipliesLikeMinecraft() {
        // base 300, +100 added, +1.0 and +0.5 multiply-base, x1.2 and x0.5 multiply-total
        assertEquals((300 + 100) * (1 + 1.5) * 1.2 * 0.5,
                PartyScaling.uncapped(300, new double[]{100}, new double[]{1.0, 0.5}, new double[]{0.2, -0.5}), 1e-9);
    }
}
