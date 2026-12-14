package com.endlessgeneration;

import com.endlessgeneration.ChallengeRules.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChallengeRulesTest {
    @Test void startsOnPlate() {
        assertEquals(State.wave(0), ChallengeRules.next(State.READY, true, 0, true, 3));
        assertEquals(State.READY, ChallengeRules.next(State.READY, false, 0, true, 3));
    }

    @Test void advancesWhenWaveDead() {
        assertEquals(State.wave(1), ChallengeRules.next(State.wave(0), false, 0, true, 3));
        assertEquals(State.wave(2), ChallengeRules.next(State.wave(1), false, 0, true, 3));
    }

    @Test void doneAfterLastWave() {
        assertEquals(State.DONE, ChallengeRules.next(State.wave(2), false, 0, true, 3));
    }

    @Test void cancelThenRestart() {
        State s = ChallengeRules.next(State.wave(1), false, 2, false, 3);
        assertEquals(State.READY, s);
        assertEquals(State.wave(0), ChallengeRules.next(s, true, 0, true, 3));
    }

    @Test void neverTwice() {
        assertEquals(State.DONE, ChallengeRules.next(State.DONE, true, 0, true, 3));
        assertEquals(State.DONE, ChallengeRules.next(State.DONE, false, 0, false, 3));
    }

    @Test void staysWhileMobsAlive() {
        assertEquals(State.wave(1), ChallengeRules.next(State.wave(1), false, 3, true, 3));
        assertEquals(State.wave(1), ChallengeRules.next(State.wave(1), true, 1, true, 3));
    }

    @Test void challengeRoomNames() {
        assertTrue(ChallengeRules.isChallengeName("room_challenge"));
        assertTrue(ChallengeRules.isChallengeName("loot_challenge_arena"));
        assertFalse(ChallengeRules.isChallengeName("loot_vault"));
        assertFalse(ChallengeRules.isChallengeName("room_library"));
    }

    @Test void noWavesConfiguredMeansItNeverStarts() {
        // challengeWaves = [] in the config: stepping on the plate does nothing (it used to crash the server)
        assertEquals(State.READY, ChallengeRules.next(State.READY, true, 0, true, 0));
    }

    @Test void rewardChestIsTheConfiguredBlockWhenItExists() {
        assertEquals("deeppockets:safe_chest", ChallengeRules.rewardChest("deeppockets:safe_chest", id -> true));
    }

    @Test void rewardChestFallsBackToAChest() {
        assertEquals("minecraft:chest", ChallengeRules.rewardChest("deeppockets:safe_chest", id -> false));
        assertEquals("minecraft:chest", ChallengeRules.rewardChest("", id -> true));
        assertEquals("minecraft:chest", ChallengeRules.rewardChest("Not An Id!", id -> true));
    }
}
