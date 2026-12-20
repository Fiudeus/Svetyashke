package com.fiudeus.svetyashke;

import static com.fiudeus.svetyashke.LedCanvas.*;
import static java.lang.Math.*;

final class OrganicEffects {
    private OrganicEffects() {}

    // Three tongues share a hot base. The wave travels up the flame, not across it.
    static void fire(LedCanvas led, double t) {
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
            led.light[i] = min(0.84, heat * (0.78 + shimmer)) + core
                    + 0.08 * glow(u, 8.5) * glow(h - 6, 7);
        }
        for (int n = 0; n < 9; n++) {
            double p = fract(t * (0.46 + 0.025 * n) + n * 0.618);
            double u = 7.8 * sin(n * 11.1) + 1.9 * sin(7.5 * p + n);
            led.point(u, 5 - 19 * p, 0.62, 0.88 * sin(PI * p));
        }
    }

    static void eye(LedCanvas led, double t) {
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
            led.light[i] = almond + smooth(-edge) * (pattern + 1.4 * reflection);
        }
        for (int n = 0; n < 7; n++) {
            double a = (n - 3) * 0.33;
            double u = sin(a), v = cos(a);
            double length = 0.7 + 1.6 * sq(cos(n * PI / 2));
            led.stroke(9.8 * u, -8.4 * v, (9.8 + length) * u, -(8.4 + length) * v,
                    0.56, open * 0.86);
            led.point(10 * u, 8.6 * v, 0.59, 0.55 * open);
        }
    }

    // A rotating double helix, tilted in the plane of the display. Rungs connect
    // opposing points. The nearer strand is brighter and occludes the farther one.
    static void dna(LedCanvas led, double t) {
        double tilt = 0.39 + 0.1 * sin(0.68 * t);
        double c = cos(tilt), s = sin(tilt);
        double step = TURN / 20.4;
        for (int n = -6; n <= 6; n++) {
            double v = n * 2.55;
            double phase = v * step - t * 1.84 + 0.72;
            double u = 5.45 * sin(phase);
            double lift = 0.55 * cos(phase);
            double dx = u * c - lift * s, dy = u * s + lift * c;
            double l = 0.51 + 0.25 * abs(sin(phase));
            led.stroke(-v * s - dx, v * c - dy, -v * s + dx, v * c + dy, 0.62, l);
        }
        for (int strand = -1; strand <= 1; strand += 2) {
            double lastX = 0, lastY = 0;
            for (int n = -28; n <= 28; n++) {
                double v = n * 0.5;
                double phase = v * step - t * 1.84 + 0.72;
                double u = strand * 5.45 * sin(phase);
                double z = strand * cos(phase);
                double x = u * c - (v + 0.55 * z) * s;
                double y = u * s + (v + 0.55 * z) * c;
                double near = 0.5 + 0.5 * z;
                if (n > -28) led.stroke(lastX, lastY, x, y, 0.66 + 0.29 * near, 0.57 + 0.61 * near);
                lastX = x;
                lastY = y;
            }
        }
    }
}
