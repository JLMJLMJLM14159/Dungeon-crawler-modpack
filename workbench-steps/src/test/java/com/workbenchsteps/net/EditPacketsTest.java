package com.workbenchsteps.net;

import static org.junit.jupiter.api.Assertions.*;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class EditPacketsTest {
    private static FriendlyByteBuf buf() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    @Test
    void editLayoutRoundTrips() {
        FriendlyByteBuf payload = buf();
        payload.writeInt(42);
        payload.writeUtf("x");
        FriendlyByteBuf out = EditPackets.edit("replace", new int[]{0, 2}, payload);
        assertEquals("replace", out.readUtf());
        assertArrayEquals(new int[]{0, 2}, out.readVarIntArray());
        assertEquals(42, out.readInt());
        assertEquals("x", out.readUtf());
        assertEquals(0, out.readableBytes());
        assertEquals(42, payload.readInt(), "the payload itself is left unread");
    }

    @Test
    void skinIsJustUtf() {
        FriendlyByteBuf out = EditPackets.skin("arsenal:golden");
        assertEquals("arsenal:golden", out.readUtf());
        assertEquals(0, out.readableBytes());
    }

    @Test
    void createLayout() {
        FriendlyByteBuf action = buf();
        action.writeBoolean(true);
        FriendlyByteBuf out = EditPackets.create("miapi:modular_sword", "sword_blade", 1, action);
        assertEquals("miapi:modular_sword", out.readUtf());
        assertEquals("sword_blade", out.readUtf());
        assertEquals(1, out.readInt());
        assertTrue(out.readBoolean());
        assertEquals(0, out.readableBytes());
    }
}
