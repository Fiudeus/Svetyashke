package com.fiudeus.svetyashke;

import static com.fiudeus.svetyashke.MatrixEngine.*;
import static java.lang.Math.*;

/** Reusable intensity buffer. Coordinates are measured in LEDs from the centre. */
final class LedCanvas {
    static final int HALF = SIZE / 2;
    static final double TURN = 2 * PI;
    final double[] light = new double[AREA];
    static final double[] R = new double[AREA];
    static final double[] A = new double[AREA];
    static final int[] CELLS = new int[489];

    static {
        int n = 0;
        for (int i = 0; i < AREA; i++) {
            int x = x(i), y = y(i);
            if (x * x + y * y > 153) continue; // GlyphSignal's Phone (3) mask
            CELLS[n++] = i;
            R[i] = hypot(x, y);
            A[i] = atan2(y, x);
        }
    }

    static boolean visible(int i) {
        return i == AREA / 2 || R[i] != 0;
    }

    static int x(int i) { return i % SIZE - HALF; }
    static int y(int i) { return i / SIZE - HALF; }
    static double sq(double x) { return x * x; }
    static double clamp(double x) { return max(0, min(1, x)); }
    static double fract(double x) { return x - floor(x); }
    static double smooth(double x) { x = clamp(x); return x * x * (3 - 2 * x); }
    static double glow(double d, double w) { return exp(-sq(d / w)); }

    void point(double px, double py, double w, double power) {
        int r = (int) ceil(2.4 * w);
        int ox = (int) round(px), oy = (int) round(py);
        for (int v = max(-HALF, oy - r); v <= min(HALF, oy + r); v++) {
            for (int u = max(-HALF, ox - r); u <= min(HALF, ox + r); u++) {
                int i = (v + HALF) * SIZE + u + HALF;
                light[i] += power * exp(-(sq(u - px) + sq(v - py)) / sq(w));
            }
        }
    }

    void stroke(double ax, double ay, double bx, double by, double w, double power) {
        double dx = bx - ax, dy = by - ay;
        double inv = 1.0 / max(1e-7, dx * dx + dy * dy);
        // Bound short segments tightly. This matters for curves made of many little lines.
        double pad = 2.65 * w;
        int x0 = max(-HALF, (int) ceil(min(ax, bx) - pad));
        int x1 = min(HALF, (int) floor(max(ax, bx) + pad));
        int y0 = max(-HALF, (int) ceil(min(ay, by) - pad));
        int y1 = min(HALF, (int) floor(max(ay, by) + pad));
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double u = x - ax, v = y - ay;
                double p = clamp((u * dx + v * dy) * inv);
                double d2 = sq(u - p * dx) + sq(v - p * dy);
                if (d2 >= 7 * w * w) continue;
                int i = (y + HALF) * SIZE + x + HALF;
                light[i] = max(light[i], power * exp(-d2 / sq(w)));
            }
        }
    }
}
