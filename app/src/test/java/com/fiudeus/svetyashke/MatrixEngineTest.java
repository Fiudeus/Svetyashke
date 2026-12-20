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

    @Test public void onePulsePerSpinWhenTheNearPolePointsAtUs() {
        int[] second = new int[AREA];
        engine.draw(Scene.PULSAR, 0.68, 100, frame);
        engine.draw(Scene.PULSAR, 0.68 + 2.72, 100, second);
        for (int i = 0; i < AREA; i++) assertEquals(frame[i], second[i], 1);
        engine.draw(Scene.PULSAR, 0.68 + 1.36, 100, second);
        int direct = 0, oblique = 0;
        for (int i = 0; i < AREA; i++) {
            int x = i % SIZE - 12, y = i / SIZE - 12;
            if (x * x + y * y > 25) continue;
            direct += frame[i];
            oblique += second[i];
        }
        assertTrue(direct > 1.45 * oblique);
    }

    @Test public void meteorShowerHasNoEmptyIntervals() {
        for (int k = 0; k < 1500; k++) {
            engine.draw(Scene.STARS, 0.04 * k, 100, frame);
            int count = 0;
            for (int v : frame) if (v > 450) count++;
            assertTrue("Sparse frame at " + k, count >= 10);
        }
    }

    @Test public void supernovaContractsThenExpandsAndReturnsToItsStartingFrame() {
        int[] start = new int[AREA];
        engine.draw(Scene.SUPERNOVA, 0, 100, start);
        engine.draw(Scene.SUPERNOVA, 1.98, 100, frame);
        long collapsed = Arrays.stream(frame).filter(v -> v > 450).count();
        assertTrue(collapsed < 20);
        engine.draw(Scene.SUPERNOVA, 2.98, 100, frame);
        assertTrue(Arrays.stream(frame).filter(v -> v > 450).count() > 10 * collapsed);
        engine.draw(Scene.SUPERNOVA, 7.2, 100, frame);
        assertArrayEquals(start, frame);
    }

    @Test public void horizonKeepsADarkCentre() {
        for (int k = 0; k < 500; k++) {
            engine.draw(Scene.HORIZON, k * 0.04, 100, frame);
            assertTrue(frame[AREA / 2] < 60);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsIncompleteFrame() {
        engine.draw(Scene.FIRE, 0, 100, new int[489]);
    }
}
