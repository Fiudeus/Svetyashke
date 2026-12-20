package com.fiudeus.svetyashke;

import java.util.Arrays;

import static com.fiudeus.svetyashke.LedCanvas.*;
import static java.lang.Math.round;

/**
 * Analytic animations in LED coordinates (origin in the centre, y down).
 * Every scene is a function of time. Skipping a frame never changes the speed.
 * One instance per renderer, no per-frame collections or bitmap conversions.
 */
public final class MatrixEngine {
    public enum Scene {
        HORIZON, SEAL, FIRE, STARS, PULSAR, EYE,
        SUPERNOVA(2.92), TESSERACT, GREATER_SEAL(0.62), PORTAL(0.45), RIFT(1.78), DNA(0.15);

        final double thumbnailTime;
        Scene() { this(0); }
        Scene(double time) { thumbnailTime = time; }
    }

    private final GeometryEffects geometry = new GeometryEffects();
    public static final int SIZE = 25;
    public static final int AREA = SIZE * SIZE;
    public static final int MAX = 2047;
    private final LedCanvas canvas = new LedCanvas();

    public static boolean visible(int i) { return LedCanvas.visible(i); }

    /** Supplies a complete, reusable row-major SDK frame including dark corners. */
    public void draw(Scene scene, double seconds, int brightness, int[] out) {
        if (out.length != AREA) throw new IllegalArgumentException("Expected 625 LEDs");
        Arrays.fill(canvas.light, 0.0);
        switch (scene) {
            case HORIZON -> SkyEffects.horizon(canvas, seconds);
            case SEAL -> ArcaneEffects.seal(canvas, seconds);
            case FIRE -> OrganicEffects.fire(canvas, seconds);
            case STARS -> SkyEffects.stars(canvas, seconds);
            case PULSAR -> SkyEffects.pulsar(canvas, seconds);
            case EYE -> OrganicEffects.eye(canvas, seconds);
            case SUPERNOVA -> SkyEffects.supernova(canvas, seconds);
            case TESSERACT -> geometry.tesseract(canvas, seconds);
            case GREATER_SEAL -> ArcaneEffects.greaterSeal(canvas, seconds);
            case PORTAL -> GeometryEffects.portal(canvas, seconds);
            case RIFT -> ArcaneEffects.rift(canvas, seconds);
            case DNA -> OrganicEffects.dna(canvas, seconds);
        }
        int ceiling = (int) round(MAX * clamp(brightness / 100.0));
        Arrays.fill(out, 0);
        for (int i : CELLS) {
            double l = clamp(canvas.light[i]);
            // A gentle toe preserves small differences between the dimmer trails.
            out[i] = (int) round(ceiling * l * (0.36 + 0.64 * l));
        }
    }
}
