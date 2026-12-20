package com.fiudeus.svetyashke;

import static com.fiudeus.svetyashke.LedCanvas.*;
import static java.lang.Math.*;

/** Reusable projection buffers for the 16 vertices of a four-dimensional cube. */
final class GeometryEffects {
    private final double[] px = new double[16];
    private final double[] py = new double[16];
    private final double[] depth = new double[16];

    void tesseract(LedCanvas led, double t) {
        // Rotate in ZW to exchange the inner and outer cube, then in XW.
        double zw = t * 0.66 + 0.1, xw = 0.37 * sin(t * 0.94);
        double yaw = 0.46 + 0.19 * sin(t * 0.77);
        double pitch = -0.34 - 0.16 * cos(0.6 * t);
        double roll = 0.18 * sin(0.46 * t);
        double extent = 0;
        for (int n = 0; n < 16; n++) {
            double x = (n & 1) == 0 ? -1 : 1;
            double y = (n & 2) == 0 ? -1 : 1;
            double z = (n & 4) == 0 ? -1 : 1;
            double w = (n & 8) == 0 ? -1 : 1;
            double zz = z * cos(zw) - w * sin(zw);
            double ww = z * sin(zw) + w * cos(zw);
            double xx = x * cos(xw) - ww * sin(xw);
            double w4 = x * sin(xw) + ww * cos(xw);
            double u = xx * cos(yaw) - zz * sin(yaw);
            double z1 = xx * sin(yaw) + zz * cos(yaw);
            double v = y * cos(pitch) - z1 * sin(pitch);
            double z3 = y * sin(pitch) + z1 * cos(pitch);
            // Perspective division first from 4D to 3D, then from 3D to 2D.
            double scale = 1 / (1 - 0.365 * w4 - 0.085 * z3);
            px[n] = (u * cos(roll) - v * sin(roll)) * scale;
            py[n] = (u * sin(roll) + v * cos(roll)) * scale;
            depth[n] = clamp(0.5 + z3 * 0.22 + w4 * 0.19);
            extent = max(extent, hypot(px[n], py[n]));
        }
        double zoom = 11.48 / extent;
        for (int n = 0; n < 16; n++) {
            px[n] *= zoom;
            py[n] *= zoom;
        }
        // Vertices are adjacent iff exactly one coordinate differs. Draw each edge once.
        for (int n = 0; n < 16; n++) {
            for (int bit = 1; bit <= 8; bit <<= 1) {
                int m = n ^ bit;
                if (m < n) continue;
                double z = 0.5 * (depth[n] + depth[m]);
                led.stroke(px[n], py[n], px[m], py[m], 0.49 + 0.24 * z, 0.34 + 0.81 * z);
            }
            led.point(px[n], py[n], 0.73, 0.42 + 0.31 * depth[n]);
        }
    }

    // Log-polar coordinates repeat each curled arch at progressively smaller scales.
    // The bright crests pass through each layer while the whole vortex turns.
    static void portal(LedCanvas led, double t) {
        for (int i : CELLS) {
            double r = R[i];
            if (r < 1.9) continue;
            double z = log(r / 2.0);
            double a = A[i] + 1.43 * z - 0.66 * t;
            double arc = 3 * a + 0.36 * sin(3 * a + 1.35 * z);
            double depth = z / log(1.78) - 0.94 * t;
            double crest = 0.5 + 0.5 * cos(TURN * depth + 0.87 * sin(arc));
            double arm = glow(sin(0.5 * arc) * r, 1.46);
            double filigree = glow(sin(arc - 0.66) * r, 1.58) * sq(crest);
            double shell = glow(sin(PI * depth + 0.47 * cos(arc)) * r, 1.83);
            double energy = arm * (0.79 + 0.46 * crest) + 0.5 * filigree
                    + shell * (0.11 + 0.47 * sq(0.5 + 0.5 * cos(arc - 1.5)));
            led.light[i] = smooth((r - 1.85) / 1.36) * energy + 0.43 * glow(r - 2.64, 0.52);
        }
    }
}
