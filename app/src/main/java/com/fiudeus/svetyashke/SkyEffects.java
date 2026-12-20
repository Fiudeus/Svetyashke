package com.fiudeus.svetyashke;

import static com.fiudeus.svetyashke.LedCanvas.*;
import static java.lang.Math.*;

final class SkyEffects {
    private SkyEffects() {}

    // A projected disk crosses in front of the shadow. Its far rim folds over the top.
    static void horizon(LedCanvas led, double t) {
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
            led.light[i] = sky + disk + glow(v - pitch * 8, 0.63) * glow(u, 5) * 0.5;
        }
        for (int n = 0; n < 4; n++) {
            double a = t * (1.28 + n * 0.17) + n * 1.92;
            double u = (8 + n) * cos(a), v = (8 + n) * pitch * sin(a);
            double visibility = v >= 0 ? 1 : smooth((abs(u) - 5.8) / 2.6);
            led.point(c * u - s * v, s * u + c * v, 0.77, 0.66 * visibility);
        }
    }

    static void stars(LedCanvas led, double t) {
        for (int n = 1; n <= 43; n++) {
            double z = sqrt(fract(n * 0.61803));
            double angle = n * 2.05 + 1.75 * sin(n * 44.4) + 0.032 * t * (1 + z);
            double u = 12 * z * cos(angle), v = 12 * z * sin(angle);
            double flash = 0.52 + 0.48 * sin(t * (1.4 + n % 7 * 0.19) + n * 11.47);
            // Keep the six large stars apart in their initial sky positions.
            if (n == 4 || n == 7 || n == 15 || n == 17 || n == 34 || n == 41) {
                double length = 1.25 + 1.55 * flash;
                double strength = 0.36 + 0.69 * flash;
                led.stroke(u, v - length, u, v + length, 0.65, strength);
                led.stroke(u - 0.76 * length, v, u + 0.76 * length, v, 0.61, strength);
                led.point(u, v, 0.88, strength);
            } else {
                led.point(u, v, 0.58 + 0.12 * flash, 0.15 + 0.5 * flash);
            }
        }
        double epoch = (t + 0.85) / 2.85;
        double p = fract(epoch) * 1.75;
        if (p > 1.1) return;
        double offset = 4.6 * sin(2.4 * floor(epoch) + 0.6);
        for (int n = 0; n < 20; n++) {
            double d = 17 - 40 * p + n * 0.5;
            led.point(0.83 * d, offset - 0.56 * d, n == 0 ? 0.93 : 0.62,
                    n == 0 ? 1.1 : 0.48 * sq(1 - n / 20.0));
        }
    }

    static void pulsar(LedCanvas led, double t) {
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
            led.light[i] = core + halo + beam * (0.94 + pulse * 0.28) + field;
        }
    }
}
