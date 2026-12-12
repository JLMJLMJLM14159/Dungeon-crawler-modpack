package com.dungeonskills.core;

import org.junit.jupiter.api.Test;

import static com.dungeonskills.core.Xp.Kind.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class XpTest {
    @Test void meleeIsPlayerAttack() { assertEquals(MELEE, Xp.classify(true, false, false, true)); }
    @Test void arrowIsRanged() { assertEquals(RANGED, Xp.classify(false, true, false, false)); }
    @Test void charmIsMagic() { assertEquals(MAGIC, Xp.classify(false, false, true, true)); }
    @Test void thrownPotionIsNothing() { assertEquals(NONE, Xp.classify(false, false, true, false)); }
    @Test void thornsIsNothing() { assertEquals(NONE, Xp.classify(false, false, false, true)); }

    @Test
    void killXp() {
        assertEquals(20, Xp.kill(20, false, 0));
        assertEquals(2000, Xp.kill(200, true, 0));
        assertEquals(26, Xp.kill(20, false, 0.3));
    }

    @Test
    void overkillCapped() {
        assertEquals(3, Xp.damage(40, 3, 0));
        assertEquals(5, Xp.damage(5.4f, 20, 0));
    }

    @Test
    void kindForSub() {
        assertEquals(MELEE, Xp.kindFor(Picks.SubPick.SHADOW));
        assertEquals(MELEE, Xp.kindFor(Picks.SubPick.BULWARK));
        assertEquals(RANGED, Xp.kindFor(Picks.SubPick.ARCHER));
        assertEquals(MAGIC, Xp.kindFor(Picks.SubPick.WIZARD));
    }
}
