package com.endlessgeneration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
