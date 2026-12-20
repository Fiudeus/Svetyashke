package com.fiudeus.svetyashke;

import static com.fiudeus.svetyashke.LedCanvas.*;
import static java.lang.Math.*;

final class ArcaneEffects {
    private ArcaneEffects() {}

    // Two counter-rotating rings, a drawn pentagram and a travelling charge.
    static void seal(LedCanvas led, double t) {
        double theta = t * 0.55 - PI / 2;
        double breath = 0.5 + 0.5 * cos(2.4 * t);
        double radius = 7.4 + 0.35 * breath;
        for (int i : CELLS) {
            double a = A[i] + t * 0.31, r = R[i];
            double cut = smooth((cos(8 * a) + 0.84) * 4);
            double band = 0.5 + 0.5 * cos(16 * a);
            led.light[i] = glow(r - 11.43, 0.53) * cut * (0.55 + 0.34 * cos(3 * a - 2 * t))
                    + glow(r - 10.12, 0.68) * sq(sq(band)) * 0.85
                    + glow(r - radius, 0.54) * 0.4
                    + glow(r - 2.85 - breath * 0.42, 0.5) * 0.38;
        }
        for (int n = 0; n < 5; n++) {
            double a = theta + n * TURN / 5, b = a + 2 * TURN / 5;
            double px = radius * cos(a), py = radius * sin(a);
            led.stroke(px, py, radius * cos(b), radius * sin(b), 0.74, 1.05);
            led.point(px, py, 0.98, 0.68 + 0.46 * cos(t * 3.4 - n * TURN / 5));
        }
        for (int n = 0; n < 4; n++) {
            double a = -t * 0.31 + n * PI / 2;
            led.point(10.88 * cos(a), 10.88 * sin(a), 0.86, 0.97);
        }
        led.point(0, 0, 0.68 + breath * 0.74, 1.08);
    }

    // Fourfold symmetry makes integer quarter-turns meet seamlessly across cycles.
    static void greaterSeal(LedCanvas led, double t) {
        double age = (t + 0.95) % 7.2;
        double charge = smooth((age - 4.0) / 1.42) * smooth((6.11 - age) / 0.54);
        double release = glow(age - 5.8, 0.31);
        double wave = (age - 5.56) * 10.6;
        for (int band = 0; band < 3; band++) {
            double lock = 4.26 + 0.59 * band;
            double sweep = smooth(age / lock);
            double angle = (band == 1 ? -4 : 3 + band) * (PI / 2) * sweep;
            double radius = 11.04 - 3.44 * band;
            double snap = glow(age - lock, 0.22);
            for (int i : CELLS) {
                double r = R[i], a = A[i] - angle;
                double arch = smooth((0.91 - cos(4 * a)) * 3.7);
                double ticks = pow(0.5 + 0.5 * cos(16 * a), 5);
                double stroke = glow(r - radius, 0.62) * arch * (0.69 + 0.32 * ticks + 0.26 * snap);
                led.light[i] += stroke;
            }
            for (int n = 0; n < 4; n++) {
                double a = angle + n * PI / 2;
                double u = cos(a), v = sin(a);
                double x = radius * u, y = radius * v;
                // Inward chevrons outside, outward chevrons in the middle, four studs inside.
                if (band < 2) {
                    double tip = band == 0 ? -1.38 : 1.2;
                    for (int side = -1; side <= 1; side += 2) {
                        led.stroke(x + tip * u, y + tip * v,
                                x - 0.5 * tip * u - 1.51 * side * v,
                                y - 0.5 * tip * v + 1.51 * side * u, 0.6, 0.99);
                    }
                } else {
                    led.stroke(x * 0.69, y * 0.69, x * 1.24, y * 1.24, 0.59, 0.99);
                }
                double spark = 0.21 + 0.74 * snap + 0.36 * charge;
                led.point(x, y, 1.12, spark);
            }
        }
        for (int i : CELLS) {
            double r = R[i], a = A[i];
            double cross = glow(min(abs(x(i)), abs(y(i))), 0.72);
            double pulse = 0.6 + 0.4 * cos(t * TURN / 1.8);
            double star = 0.98 * glow(r, 1.08 + pulse * 0.81);
            double blast = glow(r - wave, 0.94) * (0.91 + 0.23 * cos(8 * a));
            led.light[i] += star + charge * cross * 0.84 + release * glow(r, 4.5)
                    + smooth(wave / 2) * blast;
        }
    }

    // Use the same fracture profile on both lips, so they fit when the split heals.
    private static final double[] CRACK = { 5.6, 3.4, 5.05, 1.2, 1.93, -0.56, 0.0,
            -2.8, -1.3, -4.42, -3.6, -5.98, -5.12 };

    static void rift(LedCanvas led, double t) {
        double age = (t + 0.8) % 5.6;
        double front = smooth(age / 1.09) * smooth((5.6 - age) / 1.0);
        double split = smooth((age - 0.88) / 1.12) * smooth((4.92 - age) / 1.04);
        double crackle = 0.56 + 0.24 * sin(13 * t) + 0.2 * sin(19.4 * t);
        double hot = glow(age - 1.09, 0.22) + glow(age - 4.87, 0.26);
        for (int side = -1; side <= 1; side += 2) {
            double previous = 0;
            for (int n = 0; n < CRACK.length; n++) {
                double y = 2 * n - 12;
                double gap = (3.2 + 0.48 * sin(n + t * 3.8)) * split * (1 - sq(y / 12));
                double x = CRACK[n] + side * gap;
                double power = 0.79 + 0.26 * cos(y - 5.1 * t) + hot * 0.3;
                if (n != 0) {
                    double intensity = smooth((front * 14 - abs(y - 1)) / 2.6);
                    led.stroke(previous, y - 2, x, y, 1.52, 0.33 * intensity * power);
                    led.stroke(previous, y - 2, x, y, 0.67, 1.14 * intensity * power);
                    led.point(x, y, 0.73, (0.22 + hot * 0.42) * intensity);
                }
                previous = x;
                if ((n + side) % 3 != 0 || n < 2 || n > 10) continue;
                double reach = smooth((front * 12 - abs(y) - 1) / 3.5);
                double intensity = reach * (0.77 + 0.25 * sin(n * 4 - t * 6.1) + 0.1 * crackle);
                // Fork out from the travelling fracture, then let each branch dim separately.
                double direction = y > 0 ? 1 : -1;
                double x1 = x + 3.4 * side * reach, y1 = y + 0.85 * direction * reach;
                double x2 = x1 + 0.85 * side * reach, y2 = y1 + 2.65 * direction * reach;
                led.stroke(x, y, x1, y1, 0.57, intensity);
                led.stroke(x1, y1, x2, y2, 0.61, intensity * 0.9);
                led.stroke(x2, y2, x2 + 3.2 * side, y2 + direction * 0.9, 0.55, intensity * 0.84);
                led.stroke(x1, y1, x1 + side * 2.35, y1 - direction * 1.76, 0.53, intensity * 0.7);
            }
        }
        // Particles detach from the broken rim. The gap between the two halves stays dark.
        for (int n = 0; n < 15; n++) {
            double p = fract(t * (0.59 + 0.015 * n) + n * 0.618);
            double y = 7.8 * sin(n * 5.1) - 3 * p;
            int side = n % 2 == 0 ? 1 : -1;
            double x = -0.39 * y + side * (2.9 + 7.3 * p);
            led.point(x, y, 0.68, split * sin(PI * p) * (0.71 + 0.17 * crackle));
        }
        // A local discharge jumps from one side of the rift to the other.
        double arc = split * pow(0.5 + 0.5 * cos(5.8 * t + 0.1), 3);
        double yMid = 3.55 * sin(2.24 * t);
        double xMid = -0.4 * yMid;
        double kink = 1.12 + 0.4 * cos(16 * t);
        led.stroke(xMid - 3.6, yMid + kink, xMid + 0.55, yMid - kink, 0.52, arc);
        led.stroke(xMid + 0.55, yMid - kink, xMid - 0.55, yMid + kink, 0.52, arc);
        led.stroke(xMid - 0.55, yMid + kink, xMid + 3.6, yMid - 0.62, 0.52, arc);
        double spark = (1 - split) * (0.92 + 0.15 * crackle);
        led.point(0, 0, 1.19 + hot, spark);
        led.stroke(-3.35, 0, 3.35, 0, 0.59, spark * 0.86);
    }
}
