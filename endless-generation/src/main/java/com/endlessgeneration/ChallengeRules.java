package com.endlessgeneration;

/** The rules of a challenge room: start on the plate, clear each wave, don't walk away. */
public final class ChallengeRules {
    private ChallengeRules() {}

    public enum Kind { READY, WAVE, DONE }

    /** READY, WAVE(n) (n counts from 0) or DONE. */
    public record State(Kind kind, int wave) {
        public static final State READY = new State(Kind.READY, 0);
        public static final State DONE = new State(Kind.DONE, 0);

        public static State wave(int n) { return new State(Kind.WAVE, n); }
    }

    /**
     * The next state, given whether a player just stepped on the start block, how many of the current wave's mobs are
     * alive, and whether any player of the run is still near the room.
     */
    public static State next(State s, boolean started, int alive, boolean playerNear, int waveCount) {
        return switch (s.kind()) {
            case READY -> started && waveCount > 0 ? State.wave(0) : s;   // no waves configured: nothing to start
            case DONE -> s;
            case WAVE -> {
                if (!playerNear) yield State.READY;
                if (alive > 0) yield s;
                yield s.wave() + 1 < waveCount ? State.wave(s.wave() + 1) : State.DONE;
            }
        };
    }

    /**
     * Whether a room file (its name without folders) is a challenge room: room_challenge* (picked as often as other
     * rooms) or loot_challenge* (as rare as loot rooms).
     */
    public static boolean isChallengeName(String name) {
        return name.startsWith("room_challenge") || name.startsWith("loot_challenge");
    }

    /** The block the reward chest is (config challengeChestBlock): a chest unless that names a block that exists. */
    public static String rewardChest(String configured, java.util.function.Predicate<String> exists) {
        String id = configured == null ? "" : configured.trim();
        if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || !exists.test(id)) return "minecraft:chest";
        return id;
    }
}
