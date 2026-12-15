package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.minecraft.core.Direction;
import java.util.List;

class RoomRulesTest {
    @Test
    void floorTagInTheName() {
        assertEquals(3, RoomRules.minFloor("room_f3_forge"));
        assertEquals(12, RoomRules.minFloor("corridor_f12_x"));
        assertEquals(2, RoomRules.minFloor("loot_vault_f2"));
    }

    @Test
    void noFloorTagMeansEveryFloor() {
        assertEquals(1, RoomRules.minFloor("room_hall"));
        assertEquals(1, RoomRules.minFloor("room_fancy"));
        assertEquals(1, RoomRules.minFloor("room_f"));
        assertEquals(1, RoomRules.minFloor("f3"));          // the type part is never a floor tag
        assertEquals(1, RoomRules.minFloor("room_f0_x"));   // floor 0 doesn't exist: same as no tag
    }

    @Test
    void lastFloorTagInTheName() {
        assertEquals(8, RoomRules.maxFloor("room_to8_crypt"));
        assertEquals(9, RoomRules.maxFloor("room_f5_to9_x"));
        assertEquals(5, RoomRules.minFloor("room_f5_to9_x"));
        assertEquals(Integer.MAX_VALUE, RoomRules.maxFloor("room_hall"));
        assertEquals(Integer.MAX_VALUE, RoomRules.maxFloor("to8"));          // the type part is never a floor tag
        assertEquals(Integer.MAX_VALUE, RoomRules.maxFloor("room_to0_x"));   // to0 = no tag
        assertEquals(Integer.MAX_VALUE, RoomRules.maxFloor("room_tower"));
        assertEquals(1, RoomRules.minFloor("room_to8_crypt"));
    }

    @Test
    void roomPastItsLastFloorIsNeverPicked() {
        assertEquals(30, RoomRules.weight("room", 1, 8, 5, 8, 0, true, false));
        assertEquals(0, RoomRules.weight("room", 1, 8, 5, 9, 0, true, false));
        assertTrue(RoomRules.allowedOn(1, 8, 8));
        assertFalse(RoomRules.allowedOn(1, 8, 9));
        assertFalse(RoomRules.allowedOn(5, 3, 4));   // last floor before the first: never
    }

    @Test
    void roomBelowItsFloorIsNeverPicked() {
        assertEquals(0, RoomRules.weight("room", 3, 5, 2, 0, true, false));
        assertEquals(30, RoomRules.weight("room", 3, 5, 3, 0, true, false));
        assertEquals(30, RoomRules.weight("room", 3, 5, 7, 0, true, false));
    }

    @Test
    void typeWeightsUnchanged() {
        assertEquals(50, RoomRules.weight("corridor", 1, 0, 1, 0, true, false));
        assertEquals(0, RoomRules.weight("loot", 1, 2, 1, 0, true, false));
        assertEquals(8, RoomRules.weight("loot", 1, 3, 1, 0, true, false));
        assertEquals(0, RoomRules.weight("rest", 1, 5, 1, 11, true, false));
        assertEquals(40, RoomRules.weight("rest", 1, 5, 1, 12, true, false));
        assertEquals(0, RoomRules.weight("room", 1, 5, 1, 0, false, true));
        assertEquals(0, RoomRules.weight("start", 1, 5, 1, 0, true, false));
        assertEquals(0, RoomRules.weight("boss", 1, 5, 1, 0, true, false));
    }

    @Test
    void allowedFromItsFloorOn() {
        assertEquals(false, RoomRules.allowedOn(3, 2));
        assertEquals(true, RoomRules.allowedOn(3, 3));
        assertEquals(true, RoomRules.allowedOn(1, 1));
    }

    @Test
    void exitRoomsAreNeverPickedOnTheirOwn() {
        assertEquals(0, RoomRules.weight("exit", 1, 10, 3, 0, true, true));
        assertTrue(RoomLibrary.TYPES.contains("exit"));
    }

    @Test
    void exitGoesOppositeTheEntranceFirst() {
        // Doors face out of the boss room. Entered through the south door: the north one is across the room.
        List<Direction> doors = List.of(Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.WEST);
        assertEquals(List.of(Direction.NORTH, Direction.EAST, Direction.WEST),
                RoomRules.exitDoorOrder(doors, Direction.SOUTH));
        assertEquals(List.of(), RoomRules.exitDoorOrder(List.of(Direction.SOUTH), Direction.SOUTH));
    }

    @Test
    void luckGrowsWithTheFloor() {
        assertEquals(0.0, RoomRules.luck(1, 1.0));
        assertEquals(4.0, RoomRules.luck(5, 1.0));
        assertEquals(1.0, RoomRules.luck(3, 0.5));
        assertEquals(0.0, RoomRules.luck(9, 0.0));
    }

    @Test
    void aPadGoesAtOnceWhenEveryoneIsOnIt() {
        assertEquals(RoomRules.Pad.GO, RoomRules.pad(1, 1, 0, 600));
        assertEquals(RoomRules.Pad.GO, RoomRules.pad(3, 3, 0, 600));
    }

    @Test
    void halfThePartyOnAPadStartsTheCountdown() {
        assertEquals(RoomRules.Pad.COUNTING, RoomRules.pad(2, 4, 0, 600));
        assertEquals(RoomRules.Pad.COUNTING, RoomRules.pad(2, 3, 595, 600));
        assertEquals(RoomRules.Pad.GO, RoomRules.pad(2, 4, 600, 600));
    }

    @Test
    void fewerThanHalfOnAPadDoesNothing() {
        assertEquals(RoomRules.Pad.IDLE, RoomRules.pad(1, 3, 9999, 600));
        assertEquals(RoomRules.Pad.IDLE, RoomRules.pad(0, 2, 9999, 600));
        assertEquals(RoomRules.Pad.IDLE, RoomRules.pad(0, 0, 9999, 600));
    }
}
