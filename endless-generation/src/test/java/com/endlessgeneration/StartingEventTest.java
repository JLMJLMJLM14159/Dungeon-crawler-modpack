package com.endlessgeneration;

import com.endlessgeneration.api.DungeonRunEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StartingEventTest {
    @Test
    void refuseCancelsWithMessage() {
        DungeonRunEvent.Starting e = new DungeonRunEvent.Starting(null, 1, List.of());
        assertFalse(e.isCanceled());
        assertNull(e.getMessage());
        e.refuse(Component.literal("x"));
        assertTrue(e.isCanceled());
        assertEquals("x", e.getMessage().getString());
    }
}
