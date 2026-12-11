package net.silvertide.irons_spellbooks_pufferfish_compat.client;

import net.minecraft.client.KeyMapping;

final class PressEdgeDetector {
    private boolean wasDown;

    boolean consumeClicksAndCheckJustPressed(KeyMapping key) {
        return updateAndCheckJustPressed(consumeClicks(key), key.isDown());
    }

    boolean updateAndCheckJustPressed(boolean wasClickedSinceLastTick, boolean isDown) {
        boolean wasJustPressed = wasClickedSinceLastTick && !wasDown;
        wasDown = isDown;
        return wasJustPressed;
    }

    void trackWithoutConsumingClicks(KeyMapping key) {
        wasDown = key.isDown();
    }

    void reset() {
        wasDown = false;
    }

    private static boolean consumeClicks(KeyMapping key) {
        boolean wasClicked = false;
        while (key.consumeClick()) {
            wasClicked = true;
        }
        return wasClicked;
    }
}
