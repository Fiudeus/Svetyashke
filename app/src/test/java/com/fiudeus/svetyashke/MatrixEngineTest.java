package com.fiudeus.svetyashke;

import org.junit.Test;

import java.util.Arrays;

import static com.fiudeus.svetyashke.MatrixEngine.*;
import static org.junit.Assert.*;

public class MatrixEngineTest {
    private final MatrixEngine engine = new MatrixEngine();
    private final int[] frame = new int[AREA];

    @Test public void usesGlyphSignalCircle() {
        int count = 0;
        for (int i = 0; i < AREA; i++) {
            if (visible(i)) count++;
            assertEquals(visible(i), visible(AREA - i - 1));
        }
        assertEquals(489, count);
        assertTrue(visible(12));
        assertTrue(visible(312));
        assertFalse(visible(0));
    }

    @Test public void everySceneMovesAndStaysInRange() {
        for (Scene scene : Scene.values()) {
            int[] previous = new int[AREA];
            for (int k = 0; k < 250; k++) {
                Arrays.fill(frame, -1);
                engine.draw(scene, 0.04 * k, 100, frame);
                int bright = 0;
                for (int i = 0; i < AREA; i++) {
                    assertTrue(frame[i] >= 0 && frame[i] <= MAX);
                    if (!visible(i)) assertEquals(0, frame[i]);
                    if (frame[i] > 450) bright++;
                }
                assertTrue(scene + " is dark", bright >= 3);
                assertFalse(scene + " is static", Arrays.equals(previous, frame));
                System.arraycopy(frame, 0, previous, 0, AREA);
            }
        }
    }

    @Test public void instantSeekAndBrightnessAreIndependentOfThePreviousScene() {
        int[] reference = new int[AREA];
        for (Scene scene : Scene.values()) {
            engine.draw(scene, 13.7, 100, reference);
            engine.draw(Scene.EYE, 2.4, 5, frame);
            engine.draw(scene, 13.7, 50, frame);
            for (int i = 0; i < AREA; i++) assertEquals(0.5 * reference[i], frame[i], 1.1);
            engine.draw(scene, 13.7, 0, frame);
            assertArrayEquals(new int[AREA], frame);
            engine.draw(scene, 13.7, 100, frame);
            assertArrayEquals(reference, frame);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsIncompleteFrame() {
        engine.draw(Scene.FIRE, 0, 100, new int[489]);
    }
}
