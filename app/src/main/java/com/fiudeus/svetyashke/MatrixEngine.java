package com.fiudeus.svetyashke;

import java.util.Arrays;

import static java.lang.Math.*;

/**
 * Analytic animations in LED coordinates (origin in the centre, y down).
 * Every scene is a function of time. Skipping a frame never changes the speed.
 * One instance per renderer, no per-frame collections or bitmap conversions.
 */
public final class MatrixEngine {
    public enum Scene { HORIZON, SEAL, FIRE, STARS, PULSAR, EYE }

    public static final int SIZE = 25;
    public static final int AREA = SIZE * SIZE;
    public static final int MAX = 2047;
    private static final int HALF = SIZE / 2;
    private static final double TURN = 2 * PI;
    private final double[] light = new double[AREA];
    private static final double[] R = new double[AREA];
    private static final double[] A = new double[AREA];
    private static final int[] CELLS = new int[489];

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

    public static boolean visible(int i) {
        return i == AREA / 2 || R[i] != 0;
    }

    private static int x(int i) { return i % SIZE - HALF; }
    private static int y(int i) { return i / SIZE - HALF; }
    private static double sq(double x) { return x * x; }
    private static double clamp(double x) { return max(0, min(1, x)); }
    private static double fract(double x) { return x - floor(x); }
    private static double smooth(double x) { x = clamp(x); return x * x * (3 - 2 * x); }
    private static double glow(double d, double w) { return exp(-sq(d / w)); }

    /** Supplies a complete, reusable row-major SDK frame including dark corners. */
    public void draw(Scene scene, double seconds, int brightness, int[] out) {
        if (out.length != AREA) throw new IllegalArgumentException("Expected 625 LEDs");
        Arrays.fill(light, 0.0);
        switch (scene) {
            case HORIZON -> horizon(seconds);
            case SEAL -> seal(seconds);
            case FIRE -> fire(seconds);
            case STARS -> stars(seconds);
            case PULSAR -> pulsar(seconds);
            case EYE -> eye(seconds);
        }
        int ceiling = (int) round(MAX * clamp(brightness / 100.0));
        Arrays.fill(out, 0);
        for (int i : CELLS) {
            double l = clamp(light[i]);
            // A gentle toe preserves small differences between the dimmer trails.
            out[i] = (int) round(ceiling * l * (0.36 + 0.64 * l));
        }
    }

    private void point(double px, double py, double w, double power) {
        int r = (int) ceil(2.4 * w);
        int ox = (int) round(px), oy = (int) round(py);
        for (int v = max(-HALF, oy - r); v <= min(HALF, oy + r); v++) {
            for (int u = max(-HALF, ox - r); u <= min(HALF, ox + r); u++) {
                int i = (v + HALF) * SIZE + u + HALF;
                light[i] += power * exp(-(sq(u - px) + sq(v - py)) / sq(w));
            }
        }
    }

    private void stroke(double ax, double ay, double bx, double by, double w, double power) {
        double dx = bx - ax, dy = by - ay;
        double inv = 1.0 / max(1e-7, dx * dx + dy * dy);
        for (int i : CELLS) {
            double u = x(i) - ax, v = y(i) - ay;
            double p = clamp((u * dx + v * dy) * inv);
            double d2 = sq(u - p * dx) + sq(v - p * dy);
            if (d2 < 7 * w * w) light[i] = max(light[i], power * exp(-d2 / sq(w)));
        }
    }

    // A projected disk crosses in front of the shadow. Its far rim folds over the top.
    private void horizon(double t) {
        double tilt = -0.31 + 0.12 * sin(0.63 * t);
        double c = cos(tilt), s = sin(tilt);
        double pitch = 0.25 + 0.085 * sin(t * 0.81);
        for (int i : CELLS) {
            double u = c * x(i) + s * y(i), v = c * y(i) - s * x(i);
            double a = A[i] - tilt, r = R[i];
            double sweep = 0.5 + 0.5 * cos(3 * a - 3.6 * t + 0.9 * r);
            double rim = 5.18 + 0.17 * sin(2 * a + t);
            double bend = 1.6 * max(0, -sin(a));
            double arc = glow(r - rim - bend, 0.82) * (0.46 + 0.38 * sweep - 0.15 * cos(a));
            double corona = glow(r - rim - bend, 2.05) * (0.1 + 0.1 * sweep);
            double ring = glow(r - 4.83, 0.46) * (0.42 + 0.2 * sin(2 * a - t * 2));
            double sky = smooth((r - 4.35) / 0.9) * (ring + arc + corona);
            double ellipse = hypot(u, v / pitch);
            double phase = atan2(v / pitch, u) - t * 1.9;
            double ripple = sin(2.22 * ellipse + 2 * phase + 0.48 * sin(5 * phase + t));
            double gas = (0.82 + 0.25 * ripple + 0.15 * sin(5 * phase - ellipse)) *
                    (0.88 - 0.22 * u / 11);
            double disk = glow(ellipse - 8.9, 3.9) * smooth((ellipse - 4.7) / 1.7) * gas;
            if (v < 0) disk *= smooth((abs(u) - 5.1) / 2.3) * 0.66;
            light[i] = sky + disk + glow(v - pitch * 8, 0.63) * glow(u, 5) * 0.5;
        }
        for (int n = 0; n < 4; n++) {
            double a = t * (1.28 + n * 0.17) + n * 1.92;
            double u = (8 + n) * cos(a), v = (8 + n) * pitch * sin(a);
            double visibility = v >= 0 ? 1 : smooth((abs(u) - 5.8) / 2.6);
            point(c * u - s * v, s * u + c * v, 0.77, 0.66 * visibility);
        }
    }

    // Two counter-rotating rings, a drawn pentagram and a travelling charge.
    private void seal(double t) {
        double theta = t * 0.55 - PI / 2;
        double breath = 0.5 + 0.5 * cos(2.4 * t);
        double radius = 7.4 + 0.35 * breath;
        for (int i : CELLS) {
            double a = A[i] + t * 0.31, r = R[i];
            double cut = smooth((cos(8 * a) + 0.84) * 4);
            double band = 0.5 + 0.5 * cos(16 * a);
            light[i] = glow(r - 11.43, 0.53) * cut * (0.55 + 0.34 * cos(3 * a - 2 * t))
                    + glow(r - 10.12, 0.68) * sq(sq(band)) * 0.85
                    + glow(r - radius, 0.54) * 0.4
                    + glow(r - 2.85 - breath * 0.42, 0.5) * 0.38;
        }
        for (int n = 0; n < 5; n++) {
            double a = theta + n * TURN / 5, b = a + 2 * TURN / 5;
            double px = radius * cos(a), py = radius * sin(a);
            stroke(px, py, radius * cos(b), radius * sin(b), 0.74, 1.05);
            point(px, py, 0.98, 0.68 + 0.46 * cos(t * 3.4 - n * TURN / 5));
        }
        for (int n = 0; n < 4; n++) {
            double a = -t * 0.31 + n * PI / 2;
            point(10.88 * cos(a), 10.88 * sin(a), 0.86, 0.97);
        }
        point(0, 0, 0.68 + breath * 0.74, 1.08);
    }

    // Three tongues share a hot base. The wave travels up the flame, not across it.
    private void fire(double t) {
        for (int i : CELLS) {
            double h = 11.8 - y(i), u = x(i);
            double wave = h * 0.63 - 5.1 * t;
            double heat = 0;
            for (int n = -1; n <= 1; n++) {
                double phase = wave + 2.8 * n;
                double length = 21.1 - 6 * abs(n) + 2.15 * sin(3.7 * t + 3.8 * n)
                        + sin(5.7 * t - 6.9 * n);
                double q = h / length;
                double drift = q * (1.7 * sin(phase) + 1.55 * sin(h * .33 - 2.55 * t + n));
                double center = n * (4.25 + 2.3 * sin(q * PI * 0.78)) + drift;
                double width = (n == 0 ? 5.8 : 4.3) * clamp(1.04 - q)
                        * (0.92 + 0.21 * sin(phase * 1.6));
                double tongue = smooth((width + 1.2 - abs(u - center)) * 0.59)
                        * smooth((length - h + 1.8) / 3) * (1.08 - 0.28 * q);
                heat = max(heat, tongue) + 0.12 * min(heat, tongue);
            }
            double core = 0.85 * glow(u - sin(wave), 2.9) * glow(h - 5, 4.7);
            double shimmer = 0.13 * sin(1.35 * u + wave) + 0.12 * cos(wave * 1.93 - u);
            light[i] = min(0.84, heat * (0.78 + shimmer)) + core
                    + 0.08 * glow(u, 8.5) * glow(h - 6, 7);
        }
        for (int n = 0; n < 9; n++) {
            double p = fract(t * (0.46 + 0.025 * n) + n * 0.618);
            double u = 7.8 * sin(n * 11.1) + 1.9 * sin(7.5 * p + n);
            point(u, 5 - 19 * p, 0.62, 0.88 * sin(PI * p));
        }
    }

    private void stars(double t) {
        for (int n = 1; n <= 43; n++) {
            double z = sqrt(fract(n * 0.61803));
            double angle = n * 2.05 + 1.75 * sin(n * 44.4) + 0.032 * t * (1 + z);
            double u = 12 * z * cos(angle), v = 12 * z * sin(angle);
            double flash = 0.52 + 0.48 * sin(t * (1.4 + n % 7 * 0.19) + n * 11.47);
            // Keep the six large stars apart in their initial sky positions.
            if (n == 4 || n == 7 || n == 15 || n == 17 || n == 34 || n == 41) {
                double length = 1.25 + 1.55 * flash;
                double strength = 0.36 + 0.69 * flash;
                stroke(u, v - length, u, v + length, 0.65, strength);
                stroke(u - 0.76 * length, v, u + 0.76 * length, v, 0.61, strength);
                point(u, v, 0.88, strength);
            } else {
                point(u, v, 0.58 + 0.12 * flash, 0.15 + 0.5 * flash);
            }
        }
        double epoch = (t + 0.85) / 2.85;
        double p = fract(epoch) * 1.75;
        if (p > 1.1) return;
        double offset = 4.6 * sin(2.4 * floor(epoch) + 0.6);
        for (int n = 0; n < 20; n++) {
            double d = 17 - 40 * p + n * 0.5;
            point(0.83 * d, offset - 0.56 * d, n == 0 ? 0.93 : 0.62,
                    n == 0 ? 1.1 : 0.48 * sq(1 - n / 20.0));
        }
    }

    private void pulsar(double t) {
        double theta = 1.68 * t - 1.08;
        double pulse = pow(0.5 + 0.5 * cos(2 * theta + 2.16), 4);
        for (int i : CELLS) {
            double r = R[i], a = A[i] - theta + 0.029 * r;
            double u = r * cos(a), v = r * sin(a);
            double width = 0.44 + abs(u) * (0.073 + 0.024 * pulse);
            double beam = glow(v, width) * (0.78 + 0.25 * sin(1.1 * r - 8 * t))
                    + 0.25 * glow(v, width * 2.3);
            double core = smooth((3.26 + 0.58 * pulse - r) / 1.45) + 0.2 * glow(r, 4.9);
            double halo = glow(r - 3.85 - pulse * 0.68, 0.65) * (0.33 + 0.45 * pulse);
            // Curved field lines pinch towards the magnetic poles.
            double field = glow(r - 8.3 * sq(sin(a)), 0.81) * 0.59
                    + glow(r - 10.8 * sq(sin(a)), 0.59) * 0.32;
            light[i] = core + halo + beam * (0.94 + pulse * 0.28) + field;
        }
    }

    private void eye(double t) {
        double phase = t % 6.6;
        double open = 1 - 0.99 * glow(phase - 5.8, 0.123);
        double gaze = 3.25 * (smooth((phase - 1.1) / 0.26)
                - 2 * smooth((phase - 2.85) / 0.34) + smooth((phase - 4.55) / 0.26));
        double radius = 4.56 + 0.26 * cos(t * 2.9);
        for (int i : CELLS) {
            double u = x(i), v = y(i);
            double arch = max(0, 1 - sq(u / 11.25));
            double lid = 6.3 * open * arch;
            double edge = abs(v) - lid;
            double almond = glow(edge, 0.82) * smooth((12 - abs(u)) / 1.1);
            double iris = hypot(u - gaze, v);
            double pupil = hypot((u - gaze) * 2.48, v);
            double grain = 0.56 + 0.16 * sin(14 * atan2(v, u - gaze) + 0.9 * t);
            double pattern = grain * smooth(radius - iris) * smooth(pupil - 2.6)
                    + 0.9 * glow(iris - radius, 0.68);
            double reflection = glow(hypot(u - gaze + 1.35, v + 1.85), 0.84);
            light[i] = almond + smooth(-edge) * (pattern + 1.4 * reflection);
        }
        for (int n = 0; n < 7; n++) {
            double a = (n - 3) * 0.33;
            double u = sin(a), v = cos(a);
            double length = 0.7 + 1.6 * sq(cos(n * PI / 2));
            stroke(9.8 * u, -8.4 * v, (9.8 + length) * u, -(8.4 + length) * v,
                    0.56, open * 0.86);
            point(10 * u, 8.6 * v, 0.59, 0.55 * open);
        }
    }
}
