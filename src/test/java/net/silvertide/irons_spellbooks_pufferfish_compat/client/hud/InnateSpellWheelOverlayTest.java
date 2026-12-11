package net.silvertide.irons_spellbooks_pufferfish_compat.client.hud;

import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InnateSpellWheelOverlayTest {
    private static final float STRAIGHT_UP = -Mth.HALF_PI;
    private static final float RIGHT = 0f;
    private static final float STRAIGHT_DOWN = Mth.HALF_PI;
    private static final float LEFT = Mth.PI;
    private static final float SLIGHTLY = 0.01f;
    private static final float HALF_OF_A_QUARTER_WEDGE = Mth.PI / 4f;

    @Test
    void fourWedgesAreCentredOnUpRightDownLeft() {
        assertEquals(0, InnateSpellWheelOverlay.wedgeIndexAtAngle(STRAIGHT_UP, 4));
        assertEquals(1, InnateSpellWheelOverlay.wedgeIndexAtAngle(RIGHT, 4));
        assertEquals(2, InnateSpellWheelOverlay.wedgeIndexAtAngle(STRAIGHT_DOWN, 4));
        assertEquals(3, InnateSpellWheelOverlay.wedgeIndexAtAngle(LEFT, 4));
    }

    @Test
    void firstWedgeSpansBothSidesOfStraightUp() {
        float justInsideFirstWedgeOnTheLeft = STRAIGHT_UP - HALF_OF_A_QUARTER_WEDGE + SLIGHTLY;
        float justInsideLastWedge = STRAIGHT_UP - HALF_OF_A_QUARTER_WEDGE - SLIGHTLY;

        assertEquals(0, InnateSpellWheelOverlay.wedgeIndexAtAngle(justInsideFirstWedgeOnTheLeft, 4));
        assertEquals(3, InnateSpellWheelOverlay.wedgeIndexAtAngle(justInsideLastWedge, 4));
    }

    @Test
    void singleWedgeAlwaysWins() {
        assertEquals(0, InnateSpellWheelOverlay.wedgeIndexAtAngle(LEFT, 1));
    }
}
