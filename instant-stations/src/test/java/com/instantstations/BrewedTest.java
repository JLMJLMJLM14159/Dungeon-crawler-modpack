package com.instantstations;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BrewedTest {
    @Test void aNewBottleIsNotBrewed() {
        assertFalse(Brewed.is(new CompoundTag(), 0));
    }

    @Test void markedSlotsAreBrewedOthersNot() {
        CompoundTag data = new CompoundTag();
        Brewed.mark(data, 0);
        Brewed.mark(data, 2);
        assertTrue(Brewed.is(data, 0));
        assertFalse(Brewed.is(data, 1));
        assertTrue(Brewed.is(data, 2));
    }

    @Test void aBottlePutInAgainStartsUnbrewed() {
        CompoundTag data = new CompoundTag();
        Brewed.mark(data, 1);
        Brewed.clear(data, 1);
        assertFalse(Brewed.is(data, 1));
        assertFalse(data.contains(Brewed.KEY));
    }
}
