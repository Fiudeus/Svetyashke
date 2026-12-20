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
}
