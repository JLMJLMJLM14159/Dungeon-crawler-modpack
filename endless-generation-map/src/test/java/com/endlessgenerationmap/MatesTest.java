package com.endlessgenerationmap;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MatesTest {
    @Test void matesSurviveTheTripToTheClient() {
        var sent = new MapSync.MatesPacket(List.of(new MapSync.Mate("Alex", 196612.5, -40.25, 91.5f, 1),
                new MapSync.Mate("Sam", -3.0, 7.75, -180f, 2)));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        sent.encode(buf);
        assertEquals(sent, MapSync.MatesPacket.decode(buf));
    }

    @Test void aMateInsideTheBoxStaysWhereTheyAre() {
        assertArrayEquals(new double[] {30, 40, 0}, EdgeClamp.clamp(30, 40, 0, 0, 100, 100, 5), 1e-9);
    }

    @Test void aMateOffTheRightEdgeIsPinnedToItOnTheLineFromTheMiddle() {
        // box 0..100, margin 5: the middle is (50, 50); (250, 50) is straight right, so it lands on x = 95.
        assertArrayEquals(new double[] {95, 50, 1}, EdgeClamp.clamp(250, 50, 0, 0, 100, 100, 5), 1e-9);
    }

    @Test void aMateOffACornerKeepsTheirDirection() {
        // (150, -150) is up and to the right at 45 degrees from the middle: pinned at (95, 5).
        assertArrayEquals(new double[] {95, 5, 1}, EdgeClamp.clamp(150, -50, 0, 0, 100, 100, 5), 1e-9);
    }

    @Test void colourDependsOnlyOnTheMatesPlaceInTheParty() {
        assertEquals(MapSync.Mate.colour(1), MapSync.Mate.colour(1 + MapSync.Mate.COLOURS.length));
        assertNotEquals(MapSync.Mate.colour(1), MapSync.Mate.colour(2));
    }
}
