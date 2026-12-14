package com.instantstations;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CreditsTest {
    final UUID a = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    final UUID b = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @Test void eachPlayerHasTheirOwnCredit() {
        CompoundTag data = new CompoundTag();
        Credits.set(data, a, 1000);
        Credits.set(data, b, 0);
        assertEquals(1000, Credits.get(data, a));
        assertEquals(0, Credits.get(data, b));
        assertFalse(data.getCompound(Credits.KEY).contains(b.toString()));
        assertTrue(Credits.any(data));
        Credits.set(data, a, 0);
        assertFalse(Credits.any(data));
        assertFalse(data.contains(Credits.KEY));
    }

    @Test void missingDataReadsZero() {
        assertEquals(0, Credits.get(new CompoundTag(), a));
        assertFalse(Credits.any(new CompoundTag()));
    }
}
