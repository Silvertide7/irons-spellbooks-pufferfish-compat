package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PressEdgeDetectorTest {
    private static final boolean CLICKED = true;
    private static final boolean NOT_CLICKED = false;
    private static final boolean DOWN = true;
    private static final boolean UP = false;

    @Test
    void firesOncePerPressEvenWhenKeyRepeatKeepsClicking() {
        PressEdgeDetector detector = new PressEdgeDetector();

        assertTrue(detector.updateAndCheckJustPressed(CLICKED, DOWN));
        assertFalse(detector.updateAndCheckJustPressed(CLICKED, DOWN));
        assertFalse(detector.updateAndCheckJustPressed(NOT_CLICKED, UP));
        assertTrue(detector.updateAndCheckJustPressed(CLICKED, DOWN));
    }

    @Test
    void firesForATapThatEndedBeforeTheTick() {
        PressEdgeDetector detector = new PressEdgeDetector();

        assertTrue(detector.updateAndCheckJustPressed(CLICKED, UP));
        assertTrue(detector.updateAndCheckJustPressed(CLICKED, UP));
    }

    @Test
    void resetForgetsAHeldKey() {
        PressEdgeDetector detector = new PressEdgeDetector();
        detector.updateAndCheckJustPressed(CLICKED, DOWN);
        detector.reset();

        assertTrue(detector.updateAndCheckJustPressed(CLICKED, DOWN));
    }
}
