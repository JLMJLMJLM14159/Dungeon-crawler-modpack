package com.endlessgeneration;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobFlagsTest {
    @Test void noRewardUsesTheSpawnerFlagLootTablesCheck() {
        CompoundTag data = new CompoundTag();
        assertFalse(MobFlags.isNoReward(data));
        MobFlags.markNoReward(data);
        assertTrue(data.getBoolean("endlessgeneration_spawner"));   // {ForgeData:{endlessgeneration_spawner:1b}}
        assertTrue(MobFlags.isNoReward(data));
    }
}
