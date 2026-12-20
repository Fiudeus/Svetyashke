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
            double arc = glow(r - rim - bend, 0.82) * (0.54 + 0.43 * sweep - 0.14 * cos(a));
            double corona = glow(r - rim - bend, 2.05) * (0.1 + 0.1 * sweep);
            double ring = glow(r - 4.8, 0.49) * (0.5 + 0.15 * sin(2 * a - t * 2));
            double sky = smooth((r - 4.35) / 0.9) * (ring + arc + corona);
            double ellipse = hypot(u, v / pitch);
            double phase = atan2(v / pitch, u) - t * 1.9;
            double ripple = sin(2.22 * ellipse + 2 * phase + 0.48 * sin(5 * phase + t));
            double gas = (0.82 + 0.25 * ripple + 0.15 * sin(5 * phase - ellipse)) *
                    (0.88 - 0.22 * u / 11);
            double disk = glow(ellipse - 8.9, 3.9) * smooth((ellipse - 4.7) / 1.7) * gas;
            if (v < 0) disk *= smooth((abs(u) - 5.1) / 2.3) * 0.66;
            // A fine, lensed underside and a pair of bright knots tracing the upper arc.
            double underside = 0.4 * glow(r - 6.6 + 0.26 * cos(2 * a), 0.6)
                    * smooth((v - 2.5) / 3.4) * (0.7 - 0.3 * cos(a));
            double ridge = glow(r - rim - bend - 0.88, 0.6) * smooth(-v / 3.0);
            double hot = pow(0.5 + 0.5 * cos(2 * a - 2.95 * t), 5);
            double front = glow(v - pitch * 8, 0.67) * glow(u, 5.3) * 0.56;
            led.light[i] = sky + disk + front + underside + ridge * (0.13 + 0.65 * hot);
        }
        for (int n = 0; n < 4; n++) {
            double a = t * (2.06 - n * 0.2) + n * 1.92;
            double u = (8 + n) * cos(a), v = (8 + n) * pitch * sin(a);
            double visibility = v >= 0 ? 1 : smooth((abs(u) - 5.8) / 2.6);
            led.point(c * u - s * v, s * u + c * v, 0.87, 0.79 * visibility);
        }
    }

    static void stars(LedCanvas led, double t) {
        // A sparse sky leaves the streaks legible against unlit LEDs.
        for (int n = 1; n <= 23; n++) {
            double z = sqrt(fract(n * 0.61803));
            double a = n * 2.05 + 1.75 * sin(n * 44.4) + 0.029 * t;
            double u = 12 * z * cos(a), v = 12 * z * sin(a);
            double twinkle = 0.5 + 0.5 * sin(t * (1.1 + n % 5 * 0.28) + n * 11.47);
            double l = 0.16 + 0.47 * sq(twinkle);
            led.point(u, v, 0.63, l);
            if (n == 4 || n == 6 || n == 17) {
                led.stroke(u, v - 1.54, u, v + 1.54, 0.53, l);
                led.stroke(u - 1.13, v, u + 1.13, v, 0.53, l);
            }
        }
        meteor(led, t / 2.18 + 0.42, 0, 0.74, 1.0);
        meteor(led, t / 2.18 + 0.92, -4.45, 0.82, 0.86);
        meteor(led, t / 2.46 + 0.34, 6.5, 0.68, 0.81);
        meteor(led, t / 1.91 + 0.56, -8.3, 0.80, 0.58);
    }

    private static void meteor(LedCanvas led, double epoch, double lane, double angle, double size) {
        double id = floor(epoch), age = fract(epoch);
        double across = lane + 1.68 * sin(3.72 * id + lane);
        double along = -15 + 44 * age;
        double dx = -cos(angle), dy = sin(angle);
        double px = along * dx + across * dy, py = along * dy - across * dx;
        double length = 15 * size;
        double power = size * (0.95 + 0.09 * sin(10 * age + id));
        for (int i : CELLS) {
            double u = px - x(i), v = py - y(i);
            double back = u * dx + v * dy;
            if (back < 0 || back > length) continue;
            double d = u * dy - v * dx;
            double f = 1 - back / length;
            double tail = glow(d, 0.52 + 0.43 * f) + 0.22 * glow(d, 1.9);
            led.light[i] += power * tail * f;
        }
        led.point(px, py, 0.6 + 0.42 * size, 1.48 * power);
        if (size < 0.9) return;
        led.point(px, py, 2.03, 0.22);
        // A short starburst at the leading edge and detached fragments in its wake.
        double flare = 1.75 + 0.9 * glow(along - 1, 4);
        led.stroke(px - flare, py, px + flare, py, 0.55, 0.86);
        led.stroke(px, py - flare, px, py + flare, 0.55, 0.86);
        for (int n = 0; n < 6; n++) {
            double ageSpark = fract(4.1 * age + n * 0.619);
            double drift = (n % 2 == 0 ? 1 : -1) * (1 + ageSpark * 2.6);
            double lag = 1.6 + ageSpark * 11;
            led.point(px - lag * dx + drift * dy, py - lag * dy - drift * dx, 0.64,
                    0.83 * sin(PI * ageSpark) * (1 - 0.44 * ageSpark));
        }
    }

    // Oblique rotator. Spin and magnetic axes meet at 55 degrees, as does
    // the spin axis and the line of sight. One pole faces the viewer once per spin.
    static void pulsar(LedCanvas led, double t) {
        double phase = TURN * (t / 2.72);
        double s = sin(toRadians(55)), c = cos(toRadians(55));
        double mx = s * cos(phase), my = s * c * (sin(phase) - 1);
        double depth = c * c + s * s * sin(phase);
        double projected = hypot(mx, my);
        double a = atan2(my, mx) - 0.49;
        double dx = cos(a), dy = sin(a);
        double pulse = exp(-11 * (1 - depth));
        double sideOn = smooth(projected / 0.48);
        double reach = 13 * projected;
        for (int i : CELLS) {
            double x = x(i), y = y(i), r = R[i];
            double u = dx * x + dy * y, v = dx * y - dy * x;
            double axial = abs(u);
            double side = u > 0 ? 1.0 : -1.0;
            double width = 0.36 + 0.14 * axial + 0.8 * abs(depth);
            double edge = glow(abs(v) - width * 0.82, 0.51);
            double spine = glow(v, 0.59 + 0.032 * axial);
            double cone = 0.5 * glow(v, width) + 0.42 * edge + 0.62 * spine;
            double flow = 0.82 + 0.18 * sin(1.3 * axial - 5 * phase);
            double beam = cone * flow * (0.93 + 0.42 * side * depth)
                    * smooth((reach - axial + 1.1) / 2.3) * smooth((axial - 1.4) / 1.8);
            // Meridional sections of dipole field lines, r = L sin²(theta).
            double q = sq(v) / max(0.001, r * r);
            double field = 0.8 * glow(r - 9.9 * q, 0.94)
                    + 0.52 * glow(r - 6.75 * q, 0.88);
            double current = sq(0.5 + 0.5 * sin(3 * atan2(u, abs(v)) + 3 * phase));
            field *= (0.62 + 0.53 * current) * smooth((r - 2) / 1.6);
            double star = (0.86 + 0.16 * cos(1.31 * u - phase)) * smooth((3.1 - r) / 1.4);
            double rim = 0.44 * glow(r - 2.64, 0.54) + 0.10 * glow(r, 4.1);
            double flash = pulse * (1.15 * glow(r, 4.5) + 0.73 * glow(r - 5, 1.2)
                    + 0.72 * (glow(x, 0.77) + glow(y, 0.77)) * glow(r, 9.7));
            led.light[i] = star + rim + sideOn * (beam + field) + flash;
        }
        for (int pole = -1; pole <= 1; pole += 2) {
            double offset = pole * 2.56 * projected;
            led.point(offset * dx, offset * dy, 1.0, 0.77 * (1 + pole * depth));
        }
    }

    // One slow cycle: infall, collapse, shock front, drifting ejecta and a new core.
    static void supernova(LedCanvas led, double t) {
        double period = 7.2;
        double age = t % period;
        double d = age - 2.05;
        double collapse = smooth((age - 1.03) / 0.96);
        double growth = smooth((age - 5.2) / 2.0);
        double envelope = 1 - collapse + growth;
        double radius = 1.14 + envelope * (2.07 + 0.27 * sin(5 * TURN * age / period));
        double flash = glow(d - 0.2, 0.18);
        double wave = 1.2 + 8.35 * d;
        double shell = 3.3 + 1.93 * d;
        double dust = smooth(d / 0.7) * smooth((4.86 - d) / 2.46);
        double phase = TURN * age / period;
        for (int i : CELLS) {
            double r = R[i], a = A[i];
            double rays = pow(abs(cos(2 * a + 0.13)), 14);
            double star = smooth((radius + 0.84 - r) / 1.46)
                    + (0.37 + 0.46 * rays) * glow(r, radius * 1.72);
            double burst = flash * (glow(r, 6.3) + 1.28 * rays * glow(r, 13.4)
                    + 0.52 * pow(abs(sin(2 * a + 0.13)), 20) * glow(r, 9));
            double ripple = 0.43 * sin(5 * a + phase) + 0.22 * cos(9 * a - phase);
            double shock = smooth(d / 0.22) * (0.91 * glow(r - wave - ripple, 0.83)
                    + 0.32 * glow(r - 0.78 * wave, 1.65));
            double wisps = 0.49 + 0.31 * sin(7 * a + r * 0.81 - phase)
                    + 0.21 * cos(13 * a + phase + ripple);
            led.light[i] = star + burst + shock + dust * wisps * glow(r - shell - ripple * 2, 2.04);
        }
        for (int n = 0; n < 27; n++) {
            double a = n * 2.39996 + 0.06 * d;
            double r = 0.85 + (1.7 + 5.75 * fract(n * 0.618)) * d;
            led.point(r * cos(a), r * sin(a), 0.69, dust * (0.9 + 0.24 * sin(n + d * 4)));
        }
        // Feed material back into the star across the loop boundary.
        double inward = age > 5 ? age - period : age;
        if (inward < -2 || inward > 2) return;
        for (int n = 0; n < 10; n++) {
            double p = smooth((inward + 2 - n * 0.15) / 2.55);
            double a = n * 2.4 + p * 1.95;
            double r = 13 - 12 * p;
            led.point(r * cos(a), r * sin(a), 0.8, sin(PI * p) * 0.93);
        }
    }
}
