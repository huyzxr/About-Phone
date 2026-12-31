package com.vivo.aboutphonevideo;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.util.concurrent.ConcurrentHashMap;

/**
 * ColorOS 17 (COUI 17) G2 Squircle & Oplus Soft Capsule geometry engine
 * ported from suqi8/coui (SuperellipseCorner.kt, SoftCapsule.kt, SquirclePath.kt):
 * - Lamé superellipse |a|^n + |b|^n = 1 (weight 2.5 for cards, 3.0 for dialogs/sheets)
 * - Oplus Soft Capsule (weight 1.0 on fully rounded pills, switches, sliders, buttons)
 */
public final class CouiSquircle {
    public static final float WEIGHT_CAPSULE = 1.0f;
    public static final float WEIGHT_CIRCULAR = 2.0f;
    public static final float WEIGHT_DEFAULT_G2 = 2.45f;
    public static final float WEIGHT_NORMAL = 2.5f;   // COUI Card lists, input boxes, badges
    public static final float WEIGHT_LARGE = 3.0f;    // COUI Dialogs, sheets, highlight cards

    private static final int SEGMENTS_PER_HALF = 6;
    private static final int SEGMENTS = SEGMENTS_PER_HALF * 2;
    private static final float WEIGHT_MIN = 1f;
    private static final float WEIGHT_MAX = 8f;
    private static final float PURE_CAPSULE_WEIGHT = 1.005f;
    private static final float MIN_CAPSULE_RADIUS_PX = 2f;

    // Oplus Soft Capsule constants (libhwui g2RoundRectCommonFill)
    private static final double K_ABS = 1.0;
    private static final double K_MAX = 26.6;
    private static final double JUNCTION_X_BAND = 70.0;
    private static final double JUNCTION_Y_BAND = 60.0;
    private static final double SCALE_PER_RADIUS = 0.0125;
    private static final int ROOT_ITERATIONS = 28;
    private static final double GRADIENT_STEP = 1e-4;
    private static final int SIDE_SEGMENTS = 6;
    private static final int CAP_SEGMENTS = 12;

    private static final ConcurrentHashMap<Integer, float[]> QUARTER_CACHE = new ConcurrentHashMap<>();

    private CouiSquircle() {}

    public static Path buildPath(Path out, float left, float top, float right, float bottom,
            float radius, float weight) {
        return buildPath(out, left, top, right, bottom, radius, radius, radius, radius, weight);
    }

    public static Path buildPath(Path out, float left, float top, float right, float bottom,
            float tl, float tr, float br, float bl, float weight) {
        if (out == null) {
            out = new Path();
        } else {
            out.reset();
        }
        float width = right - left;
        float height = bottom - top;
        if (!(width > 0f) || !(height > 0f)) {
            return out;
        }
        float halfMin = Math.min(width, height) * 0.5f;
        float rTL = clampRadius(tl, halfMin);
        float rTR = clampRadius(tr, halfMin);
        float rBR = clampRadius(br, halfMin);
        float rBL = clampRadius(bl, halfMin);

        if (rTL <= 0f && rTR <= 0f && rBR <= 0f && rBL <= 0f) {
            out.addRect(left, top, right, bottom, Path.Direction.CW);
            return out;
        }

        boolean fullyRounded = isFullyRounded(tl, tr, br, bl, halfMin);
        float resolvedWeight = resolveWeight(weight, fullyRounded);

        if (resolvedWeight < 2f && fullyRounded && halfMin >= MIN_CAPSULE_RADIUS_PX) {
            appendSoftCapsule(out, left, top, width, height, capsuleMix(resolvedWeight));
            return out;
        }

        float[] q = unitQuarter(Math.max(resolvedWeight, 2f));
        out.moveTo(left + rTL, top);
        out.lineTo(right - rTR, top);
        if (rTR > 0f) {
            appendCorner(out, q, right - rTR, top + rTR, 0f, -1f, 1f, 0f, rTR);
        }
        out.lineTo(right, bottom - rBR);
        if (rBR > 0f) {
            appendCorner(out, q, right - rBR, bottom - rBR, 1f, 0f, 0f, 1f, rBR);
        }
        out.lineTo(left + rBL, bottom);
        if (rBL > 0f) {
            appendCorner(out, q, left + rBL, bottom - rBL, 0f, 1f, -1f, 0f, rBL);
        }
        out.lineTo(left, top + rTL);
        if (rTL > 0f) {
            appendCorner(out, q, left + rTL, top + rTL, -1f, 0f, 0f, -1f, rTL);
        }
        out.close();
        return out;
    }

    private static float clampRadius(float r, float halfMin) {
        if (Float.isNaN(r) || r <= 0f) return 0f;
        return Math.min(r, Math.max(halfMin, 0f));
    }

    private static boolean isFullyRounded(float tl, float tr, float br, float bl, float halfMin) {
        return Math.abs(tr - tl) <= 0.01f
                && Math.abs(br - tl) <= 0.01f
                && Math.abs(bl - tl) <= 0.01f
                && tl >= halfMin - 0.5f;
    }

    private static float resolveWeight(float weight, boolean fullyRounded) {
        if (weight == 0f) {
            return fullyRounded ? WEIGHT_CAPSULE : WEIGHT_DEFAULT_G2;
        }
        if (Float.isNaN(weight)) {
            return WEIGHT_NORMAL;
        }
        return Math.max(WEIGHT_MIN, Math.min(WEIGHT_MAX, weight));
    }

    private static float capsuleMix(float weight) {
        if (weight >= 2f) return -1f;
        if (weight <= PURE_CAPSULE_WEIGHT) return 1f;
        float x = Math.max(0f, Math.min(1f, (weight - 2f) / (1f - 2f)));
        return x * x * (3f - 2f * x);
    }

    private static float[] unitQuarter(float weight) {
        int key = Math.round(weight * 100f);
        float[] cached = QUARTER_CACHE.get(key);
        if (cached != null) return cached;

        double n = Math.max(2.0, key / 100.0);
        float[] out = new float[SEGMENTS * 6];
        double mid = Math.pow(2.0, -1.0 / n);
        double step = mid / SEGMENTS_PER_HALF;
        int idx = 0;

        for (int i = 0; i < SEGMENTS_PER_HALF; i++) {
            double a0 = step * i;
            double a1 = step * (i + 1);
            double b0 = lpComplement(a0, n);
            double b1 = lpComplement(a1, n);
            double d0 = lpComplementSlope(a0, n);
            double d1 = lpComplementSlope(a1, n);
            double h = step / 3.0;
            out[idx++] = (float) (a0 + h);
            out[idx++] = (float) (b0 + h * d0);
            out[idx++] = (float) (a1 - h);
            out[idx++] = (float) (b1 - h * d1);
            out[idx++] = (float) a1;
            out[idx++] = (float) b1;
        }
        for (int i = 0; i < SEGMENTS_PER_HALF; i++) {
            double b0 = step * (SEGMENTS_PER_HALF - i);
            double b1 = step * (SEGMENTS_PER_HALF - i - 1);
            double a0 = lpComplement(b0, n);
            double a1 = lpComplement(b1, n);
            double d0 = lpComplementSlope(b0, n);
            double d1 = lpComplementSlope(b1, n);
            double h = -step / 3.0;
            out[idx++] = (float) (a0 + h * d0);
            out[idx++] = (float) (b0 + h);
            out[idx++] = (float) (a1 - h * d1);
            out[idx++] = (float) (b1 - h);
            out[idx++] = (float) a1;
            out[idx++] = (float) b1;
        }
        out[out.length - 2] = 1f;
        out[out.length - 1] = 0f;
        QUARTER_CACHE.putIfAbsent(key, out);
        return out;
    }

    private static double lpComplement(double x, double n) {
        double clamped = Math.max(0.0, x);
        return Math.pow(Math.max(0.0, 1.0 - Math.pow(clamped, n)), 1.0 / n);
    }

    private static double lpComplementSlope(double x, double n) {
        if (x <= 0.0) return 0.0;
        double rest = Math.max(1e-12, 1.0 - Math.pow(x, n));
        return -Math.pow(x, n - 1.0) * Math.pow(rest, 1.0 / n - 1.0);
    }

    private static void appendCorner(Path path, float[] q,
            float cx, float cy, float ux, float uy, float vx, float vy, float r) {
        for (int i = 0; i < q.length; i += 6) {
            float c1x = cx + r * (q[i] * vx + q[i + 1] * ux);
            float c1y = cy + r * (q[i] * vy + q[i + 1] * uy);
            float c2x = cx + r * (q[i + 2] * vx + q[i + 3] * ux);
            float c2y = cy + r * (q[i + 2] * vy + q[i + 3] * uy);
            float ex = cx + r * (q[i + 4] * vx + q[i + 5] * ux);
            float ey = cy + r * (q[i + 4] * vy + q[i + 5] * uy);
            path.cubicTo(c1x, c1y, c2x, c2y, ex, ey);
        }
    }

    // ---- Oplus Soft Capsule ----

    private static double capsuleDistance(double u, double v, double halfLong, double halfShort, double mix) {
        double r = halfShort;
        double a = Math.max(halfLong - r, 0.0);
        double qx = Math.sqrt(u * u + K_ABS * K_ABS);
        double qy = Math.sqrt(v * v + K_ABS * K_ABS);
        double scale = r * SCALE_PER_RADIUS;
        double kMax = Math.max(K_MAX * scale, 1e-4);
        double xBand = Math.max(JUNCTION_X_BAND * scale, 1e-3);
        double yBand = Math.max(JUNCTION_Y_BAND * scale, 1e-3);
        double s = qx - a;
        double xHard = Math.max(s, 0.0);
        double xSoft = 0.5 * (s + Math.sqrt(s * s + kMax * kMax));
        double wx = 1.0 - smoothstep(0.0, xBand, Math.abs(s));
        double wy = smoothstep(r - yBand, r, qy);
        double w = Math.max(0.0, Math.min(1.0, wx * wy));
        double x = xHard + (xSoft - xHard) * w;
        double capsule = Math.sqrt(x * x + qy * qy) - r;
        if (mix >= 1.0) return capsule;

        double cx = Math.abs(u) - a;
        double cy = Math.abs(v);
        double mx = Math.max(cx, 0.0);
        double my = Math.max(cy, 0.0);
        double round = Math.sqrt(mx * mx + my * my) + Math.min(Math.max(cx, cy), 0.0) - r;
        return round + (capsule - round) * mix;
    }

    private static double smoothstep(double edge0, double edge1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    private static double rootAlongRay(double ox, double oy, double dx, double dy,
            double halfLong, double halfShort, double mix) {
        double lo = 0.0;
        double hi = halfShort * 1.5 + 2.0 * K_ABS;
        for (int i = 0; i < ROOT_ITERATIONS; i++) {
            double mid = (lo + hi) * 0.5;
            if (capsuleDistance(ox + mid * dx, oy + mid * dy, halfLong, halfShort, mix) < 0.0) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return (lo + hi) * 0.5;
    }

    private static double[] gradient(double u, double v, double halfLong, double halfShort, double mix) {
        double h = GRADIENT_STEP;
        double du = capsuleDistance(u + h, v, halfLong, halfShort, mix)
                - capsuleDistance(u - h, v, halfLong, halfShort, mix);
        double dv = capsuleDistance(u, v + h, halfLong, halfShort, mix)
                - capsuleDistance(u, v - h, halfLong, halfShort, mix);
        return new double[]{du / (2.0 * h), dv / (2.0 * h)};
    }

    private static double[] sampleSide(double u, double halfLong, double halfShort, double mix) {
        double v = rootAlongRay(u, 0.0, 0.0, 1.0, halfLong, halfShort, mix);
        double[] g = gradient(u, v, halfLong, halfShort, mix);
        return new double[]{u, v, 1.0, -g[0] / g[1]};
    }

    private static double[] sampleCap(double theta, double a, double halfLong, double halfShort, double mix) {
        double dx = Math.cos(theta);
        double dy = Math.sin(theta);
        double rho = rootAlongRay(a, 0.0, dx, dy, halfLong, halfShort, mix);
        double x = a + rho * dx;
        double y = rho * dy;
        double[] g = gradient(x, y, halfLong, halfShort, mix);
        double rhoPrime = -rho * (-g[0] * dy + g[1] * dx) / (g[0] * dx + g[1] * dy);
        return new double[]{x, y, rhoPrime * dx - rho * dy, rhoPrime * dy + rho * dx};
    }

    private static void appendSoftCapsule(Path path, float left, float top, float width, float height, float mix) {
        boolean vertical = height > width;
        double halfLong = (vertical ? height : width) * 0.5;
        double halfShort = (vertical ? width : height) * 0.5;
        double r = halfShort;
        double a = Math.max(halfLong - r, 0.0);
        double xBand = Math.max(JUNCTION_X_BAND * r * SCALE_PER_RADIUS, 1e-3);
        double flatEnd = Math.max(a - xBand - K_ABS, 0.0);

        double[] start = sampleSide(0.0, halfLong, halfShort, mix);
        int maxSegs = 1 + SIDE_SEGMENTS + CAP_SEGMENTS;
        double[][] segs = new double[maxSegs][];
        int count = 0;

        if (flatEnd > 0.0) {
            segs[count++] = new double[]{
                    start[0] + (flatEnd - start[0]) / 3.0, start[1],
                    start[0] + (flatEnd - start[0]) * 2.0 / 3.0, start[1],
                    flatEnd, start[1]
            };
        }
        if (a > flatEnd) {
            double step = (a - flatEnd) / SIDE_SEGMENTS;
            double[] p0 = sampleSide(flatEnd, halfLong, halfShort, mix);
            for (int i = 1; i <= SIDE_SEGMENTS; i++) {
                double u = (i == SIDE_SEGMENTS) ? a : flatEnd + step * i;
                double[] p1 = sampleSide(u, halfLong, halfShort, mix);
                double k = step / 3.0;
                segs[count++] = new double[]{
                        p0[0] + p0[2] * k, p0[1] + p0[3] * k,
                        p1[0] - p1[2] * k, p1[1] - p1[3] * k,
                        p1[0], p1[1]
                };
                p0 = p1;
            }
        }
        double capStep = (-Math.PI * 0.5) / CAP_SEGMENTS;
        double[] p0 = sampleCap(Math.PI * 0.5, a, halfLong, halfShort, mix);
        for (int i = 1; i <= CAP_SEGMENTS; i++) {
            double theta = (i == CAP_SEGMENTS) ? 0.0 : Math.PI * 0.5 + capStep * i;
            double[] p1 = sampleCap(theta, a, halfLong, halfShort, mix);
            double k = capStep / 3.0;
            segs[count++] = new double[]{
                    p0[0] + p0[2] * k, p0[1] + p0[3] * k,
                    p1[0] - p1[2] * k, p1[1] - p1[3] * k,
                    p1[0], p1[1]
            };
            p0 = p1;
        }

        double cx = left + width * 0.5;
        double cy = top + height * 0.5;
        int[][] quadrants = {{1, 1}, {1, -1}, {-1, -1}, {-1, 1}};
        path.moveTo(
                mapX(cx, vertical, start[0], start[1], 1, 1),
                mapY(cy, vertical, start[0], start[1], 1, 1));
        for (int qi = 0; qi < 4; qi++) {
            int su = quadrants[qi][0];
            int sv = quadrants[qi][1];
            if (qi % 2 == 0) {
                for (int i = 0; i < count; i++) {
                    double[] s = segs[i];
                    path.cubicTo(
                            mapX(cx, vertical, s[0], s[1], su, sv), mapY(cy, vertical, s[0], s[1], su, sv),
                            mapX(cx, vertical, s[2], s[3], su, sv), mapY(cy, vertical, s[2], s[3], su, sv),
                            mapX(cx, vertical, s[4], s[5], su, sv), mapY(cy, vertical, s[4], s[5], su, sv));
                }
            } else {
                for (int i = count - 1; i >= 0; i--) {
                    double[] s = segs[i];
                    double ex = (i == 0) ? start[0] : segs[i - 1][4];
                    double ey = (i == 0) ? start[1] : segs[i - 1][5];
                    path.cubicTo(
                            mapX(cx, vertical, s[2], s[3], su, sv), mapY(cy, vertical, s[2], s[3], su, sv),
                            mapX(cx, vertical, s[0], s[1], su, sv), mapY(cy, vertical, s[0], s[1], su, sv),
                            mapX(cx, vertical, ex, ey, su, sv), mapY(cy, vertical, ex, ey, su, sv));
                }
            }
        }
        path.close();
    }

    private static float mapX(double cx, boolean vertical, double u, double v, int su, int sv) {
        return (float) (cx + (vertical ? sv * v : su * u));
    }

    private static float mapY(double cy, boolean vertical, double u, double v, int su, int sv) {
        return (float) (cy + (vertical ? su * u : -sv * v));
    }

    /** Crisp COUI 17 G2 squircle / soft-capsule Drawable with per-corner radii and optional stroke. */
    public static final class SquircleDrawable extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private float rTL, rTR, rBR, rBL;
        private float weight;
        private float strokeWidthPx;
        private int lastW = -1;
        private int lastH = -1;

        public SquircleDrawable(int fillColor, float radiusPx, float weight) {
            this(fillColor, radiusPx, radiusPx, radiusPx, radiusPx, weight, 0, 0f);
        }

        public SquircleDrawable(int fillColor, float radiusPx, float weight, int strokeColor, float strokeWidthPx) {
            this(fillColor, radiusPx, radiusPx, radiusPx, radiusPx, weight, strokeColor, strokeWidthPx);
        }

        public SquircleDrawable(int fillColor, float tl, float tr, float br, float bl,
                float weight, int strokeColor, float strokeWidthPx) {
            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(fillColor);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setColor(strokeColor);
            strokePaint.setStrokeWidth(strokeWidthPx);
            this.rTL = tl;
            this.rTR = tr;
            this.rBR = br;
            this.rBL = bl;
            this.weight = weight;
            this.strokeWidthPx = strokeWidthPx;
        }

        public void setFillColor(int color) {
            if (fillPaint.getColor() != color) {
                fillPaint.setColor(color);
                invalidateSelf();
            }
        }

        public void setStroke(int color, float widthPx) {
            strokePaint.setColor(color);
            strokePaint.setStrokeWidth(widthPx);
            strokeWidthPx = widthPx;
            lastW = -1;
            invalidateSelf();
        }

        public void setCorner(float radiusPx, float weight) {
            this.rTL = this.rTR = this.rBR = this.rBL = radiusPx;
            this.weight = weight;
            lastW = -1;
            invalidateSelf();
        }

        private void ensurePath(Rect b) {
            int w = b.width();
            int h = b.height();
            if (w == lastW && h == lastH) return;
            lastW = w;
            lastH = h;
            float inset = strokeWidthPx * 0.5f;
            buildPath(path, b.left + inset, b.top + inset, b.right - inset, b.bottom - inset,
                    rTL, rTR, rBR, rBL, weight);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            super.onBoundsChange(bounds);
            lastW = -1;
        }

        @Override
        public void draw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            Rect b = getBounds();
            if (b.isEmpty()) return;
            ensurePath(b);
            canvas.drawPath(path, fillPaint);
            if (strokeWidthPx > 0f && (strokePaint.getColor() >>> 24) > 0) {
                canvas.drawPath(path, strokePaint);
            }
        }

        @Override
        public void getOutline(Outline outline) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            ensurePath(b);
            if (Build.VERSION.SDK_INT >= 30) {
                outline.setPath(path);
            } else {
                float avgR = Math.max(Math.max(rTL, rTR), Math.max(rBR, rBL));
                outline.setRoundRect(b, Math.min(avgR, Math.min(b.width(), b.height()) * 0.5f));
            }
        }

        @Override
        public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            fillPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        @SuppressWarnings("deprecation")
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
