package com.endlessgeneration.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Posted on MinecraftForge.EVENT_BUS (server side) as players go through a run, for add-ons such as an inventory mod
 * that keeps what you found on a floor apart until you beat its boss.
 */
public abstract class DungeonRunEvent extends Event {
    private final ServerPlayer player;
    private final int floor;

    protected DungeonRunEvent(ServerPlayer player, int floor) {
        this.player = player;
        this.floor = floor;
    }

    public ServerPlayer getPlayer() { return player; }

    /** The floor the run is on (for FloorCleared: the new floor). */
    public int getFloor() { return floor; }

    /** A run is about to start for {@code players} (the leader, who started it, first) on {@code floor}. Add-ons can
     * {@link #refuse} it: nothing is built, nobody moves, and the leader is shown the message. */
    @Cancelable
    public static class Starting extends DungeonRunEvent {
        private final List<ServerPlayer> players;
        private @Nullable Component message;

        public Starting(ServerPlayer leader, int floor, List<ServerPlayer> players) {
            super(leader, floor);
            this.players = List.copyOf(players);
        }

        public List<ServerPlayer> getPlayers() { return players; }

        /** Stops the run from starting; {@code message} is shown to the leader. */
        public void refuse(Component message) {
            this.message = message;
            setCanceled(true);
        }

        public @Nullable Component getMessage() { return message; }
    }

    /** The player is now in a run, on {@code floor} (its first floor). */
    public static class Entered extends DungeonRunEvent {
        public Entered(ServerPlayer player, int floor) { super(player, floor); }
    }

    /** The floor's boss is dead and the player's party went down to {@code floor}. Also posted for members who died
     * on the floor (they come back now), and late for members who were offline when it happened. */
    public static class FloorCleared extends DungeonRunEvent {
        public FloorCleared(ServerPlayer player, int floor) { super(player, floor); }
    }

    /** The player died in a run. Their run may carry on without them until the next floor (co-op), or be over. */
    public static class Died extends DungeonRunEvent {
        public Died(ServerPlayer player, int floor) { super(player, floor); }
    }

    /** The player is no longer in a run (alive). */
    public static class Left extends DungeonRunEvent {
        public enum Reason { GAVE_UP, KICKED, LEFT_PARTY, LEFT_DUNGEON, RUN_OVER }

        private final Reason reason;

        public Left(ServerPlayer player, int floor, Reason reason) {
            super(player, floor);
            this.reason = reason;
        }

        public Reason getReason() { return reason; }
    }
}
