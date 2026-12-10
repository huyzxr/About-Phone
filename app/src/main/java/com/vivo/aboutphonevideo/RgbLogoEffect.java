package com.vivo.aboutphonevideo;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

/**
 * Evolution X style LED logo engine supporting independent layering of:
 *  - Interior Fill Style:
 *      STYLE_RAINBOW (0): Classic Evolution X flowing rainbow RGB
 *      STYLE_CYBER   (1): Cyber Neon (Cyan -> Blue -> Violet -> Pink)
 *      STYLE_FIRE    (2): Fire & Gold (Crimson -> Orange -> Gold -> Rose)
 *      STYLE_HOLLOW_WHITE (3): 100% Transparent hollow interior
 *  - Independent White Outline Beam (whiteOutline = true/false):
 *      Luminous white neon beam racing continuously around EVERY glyph contour
 *      and brand/PNG edge — combinable with ALL fill styles!
 */
public final class RgbLogoEffect {
    public static final int STYLE_RAINBOW = 0;
    public static final int STYLE_CYBER = 1;
    public static final int STYLE_FIRE = 2;
    public static final int STYLE_HOLLOW_WHITE = 3;

    private static final int TAG_RGB_ANIM = 0x5A705310;
    private static final int TAG_RGB_CFG = 0x5A705311;

    private static final int[] PALETTE_RAINBOW = {
            0xFFFF2A6D,
            0xFFFF8C00,
            0xFFFFE600,
            0xFF00F5A0,
            0xFF00D9F5,
            0xFF5C6BFF,
            0xFFD946EF,
            0xFFFF2A6D
    };

    private static final int[] PALETTE_CYBER = {
            0xFF00F5FF,
            0xFF3B82F6,
            0xFF8B5CF6,
            0xFFEC4899,
            0xFF06B6D4,
            0xFF00F5FF
    };

    private static final int[] PALETTE_FIRE = {
            0xFFFF2442,
            0xFFFF6B00,
            0xFFFFD000,
            0xFFFF4D8D,
            0xFFFF2442
    };

    private static final int[] PALETTE_WHITE_SHIMMER = {
            0x70FFFFFF,
            0xB8E0F2FF,
            0xFFFFFFFF,
            0xFFFFFFFF,
            0xB8E0F2FF,
            0x70FFFFFF
    };

    // Pure white shimmer beam for ALPHA_8 brand/PNG outlines (zero black RGB possible)
    private static final int[] WHITE_BEAM_WAVE = {
            0x30FFFFFF,
            0x45FFFFFF,
            0xAAFFFFFF,
            0xFFFFFFFF,
            0xFFFFFFFF,
            0xAAFFFFFF,
            0x45FFFFFF,
            0x30FFFFFF
    };

    private static final List<WeakReference<ValueAnimator>> ACTIVE_ANIMS = new LinkedList<>();
    private static final Method METHOD_VIEW_SET_NIGHT_MODE;
    private static final Method METHOD_CANVAS_SET_NIGHT_MODE;

    static {
        Method vm = null;
        Method cm = null;
        try {
            vm = View.class.getMethod("setNightMode", int.class);
        } catch (Throwable ignored) {
        }
        try {
            cm = Canvas.class.getMethod("setNightMode", int.class);
        } catch (Throwable ignored) {
        }
        METHOD_VIEW_SET_NIGHT_MODE = vm;
        METHOD_CANVAS_SET_NIGHT_MODE = cm;
    }

    private RgbLogoEffect() {}

    /**
     * Disables Vivo OriginOS automatic Night Mode / Force Dark bitmap inversion
     * (exact same API as VivoNightModeUtils.setNightMode(view, 0)).
     */
    public static void disableVivoNightMode(View v) {
        if (v == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                v.setForceDarkAllowed(false);
            }
        } catch (Throwable ignored) {
        }
        if (METHOD_VIEW_SET_NIGHT_MODE != null) {
            try {
                METHOD_VIEW_SET_NIGHT_MODE.invoke(v, 0);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void disableCanvasNightMode(Canvas c) {
        if (c != null && METHOD_CANVAS_SET_NIGHT_MODE != null) {
            try {
                METHOD_CANVAS_SET_NIGHT_MODE.invoke(c, 0);
            } catch (Throwable ignored) {
            }
        }
    }

    public static int[] paletteFor(int style) {
        if (style == STYLE_CYBER) return PALETTE_CYBER;
        if (style == STYLE_FIRE) return PALETTE_FIRE;
        if (style == STYLE_HOLLOW_WHITE) return PALETTE_WHITE_SHIMMER;
        return PALETTE_RAINBOW;
    }

    public static long durationForSpeed(int speed) {
        int s = Math.max(1, Math.min(10, speed));
        return Math.round(6300L - s * 540L);
    }

    public static int samplePalette(int[] colors, float fraction) {
        if (colors == null || colors.length == 0) return Color.WHITE;
        if (colors.length == 1) return colors[0];
        float f = fraction - (float) Math.floor(fraction);
        float scaled = f * (colors.length - 1);
        int idx = Math.min(colors.length - 2, Math.max(0, (int) scaled));
        float t = scaled - idx;
        int c0 = colors[idx];
        int c1 = colors[idx + 1];
        int r = (int) (Color.red(c0) + (Color.red(c1) - Color.red(c0)) * t);
        int g = (int) (Color.green(c0) + (Color.green(c1) - Color.green(c0)) * t);
        int b = (int) (Color.blue(c0) + (Color.blue(c1) - Color.blue(c0)) * t);
        return Color.rgb(r, g, b);
    }

    private static void trackAnimator(ValueAnimator anim) {
        synchronized (ACTIVE_ANIMS) {
            Iterator<WeakReference<ValueAnimator>> it = ACTIVE_ANIMS.iterator();
            while (it.hasNext()) {
                ValueAnimator a = it.next().get();
                if (a == null || !a.isStarted()) {
                    it.remove();
                }
            }
            ACTIVE_ANIMS.add(new WeakReference<>(anim));
        }
    }

    public static void pauseAll() {
        synchronized (ACTIVE_ANIMS) {
            for (WeakReference<ValueAnimator> ref : ACTIVE_ANIMS) {
                ValueAnimator a = ref.get();
                if (a != null && a.isRunning()) {
                    a.pause();
                }
            }
        }
    }

    public static void resumeAll() {
        synchronized (ACTIVE_ANIMS) {
            for (WeakReference<ValueAnimator> ref : ACTIVE_ANIMS) {
                ValueAnimator a = ref.get();
                if (a != null && a.isPaused()) {
                    a.resume();
                }
            }
        }
    }

    public static void stopAll() {
        synchronized (ACTIVE_ANIMS) {
            for (WeakReference<ValueAnimator> ref : ACTIVE_ANIMS) {
                ValueAnimator a = ref.get();
                if (a != null) {
                    a.cancel();
                }
            }
            ACTIVE_ANIMS.clear();
        }
    }

    public static void detachFromText(TextView tv) {
        if (tv == null) return;
        Object old = tv.getTag(TAG_RGB_ANIM);
        if (old instanceof ValueAnimator) {
            ((ValueAnimator) old).cancel();
        }
        tv.setTag(TAG_RGB_ANIM, null);
        tv.setTag(TAG_RGB_CFG, null);
        tv.getPaint().setShader(null);
        tv.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        clearDrawableTint(tv.getCompoundDrawables());
        clearDrawableTint(tv.getCompoundDrawablesRelative());
        tv.invalidate();
    }

    private static void clearDrawableTint(Drawable[] drawables) {
        if (drawables == null) return;
        for (Drawable d : drawables) {
            if (d != null) {
                try {
                    d.clearColorFilter();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /**
     * Attaches an Evolution X style flowing RGB shader + neon LED glow to a standard TextView.
     */
    public static void attachToText(
            final TextView tv,
            final ImageView siblingBrandIv,
            final int style,
            final int speed,
            final int glowPercent) {
        if (tv == null) return;
        final String cfgKey = style + ":" + speed + ":" + glowPercent;
        Object existingAnim = tv.getTag(TAG_RGB_ANIM);
        Object existingCfg = tv.getTag(TAG_RGB_CFG);
        if (existingAnim instanceof ValueAnimator && cfgKey.equals(existingCfg)) {
            ValueAnimator va = (ValueAnimator) existingAnim;
            if (va.isPaused()) {
                va.resume();
                return;
            }
            if (va.isRunning()) {
                return;
            }
            if (tv.isAttachedToWindow()) {
                trackAnimator(va);
                va.start();
                return;
            }
        }
        detachFromText(tv);
        tv.setTag(TAG_RGB_CFG, cfgKey);

        final int[] palette = paletteFor(style);
        final long duration = durationForSpeed(speed);
        final float glowFrac = Math.max(0f, Math.min(1f, glowPercent / 100f));
        final float maxGlowRadius = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 14f, tv.getResources().getDisplayMetrics());
        final float glowRadius = maxGlowRadius * glowFrac;
        final int glowAlpha = Math.round(210 * glowFrac);

        final Matrix shaderMatrix = new Matrix();
        final LinearGradient[] shaderHolder = new LinearGradient[1];
        final float[] spanHolder = new float[1];

        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(duration);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.RESTART);
        anim.setInterpolator(new LinearInterpolator());

        anim.addUpdateListener(va -> {
            if (!tv.isAttachedToWindow()) {
                return;
            }
            float frac = (Float) va.getAnimatedValue();
            float textW = 0f;
            CharSequence cs = tv.getText();
            if (cs != null && cs.length() > 0) {
                textW = tv.getPaint().measureText(cs, 0, cs.length());
            }
            float span = Math.max(260f, Math.max(tv.getWidth(), textW) * 1.45f);
            if (shaderHolder[0] == null || Math.abs(span - spanHolder[0]) > 40f) {
                shaderHolder[0] = new LinearGradient(
                        0f, 0f, span, 0f,
                        palette, null, Shader.TileMode.REPEAT);
                spanHolder[0] = span;
            }
            shaderMatrix.setTranslate(frac * spanHolder[0], 0f);
            shaderHolder[0].setLocalMatrix(shaderMatrix);
            tv.getPaint().setShader(shaderHolder[0]);

            int leadColor = samplePalette(palette, 1f - frac);
            if (glowRadius > 0.5f) {
                int glowColor = Color.argb(glowAlpha, Color.red(leadColor), Color.green(leadColor), Color.blue(leadColor));
                tv.setShadowLayer(glowRadius, 0f, 0f, glowColor);
            } else {
                tv.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
            }

            tintBrandDrawables(tv.getCompoundDrawables(), leadColor);
            tintBrandDrawables(tv.getCompoundDrawablesRelative(), leadColor);
            if (siblingBrandIv != null && siblingBrandIv.getVisibility() == View.VISIBLE) {
                siblingBrandIv.setColorFilter(leadColor, PorterDuff.Mode.SRC_IN);
            }
            tv.invalidate();
        });

        tv.setTag(TAG_RGB_ANIM, anim);
        tv.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                if (v.getTag(TAG_RGB_ANIM) == anim && !anim.isStarted()) {
                    anim.start();
                } else if (v.getTag(TAG_RGB_ANIM) == anim && anim.isPaused()) {
                    anim.resume();
                }
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                anim.cancel();
                v.removeOnAttachStateChangeListener(this);
            }
        });

        trackAnimator(anim);
        if (tv.isAttachedToWindow()) {
            anim.start();
        } else {
            tv.post(() -> {
                if (tv.getTag(TAG_RGB_ANIM) == anim && !anim.isStarted()) {
                    anim.start();
                }
            });
        }
    }

    private static void tintBrandDrawables(Drawable[] drawables, int color) {
        if (drawables == null) return;
        for (Drawable d : drawables) {
            if (d != null) {
                try {
                    d.mutate().setColorFilter(color, PorterDuff.Mode.SRC_IN);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /**
     * Builds a pure ALPHA_8 hollow outline mask from any bitmap, returning the mask
     * and recording the exact dilation padding in {@code outPad[0]} so rendering is pixel-aligned
     * with ZERO black RGB artifacts possible.
     */
    private static Bitmap buildHollowOutlineAlpha(Bitmap src, float strokePx, int[] outPad) {
        if (src == null || src.isRecycled()) return null;
        int pad = Math.max(4, Math.round(strokePx * 2f));
        if (outPad != null && outPad.length > 0) {
            outPad[0] = pad;
        }
        int w = src.getWidth() + pad * 2;
        int h = src.getHeight() + pad * 2;
        Bitmap argb = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(argb);
        disableCanvasNightMode(c);

        Bitmap srcAlpha = null;
        try {
            srcAlpha = src.extractAlpha();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            p.setColor(Color.WHITE);
            float r = Math.max(1.2f, strokePx);
            for (int i = 0; i < 16; i++) {
                double ang = (Math.PI * 2.0 * i) / 16.0;
                float ox = (float) (Math.cos(ang) * r);
                float oy = (float) (Math.sin(ang) * r);
                c.drawBitmap(srcAlpha, pad + ox, pad + oy, p);
            }
            // Carve out the exact interior -> pure hollow ring!
            Paint erase = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            erase.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
            c.drawBitmap(src, pad, pad, erase);
            // Extract pure ALPHA_8 so Skia ONLY uses Paint's color/shader (never dark RGB!)
            return argb.extractAlpha();
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (srcAlpha != null && !srcAlpha.isRecycled()) {
                srcAlpha.recycle();
            }
            if (!argb.isRecycled()) {
                argb.recycle();
            }
        }
    }

    /**
     * Loads the ACTUAL stock brand logo drawable (iQOO / vivo / NEX) directly from com.android.settings
     * resources on the user's phone, with a pixel-exact official iQOO vector fallback.
     */
    public static Drawable loadStockBrandDrawable(Context ctx, int targetHeightPx) {
        if (ctx == null) return null;
        String market = getSystemProperty("ro.vivo.market.name");
        String brand = Build.BRAND != null ? Build.BRAND : "";
        String model = Build.MODEL != null ? Build.MODEL : "";
        String combined = (market + " " + brand + " " + model).toLowerCase(Locale.ROOT);
        boolean isNex = combined.contains("nex");
        boolean isIqoo = combined.contains("iqoo") || (!combined.contains("vivo") && !isNex);

        String[] resNames = isIqoo
                ? new String[]{"ic_origin_iqoo_rom13", "ic_origin_iqoo_rom15", "ic_origin_iqoo"}
                : (isNex
                ? new String[]{"ic_origin_nex_rom13", "ic_origin_logo_rom13"}
                : new String[]{"ic_origin_logo_rom13", "ic_origin_vivo_rom13", "ic_origin_iqoo_rom13"});

        try {
            Resources settingsRes = ctx.getPackageManager().getResourcesForApplication("com.android.settings");
            if (settingsRes != null) {
                for (String name : resNames) {
                    int id = settingsRes.getIdentifier(name, "drawable", "com.android.settings");
                    if (id != 0) {
                        Drawable d = settingsRes.getDrawable(id, null);
                        if (d != null) {
                            Drawable mut = d.mutate();
                            mut.setTint(Color.WHITE);
                            int iw = mut.getIntrinsicWidth();
                            int ih = mut.getIntrinsicHeight();
                            int th = targetHeightPx > 0 ? targetHeightPx : 64;
                            int tw = (iw > 0 && ih > 0) ? Math.max(1, Math.round(th * ((float) iw / (float) ih))) : Math.round(th * (91f / 27f));
                            mut.setBounds(0, 0, tw, th);
                            if (hasVisiblePixels(mut, tw, th)) {
                                return mut;
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        // Exact mathematically identical fallback using official ic_origin_iqoo_rom13 91x27 geometry
        return new IqooVectorDrawable(targetHeightPx > 0 ? targetHeightPx : 64);
    }

    private static boolean hasVisiblePixels(Drawable d, int w, int h) {
        if (d == null || w <= 0 || h <= 0) return false;
        Bitmap test = null;
        try {
            int sw = Math.min(w, 120);
            int sh = Math.max(1, Math.round(sw * ((float) h / (float) w)));
            test = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(test);
            disableCanvasNightMode(c);
            Drawable copy = d.getConstantState() != null ? d.getConstantState().newDrawable().mutate() : d.mutate();
            copy.setBounds(0, 0, sw, sh);
            copy.draw(c);
            int[] px = new int[sw * sh];
            test.getPixels(px, 0, sw, 0, 0, sw, sh);
            int nonZero = 0;
            for (int p : px) {
                if (((p >>> 24) & 0xFF) > 20) {
                    nonZero++;
                    if (nonZero >= 12) return true;
                }
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (test != null && !test.isRecycled()) {
                test.recycle();
            }
        }
    }

    /**
     * Detects the user's real phone model suffix (e.g. "Z9 Turbo" from "iQOO Z9 Turbo")
     * for accurate in-app live preview.
     */
    public static String detectDefaultModelSuffix() {
        String market = getSystemProperty("ro.vivo.market.name");
        if (market.isEmpty()) {
            market = getSystemProperty("ro.product.marketname");
        }
        if (market.isEmpty()) {
            market = Build.MODEL != null ? Build.MODEL : "";
        }
        String clean = market.trim();
        String lower = clean.toLowerCase(Locale.ROOT);
        if (lower.startsWith("iqoo ")) {
            clean = clean.substring(5).trim();
        } else if (lower.startsWith("vivo ")) {
            clean = clean.substring(5).trim();
        }
        if (clean.isEmpty() || clean.matches("(?i)v\\d{4}[a-z]?")) {
            return "Z9 Turbo";
        }
        return clean;
    }

    private static String getSystemProperty(String key) {
        try {
            Class<?> spCls = Class.forName("android.os.SystemProperties");
            Method get = spCls.getMethod("get", String.class, String.class);
            Object val = get.invoke(null, key, "");
            return val instanceof String ? ((String) val).trim() : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    /**
     * Official ic_origin_iqoo_rom13 vector mark (exact 91x27 geometry from Vivo Settings).
     */
    private static final class IqooVectorDrawable extends Drawable {
        private final int targetH;
        private final int targetW;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private final Path tailPath = new Path();

        IqooVectorDrawable(int heightPx) {
            this.targetH = Math.max(16, heightPx);
            this.targetW = Math.max(48, Math.round(this.targetH * (91f / 27f)));
            paint.setColor(Color.WHITE);
            setBounds(0, 0, targetW, targetH);
        }

        @Override
        public int getIntrinsicWidth() {
            return targetW;
        }

        @Override
        public int getIntrinsicHeight() {
            return targetH;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float sx = b.width() / 91f;
            float sy = b.height() / 27f;

            canvas.save();
            canvas.translate(b.left, b.top);
            canvas.scale(sx, sy);

            // 'i' dot & stem (official coordinates)
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRect(0f, 0.6843f, 4.0793f, 4.7636f, paint);
            canvas.drawRect(0f, 8.8436f, 4.0793f, 25.5082f, paint);

            // 'Q' 270-degree circular arc (cx=20.563, cy=13.093, outerR=12.408, innerR=8.329 -> stroke=4.079, r=10.369)
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4.079f);
            paint.setStrokeCap(Paint.Cap.BUTT);
            oval.set(20.563f - 10.369f, 13.093f - 10.369f, 20.563f + 10.369f, 13.093f + 10.369f);
            canvas.drawArc(oval, 90f, 270f, false, paint);

            // 'Q' diagonal tail
            paint.setStyle(Paint.Style.FILL);
            tailPath.reset();
            tailPath.moveTo(20.2949f, 15.7048f);
            tailPath.rLineTo(10.1229f, 10.1756f);
            tailPath.rLineTo(2.8922f, -2.8771f);
            tailPath.rLineTo(-10.1222f, -10.1756f);
            tailPath.close();
            canvas.drawPath(tailPath, paint);

            // First 'O' (cx=49.455, cy=13.093, r=10.369, stroke=4.079)
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4.079f);
            canvas.drawCircle(49.455f, 13.093f, 10.369f, paint);

            // Second 'O' (cx=78.347, cy=13.093, r=10.369, stroke=4.079)
            canvas.drawCircle(78.347f, 13.093f, 10.369f, paint);

            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * Unified vector-contour LED logo view supporting COMPLETELY INDEPENDENT RGB channels:
     *  1. Stock Brand Logo (e.g. iQOO / vivo): independent ON/OFF, palette, speed, glow (or Hollow / crisp White)
     *  2. Model Text (e.g. Z9 Turbo): independent ON/OFF, palette, speed, glow (or Hollow / crisp White)
     *  3. Independent luminous White LED Outline Beam flowing continuously across BOTH!
     *  - Preserves exact stock horizontal alignment (RIGHT on OriginOS 6, CENTER/LEFT on OriginOS 5).
     */
    public static final class HollowTraceTextView extends View {
        private String text = "";
        private float textSizePx;
        private Typeface typeface = Typeface.create("sans-serif-medium", Typeface.BOLD);

        // Channel 1: Stock Brand Logo (iQOO / vivo)
        private boolean brandRgbEnabled;
        private int brandFillStyle;
        private int brandFillSpeed;
        private int brandFillGlowPercent;

        // Channel 2: Model Text (Z9 Turbo)
        private boolean textRgbEnabled;
        private int textFillStyle;
        private int textFillSpeed;
        private int textFillGlowPercent;

        // Channel 3: Unified White Outline Wave
        private boolean whiteOutlineEnabled;
        private int outlineSpeed;
        private int outlineGlowPercent;
        private int horizontalGravity = Gravity.CENTER_HORIZONTAL;

        private Bitmap brandOrigBitmap;
        private Bitmap brandFillAlpha;
        private Bitmap brandOutlineAlpha;
        private int brandOutlinePadPx;
        private int brandDrawW;
        private int brandDrawH;
        private int brandGapPx;

        private final Paint measurePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint origBrandPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint whiteSolidPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        private final Paint brandFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint brandFillGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint textFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint textFillGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        private final Paint baseStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint headStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final Paint brandOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint brandOutlineGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        private final Matrix brandShaderMatrix = new Matrix();
        private final Matrix textShaderMatrix = new Matrix();
        private final Matrix whiteWaveMatrix = new Matrix();
        private final RectF brandFillRect = new RectF();
        private final RectF brandOutlineRect = new RectF();

        private final Path fullPath = new Path();
        private final List<Path> contours = new ArrayList<>();
        private final List<Float> contourLengths = new ArrayList<>();

        private LinearGradient brandFillShader;
        private float brandShaderSpan = 0f;
        private LinearGradient textFillShader;
        private float textShaderSpan = 0f;
        private LinearGradient whiteWaveShader;
        private float whiteWaveSpan = 0f;

        private float brandAnimFrac = 0f;
        private float textAnimFrac = 0f;
        private float outlineAnimFrac = 0f;
        private ValueAnimator brandFillAnimator;
        private ValueAnimator textFillAnimator;
        private ValueAnimator outlineAnimator;
        private boolean pathsDirty = true;

        public HollowTraceTextView(Context context, String text, float textSizePx, Typeface tf,
                                   Drawable brandDrawable, int brandGapPx,
                                   boolean rgbFillEnabled, int fillStyle, boolean whiteOutlineEnabled,
                                   int fillSpeed, int fillGlowPercent, int outlineSpeed, int outlineGlowPercent) {
            this(context, text, textSizePx, tf, brandDrawable, brandGapPx,
                    rgbFillEnabled, fillStyle, fillSpeed, fillGlowPercent,
                    rgbFillEnabled, fillStyle, fillSpeed, fillGlowPercent,
                    whiteOutlineEnabled, outlineSpeed, outlineGlowPercent);
        }

        public HollowTraceTextView(Context context, String text, float textSizePx, Typeface tf,
                                   Drawable brandDrawable, int brandGapPx,
                                   boolean brandRgbEnabled, int brandFillStyle, int brandFillSpeed, int brandFillGlowPercent,
                                   boolean textRgbEnabled, int textFillStyle, int textFillSpeed, int textFillGlowPercent,
                                   boolean whiteOutlineEnabled, int outlineSpeed, int outlineGlowPercent) {
            super(context);
            this.text = text != null ? text : "";
            this.textSizePx = textSizePx > 0 ? textSizePx : spToPx(28f);
            if (tf != null) this.typeface = tf;
            this.brandGapPx = brandGapPx;

            this.brandRgbEnabled = brandRgbEnabled;
            this.brandFillStyle = brandFillStyle;
            this.brandFillSpeed = brandFillSpeed;
            this.brandFillGlowPercent = brandFillGlowPercent;

            this.textRgbEnabled = textRgbEnabled;
            this.textFillStyle = textFillStyle;
            this.textFillSpeed = textFillSpeed;
            this.textFillGlowPercent = textFillGlowPercent;

            this.whiteOutlineEnabled = whiteOutlineEnabled;
            this.outlineSpeed = outlineSpeed;
            this.outlineGlowPercent = outlineGlowPercent;

            initPaints();
            setBrandDrawable(brandDrawable, brandGapPx);
            disableVivoNightMode(this);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        public void setHorizontalGravity(int gravity) {
            this.horizontalGravity = gravity;
            this.pathsDirty = true;
            invalidate();
        }

        private float dpToPx(float dp) {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
        }

        private float spToPx(float sp) {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
        }

        private void initPaints() {
            measurePaint.setTypeface(typeface);
            measurePaint.setTextSize(textSizePx);

            whiteSolidPaint.setStyle(Paint.Style.FILL);
            whiteSolidPaint.setColor(Color.WHITE);

            brandFillPaint.setStyle(Paint.Style.FILL);
            brandFillPaint.setColor(Color.WHITE);
            brandFillGlowPaint.setStyle(Paint.Style.FILL);

            textFillPaint.setStyle(Paint.Style.FILL);
            textFillPaint.setColor(Color.WHITE);
            textFillGlowPaint.setStyle(Paint.Style.FILL);

            baseStrokePaint.setStyle(Paint.Style.STROKE);
            baseStrokePaint.setStrokeWidth(dpToPx(1.1f));
            baseStrokePaint.setStrokeJoin(Paint.Join.ROUND);
            baseStrokePaint.setStrokeCap(Paint.Cap.ROUND);
            baseStrokePaint.setColor(0x48FFFFFF);

            headStrokePaint.setStyle(Paint.Style.STROKE);
            headStrokePaint.setStrokeWidth(dpToPx(1.6f));
            headStrokePaint.setStrokeJoin(Paint.Join.ROUND);
            headStrokePaint.setStrokeCap(Paint.Cap.ROUND);
            headStrokePaint.setColor(0xFFFFFFFF);

            glowStrokePaint.setStyle(Paint.Style.STROKE);
            glowStrokePaint.setStrokeJoin(Paint.Join.ROUND);
            glowStrokePaint.setStrokeCap(Paint.Cap.ROUND);

            brandOutlinePaint.setColor(Color.WHITE);
            brandOutlineGlowPaint.setColor(Color.WHITE);

            updateGlowStyle();
        }

        private void updateGlowStyle() {
            float bGlowFrac = Math.max(0f, Math.min(1f, brandFillGlowPercent / 100f));
            if (bGlowFrac > 0.05f) {
                brandFillGlowPaint.setMaskFilter(new BlurMaskFilter(
                        Math.max(1.5f, dpToPx(8.5f * bGlowFrac)), BlurMaskFilter.Blur.NORMAL));
            } else {
                brandFillGlowPaint.setMaskFilter(null);
            }

            float tGlowFrac = Math.max(0f, Math.min(1f, textFillGlowPercent / 100f));
            if (tGlowFrac > 0.05f) {
                textFillGlowPaint.setMaskFilter(new BlurMaskFilter(
                        Math.max(1.5f, dpToPx(8.5f * tGlowFrac)), BlurMaskFilter.Blur.NORMAL));
            } else {
                textFillGlowPaint.setMaskFilter(null);
            }

            float outlineGlowFrac = Math.max(0f, Math.min(1f, outlineGlowPercent / 100f));
            if (outlineGlowFrac > 0.05f) {
                float blur = Math.max(1.5f, dpToPx(8.0f * outlineGlowFrac));
                glowStrokePaint.setStrokeWidth(dpToPx(2.8f + 2.2f * outlineGlowFrac));
                glowStrokePaint.setColor(Color.argb(Math.round(235 * outlineGlowFrac), 255, 255, 255));
                glowStrokePaint.setMaskFilter(new BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL));

                brandOutlineGlowPaint.setColor(Color.argb(Math.round(215 * outlineGlowFrac), 255, 255, 255));
                brandOutlineGlowPaint.setMaskFilter(new BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL));
            } else {
                glowStrokePaint.setColor(Color.TRANSPARENT);
                glowStrokePaint.setMaskFilter(null);
                brandOutlineGlowPaint.setColor(Color.TRANSPARENT);
                brandOutlineGlowPaint.setMaskFilter(null);
            }
        }

        public void setBrandDrawable(Drawable d, int gapPx) {
            if (brandOrigBitmap != null && !brandOrigBitmap.isRecycled()) {
                brandOrigBitmap.recycle();
            }
            if (brandFillAlpha != null && !brandFillAlpha.isRecycled()) {
                brandFillAlpha.recycle();
            }
            if (brandOutlineAlpha != null && !brandOutlineAlpha.isRecycled()) {
                brandOutlineAlpha.recycle();
            }
            brandOrigBitmap = null;
            brandFillAlpha = null;
            brandOutlineAlpha = null;
            brandOutlinePadPx = 0;
            brandDrawW = 0;
            brandDrawH = 0;
            this.brandGapPx = gapPx;
            if (d != null) {
                Rect savedBounds = new Rect(d.getBounds());
                int w = savedBounds.width() > 0 ? savedBounds.width() : d.getIntrinsicWidth();
                int h = savedBounds.height() > 0 ? savedBounds.height() : d.getIntrinsicHeight();
                if (w > 0 && h > 0) {
                    Bitmap raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(raw);
                    disableCanvasNightMode(c);
                    // Draw original drawable preserving its exact full-color artwork & runtime tint
                    d.setBounds(0, 0, w, h);
                    d.draw(c);
                    d.setBounds(savedBounds);
                    brandOrigBitmap = raw;
                    brandFillAlpha = raw.extractAlpha();
                    int[] padOut = new int[1];
                    brandOutlineAlpha = buildHollowOutlineAlpha(raw, dpToPx(1.35f), padOut);
                    brandOutlinePadPx = padOut[0];
                    brandDrawW = w;
                    brandDrawH = h;
                }
            }
            pathsDirty = true;
            requestLayout();
            invalidate();
        }

        public void setText(String newText) {
            String t = newText != null ? newText : "";
            if (!t.equals(this.text)) {
                this.text = t;
                pathsDirty = true;
                requestLayout();
                invalidate();
            }
        }

        public void updateConfig(boolean rgbFillEnabled, int fillStyle, boolean whiteOutlineEnabled,
                                 int fillSpeed, int fillGlowPercent, int outlineSpeed, int outlineGlowPercent) {
            updateDualConfig(
                    rgbFillEnabled, fillStyle, fillSpeed, fillGlowPercent,
                    rgbFillEnabled, fillStyle, fillSpeed, fillGlowPercent,
                    whiteOutlineEnabled, outlineSpeed, outlineGlowPercent);
        }

        public void updateDualConfig(
                boolean brandRgbEnabled, int brandFillStyle, int brandFillSpeed, int brandFillGlowPercent,
                boolean textRgbEnabled, int textFillStyle, int textFillSpeed, int textFillGlowPercent,
                boolean whiteOutlineEnabled, int outlineSpeed, int outlineGlowPercent) {
            this.brandRgbEnabled = brandRgbEnabled;
            this.brandFillStyle = brandFillStyle;
            this.brandFillSpeed = brandFillSpeed;
            this.brandFillGlowPercent = brandFillGlowPercent;

            this.textRgbEnabled = textRgbEnabled;
            this.textFillStyle = textFillStyle;
            this.textFillSpeed = textFillSpeed;
            this.textFillGlowPercent = textFillGlowPercent;

            this.whiteOutlineEnabled = whiteOutlineEnabled;
            this.outlineSpeed = outlineSpeed;
            this.outlineGlowPercent = outlineGlowPercent;

            this.brandFillShader = null;
            this.textFillShader = null;
            this.whiteWaveShader = null;
            updateGlowStyle();
            restartAnimator();
            invalidate();
        }

        private boolean hasBrandColoredRgbFill() {
            return brandRgbEnabled && brandFillStyle != STYLE_HOLLOW_WHITE;
        }

        private boolean isBrandHollow() {
            return brandRgbEnabled && brandFillStyle == STYLE_HOLLOW_WHITE;
        }

        private boolean hasTextColoredRgbFill() {
            return textRgbEnabled && textFillStyle != STYLE_HOLLOW_WHITE;
        }

        private boolean isTextHollow() {
            return textRgbEnabled && textFillStyle == STYLE_HOLLOW_WHITE;
        }

        private void rebuildGlyphPaths(int viewW, int viewH) {
            fullPath.reset();
            contours.clear();
            contourLengths.clear();
            brandFillRect.setEmpty();
            brandOutlineRect.setEmpty();
            brandFillShader = null;
            textFillShader = null;
            whiteWaveShader = null;

            if (viewW <= 0 || viewH <= 0) {
                return;
            }
            measurePaint.setTypeface(typeface);
            measurePaint.setTextSize(textSizePx);

            float padL = Math.max(getPaddingLeft(), dpToPx(6f));
            float padR = Math.max(getPaddingRight(), dpToPx(6f));
            float availW = Math.max(1f, viewW - padL - padR);
            float textW = text.isEmpty() ? 0f : measurePaint.measureText(text);
            boolean hasBrand = (brandFillAlpha != null && brandDrawW > 0 && brandDrawH > 0);
            float totalW = textW + (hasBrand ? brandDrawW + brandGapPx : 0f);

            float scale = (totalW > availW && totalW > 0f) ? (availW / totalW) : 1f;
            if (scale < 1f) {
                measurePaint.setTextSize(textSizePx * scale);
                textW = text.isEmpty() ? 0f : measurePaint.measureText(text);
                totalW = textW + (hasBrand ? (brandDrawW + brandGapPx) * scale : 0f);
            }

            float startX;
            if (horizontalGravity == Gravity.RIGHT || horizontalGravity == Gravity.END) {
                startX = Math.max(padL, viewW - padR - totalW);
            } else if (horizontalGravity == Gravity.LEFT || horizontalGravity == Gravity.START) {
                startX = padL;
            } else {
                startX = padL + (availW - totalW) * 0.5f;
            }

            Paint.FontMetrics fm = measurePaint.getFontMetrics();
            float baselineY = (viewH - (fm.ascent + fm.descent)) * 0.5f;

            float textX = startX;
            if (hasBrand) {
                float bw = brandDrawW * scale;
                float bh = brandDrawH * scale;
                float bTop = (viewH - bh) * 0.5f;
                brandFillRect.set(startX, bTop, startX + bw, bTop + bh);
                float padScaled = brandOutlinePadPx * scale;
                brandOutlineRect.set(
                        brandFillRect.left - padScaled,
                        brandFillRect.top - padScaled,
                        brandFillRect.right + padScaled,
                        brandFillRect.bottom + padScaled);
                textX = startX + bw + brandGapPx * scale;
            }

            if (!text.isEmpty()) {
                measurePaint.getTextPath(text, 0, text.length(), textX, baselineY, fullPath);
                PathMeasure pm = new PathMeasure(fullPath, false);
                do {
                    float len = pm.getLength();
                    if (len > 4f) {
                        Path single = new Path();
                        pm.getSegment(0f, len, single, true);
                        contours.add(single);
                        contourLengths.add(len);
                    }
                } while (pm.nextContour());
            }
            pathsDirty = false;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            measurePaint.setTypeface(typeface);
            measurePaint.setTextSize(textSizePx);
            Paint.FontMetrics fm = measurePaint.getFontMetrics();
            float textH = (fm.descent - fm.ascent);
            int desiredH = Math.round(Math.max(textH, brandDrawH) + dpToPx(20f));

            float textW = text.isEmpty() ? 0f : measurePaint.measureText(text);
            boolean hasBrand = (brandFillAlpha != null && brandDrawW > 0 && brandDrawH > 0);
            float contentW = textW + (hasBrand ? brandDrawW + brandGapPx : 0f)
                    + Math.max(getPaddingLeft(), dpToPx(6f)) + Math.max(getPaddingRight(), dpToPx(6f));
            int desiredW = Math.round(contentW + dpToPx(6f));

            int wMode = MeasureSpec.getMode(widthMeasureSpec);
            int wSize = MeasureSpec.getSize(widthMeasureSpec);
            int finalW = (wMode == MeasureSpec.EXACTLY) ? wSize
                    : (wMode == MeasureSpec.AT_MOST ? Math.min(desiredW, wSize) : desiredW);

            int hMode = MeasureSpec.getMode(heightMeasureSpec);
            int hSize = MeasureSpec.getSize(heightMeasureSpec);
            int finalH = (hMode == MeasureSpec.EXACTLY) ? hSize
                    : (hMode == MeasureSpec.AT_MOST ? Math.min(desiredH, hSize) : desiredH);
            setMeasuredDimension(Math.max(1, finalW), Math.max(Math.round(dpToPx(44f)), finalH));
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            pathsDirty = true;
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            restartAnimator();
        }

        @Override
        protected void onDetachedFromWindow() {
            stopAnimator();
            super.onDetachedFromWindow();
        }

        private void stopAnimator() {
            if (brandFillAnimator != null) {
                brandFillAnimator.cancel();
                brandFillAnimator = null;
            }
            if (textFillAnimator != null) {
                textFillAnimator.cancel();
                textFillAnimator = null;
            }
            if (outlineAnimator != null) {
                outlineAnimator.cancel();
                outlineAnimator = null;
            }
        }

        private void restartAnimator() {
            stopAnimator();
            if (!isAttachedToWindow()) {
                return;
            }
            if (hasBrandColoredRgbFill()) {
                brandFillAnimator = ValueAnimator.ofFloat(0f, 1f);
                brandFillAnimator.setDuration(durationForSpeed(brandFillSpeed));
                brandFillAnimator.setRepeatCount(ValueAnimator.INFINITE);
                brandFillAnimator.setRepeatMode(ValueAnimator.RESTART);
                brandFillAnimator.setInterpolator(new LinearInterpolator());
                brandFillAnimator.addUpdateListener(va -> {
                    brandAnimFrac = (Float) va.getAnimatedValue();
                    invalidate();
                });
                trackAnimator(brandFillAnimator);
                brandFillAnimator.start();
            }
            if (hasTextColoredRgbFill()) {
                textFillAnimator = ValueAnimator.ofFloat(0f, 1f);
                textFillAnimator.setDuration(durationForSpeed(textFillSpeed));
                textFillAnimator.setRepeatCount(ValueAnimator.INFINITE);
                textFillAnimator.setRepeatMode(ValueAnimator.RESTART);
                textFillAnimator.setInterpolator(new LinearInterpolator());
                textFillAnimator.addUpdateListener(va -> {
                    textAnimFrac = (Float) va.getAnimatedValue();
                    invalidate();
                });
                trackAnimator(textFillAnimator);
                textFillAnimator.start();
            }
            if (whiteOutlineEnabled) {
                outlineAnimator = ValueAnimator.ofFloat(0f, 1f);
                outlineAnimator.setDuration(durationForSpeed(outlineSpeed));
                outlineAnimator.setRepeatCount(ValueAnimator.INFINITE);
                outlineAnimator.setRepeatMode(ValueAnimator.RESTART);
                outlineAnimator.setInterpolator(new LinearInterpolator());
                outlineAnimator.addUpdateListener(va -> {
                    outlineAnimFrac = (Float) va.getAnimatedValue();
                    invalidate();
                });
                trackAnimator(outlineAnimator);
                outlineAnimator.start();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            disableCanvasNightMode(canvas);
            if (pathsDirty) {
                rebuildGlyphPaths(getWidth(), getHeight());
            }

            // Prepare unified white outline shimmer wave
            if (whiteOutlineEnabled) {
                float wSpan = Math.max(260f, getWidth() * 1.35f);
                if (whiteWaveShader == null || Math.abs(wSpan - whiteWaveSpan) > 40f) {
                    whiteWaveShader = new LinearGradient(0f, 0f, wSpan, 0f, WHITE_BEAM_WAVE, null, Shader.TileMode.REPEAT);
                    whiteWaveSpan = wSpan;
                }
                whiteWaveMatrix.setTranslate(outlineAnimFrac * whiteWaveSpan, 0f);
                whiteWaveShader.setLocalMatrix(whiteWaveMatrix);
            }

            // === 1. Stock Brand Logo (iQOO / vivo) with INDEPENDENT RGB channel ===
            if (brandFillAlpha != null && !brandFillAlpha.isRecycled() && !brandFillRect.isEmpty()) {
                if (hasBrandColoredRgbFill()) {
                    int[] bPalette = paletteFor(brandFillStyle);
                    float bSpan = Math.max(180f, brandFillRect.width() * 1.65f);
                    if (brandFillShader == null || Math.abs(bSpan - brandShaderSpan) > 24f) {
                        brandFillShader = new LinearGradient(
                                brandFillRect.left, 0f, brandFillRect.left + bSpan, 0f,
                                bPalette, null, Shader.TileMode.REPEAT);
                        brandShaderSpan = bSpan;
                    }
                    brandShaderMatrix.setTranslate(brandAnimFrac * brandShaderSpan, 0f);
                    brandFillShader.setLocalMatrix(brandShaderMatrix);
                    brandFillPaint.setShader(brandFillShader);
                    int bLead = samplePalette(bPalette, 1f - brandAnimFrac);

                    if (brandFillGlowPercent > 5) {
                        int gAlpha = Math.round(165f * (brandFillGlowPercent / 100f));
                        brandFillGlowPaint.setColor(Color.argb(gAlpha, Color.red(bLead), Color.green(bLead), Color.blue(bLead)));
                        canvas.drawBitmap(brandFillAlpha, null, brandFillRect, brandFillGlowPaint);
                    }
                    canvas.drawBitmap(brandFillAlpha, null, brandFillRect, brandFillPaint);
                } else if (!isBrandHollow()) {
                    // Brand RGB OFF -> preserve the EXACT original full-color image/logo (never turn opaque images white!)
                    if (brandOrigBitmap != null && !brandOrigBitmap.isRecycled()) {
                        canvas.drawBitmap(brandOrigBitmap, null, brandFillRect, origBrandPaint);
                    } else {
                        canvas.drawBitmap(brandFillAlpha, null, brandFillRect, whiteSolidPaint);
                    }
                }

                if (brandOutlineAlpha != null && !brandOutlineAlpha.isRecycled() && !brandOutlineRect.isEmpty()) {
                    if (whiteOutlineEnabled) {
                        if (outlineGlowPercent > 5) {
                            brandOutlineGlowPaint.setShader(whiteWaveShader);
                            canvas.drawBitmap(brandOutlineAlpha, null, brandOutlineRect, brandOutlineGlowPaint);
                        }
                        brandOutlinePaint.setShader(whiteWaveShader);
                        canvas.drawBitmap(brandOutlineAlpha, null, brandOutlineRect, brandOutlinePaint);
                    } else if (isBrandHollow()) {
                        brandOutlinePaint.setShader(null);
                        brandOutlinePaint.setColor(0x88FFFFFF);
                        canvas.drawBitmap(brandOutlineAlpha, null, brandOutlineRect, brandOutlinePaint);
                    }
                }
            }

            if (fullPath.isEmpty()) {
                return;
            }

            // === 2. Model Text (e.g. Z9 Turbo) with INDEPENDENT RGB channel ===
            if (hasTextColoredRgbFill()) {
                int[] tPalette = paletteFor(textFillStyle);
                float tSpan = Math.max(220f, getWidth() * 1.25f);
                if (textFillShader == null || Math.abs(tSpan - textShaderSpan) > 32f) {
                    textFillShader = new LinearGradient(0f, 0f, tSpan, 0f, tPalette, null, Shader.TileMode.REPEAT);
                    textShaderSpan = tSpan;
                }
                textShaderMatrix.setTranslate(textAnimFrac * textShaderSpan, 0f);
                textFillShader.setLocalMatrix(textShaderMatrix);
                textFillPaint.setShader(textFillShader);
                int tLead = samplePalette(tPalette, 1f - textAnimFrac);

                if (textFillGlowPercent > 5) {
                    int gAlpha = Math.round(165f * (textFillGlowPercent / 100f));
                    textFillGlowPaint.setColor(Color.argb(gAlpha, Color.red(tLead), Color.green(tLead), Color.blue(tLead)));
                    canvas.drawPath(fullPath, textFillGlowPaint);
                }
                canvas.drawPath(fullPath, textFillPaint);
            } else if (!isTextHollow()) {
                // Text RGB OFF -> crisp white model text
                canvas.drawPath(fullPath, whiteSolidPaint);
            } else if (!whiteOutlineEnabled) {
                canvas.drawPath(fullPath, baseStrokePaint);
            }

            // === 3. Unified White Outline Shimmer Wave on Text ===
            if (whiteOutlineEnabled) {
                if (outlineGlowPercent > 5) {
                    glowStrokePaint.setShader(whiteWaveShader);
                    canvas.drawPath(fullPath, glowStrokePaint);
                }
                headStrokePaint.setShader(whiteWaveShader);
                canvas.drawPath(fullPath, headStrokePaint);
            }
        }
    }

    /**
     * Dual-PNG logo renderer supporting TWO independent PNG slots side-by-side:
     *  - Left slot (`brandBitmap`): Brand logo PNG (replaces iQOO / vivo) with independent Brand RGB channel
     *  - Right slot (`textBitmap`): Model text PNG (replaces Z9 Turbo) with independent Model Text RGB channel
     *  - Unified luminous White Outline Beam flowing continuously across BOTH PNGs!
     *  - Respects stock horizontal alignment (RIGHT on OriginOS 6, CENTER/LEFT on OriginOS 5).
     */
    public static final class RgbLogoImageView extends View {
        // Left slot: Brand Logo PNG
        private Bitmap brandBitmap;
        private Bitmap brandAlphaMask;
        private Bitmap brandOutlineAlpha;
        private int brandOutlinePadPx;
        private boolean brandRgbEnabled;
        private int brandStyle;
        private int brandSpeed;
        private int brandGlowPercent;

        // Right slot: Model Text PNG
        private Bitmap textBitmap;
        private Bitmap textAlphaMask;
        private Bitmap textOutlineAlpha;
        private int textOutlinePadPx;
        private boolean textRgbEnabled;
        private int textStyle;
        private int textSpeed;
        private int textGlowPercent;

        // Shared White Outline Beam
        private boolean whiteOutlineEnabled;
        private int outlineSpeed;
        private int outlineGlowPercent;
        private int horizontalGravity = Gravity.CENTER_HORIZONTAL;

        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint brandFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint brandGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint textFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint textGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint outlineGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        private final Matrix brandShaderMatrix = new Matrix();
        private final Matrix textShaderMatrix = new Matrix();
        private final Matrix whiteWaveMatrix = new Matrix();

        private final RectF brandDstRect = new RectF();
        private final RectF brandOutlineRect = new RectF();
        private final RectF textDstRect = new RectF();
        private final RectF textOutlineRect = new RectF();

        private LinearGradient brandLinearShader;
        private float brandShaderSpan = 0f;
        private LinearGradient textLinearShader;
        private float textShaderSpan = 0f;
        private LinearGradient whiteWaveShader;
        private float whiteSpan = 0f;

        private float brandAnimFrac = 0f;
        private float textAnimFrac = 0f;
        private float outlineAnimFrac = 0f;
        private ValueAnimator brandFillAnimator;
        private ValueAnimator textFillAnimator;
        private ValueAnimator outlineAnimator;

        public RgbLogoImageView(Context context, boolean rgbEnabled, int style,
                                boolean whiteOutlineEnabled,
                                int fillSpeed, int fillGlowPercent, int outlineSpeed, int outlineGlowPercent) {
            this(context,
                    rgbEnabled, style, fillSpeed, fillGlowPercent,
                    rgbEnabled, style, fillSpeed, fillGlowPercent,
                    whiteOutlineEnabled, outlineSpeed, outlineGlowPercent);
        }

        public RgbLogoImageView(Context context,
                                boolean brandRgbEnabled, int brandStyle, int brandSpeed, int brandGlowPercent,
                                boolean textRgbEnabled, int textStyle, int textSpeed, int textGlowPercent,
                                boolean whiteOutlineEnabled, int outlineSpeed, int outlineGlowPercent) {
            super(context);
            this.brandRgbEnabled = brandRgbEnabled;
            this.brandStyle = brandStyle;
            this.brandSpeed = brandSpeed;
            this.brandGlowPercent = brandGlowPercent;
            this.textRgbEnabled = textRgbEnabled;
            this.textStyle = textStyle;
            this.textSpeed = textSpeed;
            this.textGlowPercent = textGlowPercent;
            this.whiteOutlineEnabled = whiteOutlineEnabled;
            this.outlineSpeed = outlineSpeed;
            this.outlineGlowPercent = outlineGlowPercent;
            this.brandFillPaint.setColor(Color.WHITE);
            this.textFillPaint.setColor(Color.WHITE);
            this.outlinePaint.setColor(Color.WHITE);
            disableVivoNightMode(this);
            updateGlowFilter();
        }

        public void setHorizontalGravity(int gravity) {
            this.horizontalGravity = gravity;
            computeDstRects();
            invalidate();
        }

        private boolean hasBrandRgbFill() {
            return brandRgbEnabled && brandStyle != STYLE_HOLLOW_WHITE;
        }

        private boolean isBrandHollow() {
            return brandRgbEnabled && brandStyle == STYLE_HOLLOW_WHITE;
        }

        private boolean hasTextRgbFill() {
            return textRgbEnabled && textStyle != STYLE_HOLLOW_WHITE;
        }

        private boolean isTextHollow() {
            return textRgbEnabled && textStyle == STYLE_HOLLOW_WHITE;
        }

        private boolean needsBrandOutline() {
            return whiteOutlineEnabled || isBrandHollow();
        }

        private boolean needsTextOutline() {
            return whiteOutlineEnabled || isTextHollow();
        }

        public void setBrandLogoBitmap(Bitmap bmp) {
            this.brandBitmap = bmp;
            if (this.brandAlphaMask != null && !this.brandAlphaMask.isRecycled()) {
                this.brandAlphaMask.recycle();
            }
            if (this.brandOutlineAlpha != null && !this.brandOutlineAlpha.isRecycled()) {
                this.brandOutlineAlpha.recycle();
            }
            this.brandAlphaMask = null;
            this.brandOutlineAlpha = null;
            this.brandOutlinePadPx = 0;
            if (bmp != null && !bmp.isRecycled()) {
                try {
                    this.brandAlphaMask = bmp.extractAlpha();
                } catch (Throwable ignored) {
                }
                if (needsBrandOutline()) {
                    float stroke = Math.max(2f, Math.min(6f, bmp.getHeight() * 0.03f));
                    int[] padOut = new int[1];
                    this.brandOutlineAlpha = buildHollowOutlineAlpha(bmp, stroke, padOut);
                    this.brandOutlinePadPx = padOut[0];
                }
            }
            computeDstRects();
            invalidate();
        }

        public void setLogoBitmap(Bitmap bmp) {
            this.textBitmap = bmp;
            if (this.textAlphaMask != null && !this.textAlphaMask.isRecycled()) {
                this.textAlphaMask.recycle();
            }
            if (this.textOutlineAlpha != null && !this.textOutlineAlpha.isRecycled()) {
                this.textOutlineAlpha.recycle();
            }
            this.textAlphaMask = null;
            this.textOutlineAlpha = null;
            this.textOutlinePadPx = 0;
            if (bmp != null && !bmp.isRecycled()) {
                try {
                    this.textAlphaMask = bmp.extractAlpha();
                } catch (Throwable ignored) {
                }
                if (needsTextOutline()) {
                    float stroke = Math.max(2f, Math.min(6f, bmp.getHeight() * 0.03f));
                    int[] padOut = new int[1];
                    this.textOutlineAlpha = buildHollowOutlineAlpha(bmp, stroke, padOut);
                    this.textOutlinePadPx = padOut[0];
                }
            }
            computeDstRects();
            invalidate();
        }

        public void updateDualRgbConfig(
                boolean brandRgbEnabled, int brandStyle, int brandSpeed, int brandGlowPercent,
                boolean textRgbEnabled, int textStyle, int textSpeed, int textGlowPercent,
                boolean whiteOutlineEnabled, int outlineSpeed, int outlineGlowPercent) {
            this.brandRgbEnabled = brandRgbEnabled;
            this.brandStyle = brandStyle;
            this.brandSpeed = brandSpeed;
            this.brandGlowPercent = brandGlowPercent;
            this.textRgbEnabled = textRgbEnabled;
            this.textStyle = textStyle;
            this.textSpeed = textSpeed;
            this.textGlowPercent = textGlowPercent;
            this.whiteOutlineEnabled = whiteOutlineEnabled;
            this.outlineSpeed = outlineSpeed;
            this.outlineGlowPercent = outlineGlowPercent;
            this.brandLinearShader = null;
            this.textLinearShader = null;
            this.whiteWaveShader = null;

            if (needsBrandOutline() && brandOutlineAlpha == null
                    && brandBitmap != null && !brandBitmap.isRecycled()) {
                float stroke = Math.max(2f, Math.min(6f, brandBitmap.getHeight() * 0.03f));
                int[] padOut = new int[1];
                this.brandOutlineAlpha = buildHollowOutlineAlpha(brandBitmap, stroke, padOut);
                this.brandOutlinePadPx = padOut[0];
            }
            if (needsTextOutline() && textOutlineAlpha == null
                    && textBitmap != null && !textBitmap.isRecycled()) {
                float stroke = Math.max(2f, Math.min(6f, textBitmap.getHeight() * 0.03f));
                int[] padOut = new int[1];
                this.textOutlineAlpha = buildHollowOutlineAlpha(textBitmap, stroke, padOut);
                this.textOutlinePadPx = padOut[0];
            }
            updateGlowFilter();
            computeDstRects();
            restartAnimatorIfNeeded();
            invalidate();
        }

        private void updateGlowFilter() {
            float bFrac = Math.max(0f, Math.min(1f, brandGlowPercent / 100f));
            float tFrac = Math.max(0f, Math.min(1f, textGlowPercent / 100f));
            float oFrac = Math.max(0f, Math.min(1f, outlineGlowPercent / 100f));
            boolean anyGlow = (hasBrandRgbFill() && bFrac > 0.05f)
                    || (hasTextRgbFill() && tFrac > 0.05f)
                    || (whiteOutlineEnabled && oFrac > 0.05f);

            if (hasBrandRgbFill() && bFrac > 0.05f) {
                float blurPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, 9f * bFrac, getResources().getDisplayMetrics());
                brandGlowPaint.setMaskFilter(new BlurMaskFilter(Math.max(1f, blurPx), BlurMaskFilter.Blur.NORMAL));
            } else {
                brandGlowPaint.setMaskFilter(null);
            }
            if (hasTextRgbFill() && tFrac > 0.05f) {
                float blurPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, 9f * tFrac, getResources().getDisplayMetrics());
                textGlowPaint.setMaskFilter(new BlurMaskFilter(Math.max(1f, blurPx), BlurMaskFilter.Blur.NORMAL));
            } else {
                textGlowPaint.setMaskFilter(null);
            }
            if (whiteOutlineEnabled && oFrac > 0.05f) {
                float blurPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, 9f * oFrac, getResources().getDisplayMetrics());
                outlineGlowPaint.setMaskFilter(new BlurMaskFilter(Math.max(1f, blurPx), BlurMaskFilter.Blur.NORMAL));
            } else {
                outlineGlowPaint.setMaskFilter(null);
            }
            setLayerType(anyGlow ? LAYER_TYPE_SOFTWARE : LAYER_TYPE_NONE, null);
        }

        private void computeDstRects() {
            brandDstRect.setEmpty();
            brandOutlineRect.setEmpty();
            textDstRect.setEmpty();
            textOutlineRect.setEmpty();

            int vw = getWidth() - getPaddingLeft() - getPaddingRight();
            int vh = getHeight() - getPaddingTop() - getPaddingBottom();
            if (vw <= 0 || vh <= 0) return;

            boolean hasB = (brandBitmap != null && !brandBitmap.isRecycled()
                    && brandBitmap.getWidth() > 0 && brandBitmap.getHeight() > 0);
            boolean hasT = (textBitmap != null && !textBitmap.isRecycled()
                    && textBitmap.getWidth() > 0 && textBitmap.getHeight() > 0);
            if (!hasB && !hasT) return;

            boolean hasGlow = (hasBrandRgbFill() && brandGlowPercent > 5)
                    || (hasTextRgbFill() && textGlowPercent > 5)
                    || (whiteOutlineEnabled && outlineGlowPercent > 5);
            float pad = hasGlow
                    ? TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 6f, getResources().getDisplayMetrics())
                    : 0f;
            float availW = Math.max(1f, vw - pad * 2f);
            float availH = Math.max(1f, vh - pad * 2f);

            float gap = (hasB && hasT)
                    ? TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 8f, getResources().getDisplayMetrics())
                    : 0f;

            // Normalize both slots to availH, then fit total width inside availW
            float bW = hasB ? availH * ((float) brandBitmap.getWidth() / (float) brandBitmap.getHeight()) : 0f;
            float tW = hasT ? availH * ((float) textBitmap.getWidth() / (float) textBitmap.getHeight()) : 0f;
            float totalW = bW + gap + tW;

            float fit = (totalW > availW && totalW > 0f) ? (availW / totalW) : 1f;
            float dh = availH * fit;
            float bwScaled = bW * fit;
            float twScaled = tW * fit;
            float gapScaled = gap * fit;
            float finalTotalW = bwScaled + gapScaled + twScaled;

            float startX;
            if (horizontalGravity == Gravity.RIGHT || horizontalGravity == Gravity.END) {
                startX = getPaddingLeft() + vw - pad - finalTotalW;
            } else if (horizontalGravity == Gravity.LEFT || horizontalGravity == Gravity.START) {
                startX = getPaddingLeft() + pad;
            } else {
                startX = getPaddingLeft() + (vw - finalTotalW) * 0.5f;
            }
            float top = getPaddingTop() + (vh - dh) * 0.5f;

            float curX = startX;
            if (hasB) {
                brandDstRect.set(curX, top, curX + bwScaled, top + dh);
                float bScale = dh / (float) brandBitmap.getHeight();
                float bPad = brandOutlinePadPx * bScale;
                brandOutlineRect.set(
                        brandDstRect.left - bPad, brandDstRect.top - bPad,
                        brandDstRect.right + bPad, brandDstRect.bottom + bPad);
                curX += bwScaled + gapScaled;
            }
            if (hasT) {
                textDstRect.set(curX, top, curX + twScaled, top + dh);
                float tScale = dh / (float) textBitmap.getHeight();
                float tPad = textOutlinePadPx * tScale;
                textOutlineRect.set(
                        textDstRect.left - tPad, textDstRect.top - tPad,
                        textDstRect.right + tPad, textDstRect.bottom + tPad);
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            computeDstRects();
            brandLinearShader = null;
            textLinearShader = null;
            whiteWaveShader = null;
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            restartAnimatorIfNeeded();
        }

        @Override
        protected void onDetachedFromWindow() {
            stopAnimator();
            super.onDetachedFromWindow();
        }

        private void stopAnimator() {
            if (brandFillAnimator != null) {
                brandFillAnimator.cancel();
                brandFillAnimator = null;
            }
            if (textFillAnimator != null) {
                textFillAnimator.cancel();
                textFillAnimator = null;
            }
            if (outlineAnimator != null) {
                outlineAnimator.cancel();
                outlineAnimator = null;
            }
        }

        private void restartAnimatorIfNeeded() {
            stopAnimator();
            if (!isAttachedToWindow()) {
                return;
            }
            if (hasBrandRgbFill()) {
                brandFillAnimator = ValueAnimator.ofFloat(0f, 1f);
                brandFillAnimator.setDuration(durationForSpeed(brandSpeed));
                brandFillAnimator.setRepeatCount(ValueAnimator.INFINITE);
                brandFillAnimator.setRepeatMode(ValueAnimator.RESTART);
                brandFillAnimator.setInterpolator(new LinearInterpolator());
                brandFillAnimator.addUpdateListener(va -> {
                    brandAnimFrac = (Float) va.getAnimatedValue();
                    invalidate();
                });
                trackAnimator(brandFillAnimator);
                brandFillAnimator.start();
            }
            if (hasTextRgbFill()) {
                textFillAnimator = ValueAnimator.ofFloat(0f, 1f);
                textFillAnimator.setDuration(durationForSpeed(textSpeed));
                textFillAnimator.setRepeatCount(ValueAnimator.INFINITE);
                textFillAnimator.setRepeatMode(ValueAnimator.RESTART);
                textFillAnimator.setInterpolator(new LinearInterpolator());
                textFillAnimator.addUpdateListener(va -> {
                    textAnimFrac = (Float) va.getAnimatedValue();
                    invalidate();
                });
                trackAnimator(textFillAnimator);
                textFillAnimator.start();
            }
            if (whiteOutlineEnabled) {
                outlineAnimator = ValueAnimator.ofFloat(0f, 1f);
                outlineAnimator.setDuration(durationForSpeed(outlineSpeed));
                outlineAnimator.setRepeatCount(ValueAnimator.INFINITE);
                outlineAnimator.setRepeatMode(ValueAnimator.RESTART);
                outlineAnimator.setInterpolator(new LinearInterpolator());
                outlineAnimator.addUpdateListener(va -> {
                    outlineAnimFrac = (Float) va.getAnimatedValue();
                    invalidate();
                });
                trackAnimator(outlineAnimator);
                outlineAnimator.start();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            disableCanvasNightMode(canvas);

            if (whiteOutlineEnabled) {
                float wSpan = Math.max(240f, getWidth() * 1.35f);
                if (whiteWaveShader == null || Math.abs(wSpan - whiteSpan) > 24f) {
                    whiteWaveShader = new LinearGradient(0f, 0f, wSpan, 0f, WHITE_BEAM_WAVE, null, Shader.TileMode.REPEAT);
                    whiteSpan = wSpan;
                }
                whiteWaveMatrix.setTranslate(outlineAnimFrac * whiteSpan, 0f);
                whiteWaveShader.setLocalMatrix(whiteWaveMatrix);
            }

            // === Left Slot: Brand Logo PNG (iQOO position) ===
            if (brandBitmap != null && !brandBitmap.isRecycled() && !brandDstRect.isEmpty()) {
                if (hasBrandRgbFill() && brandAlphaMask != null && !brandAlphaMask.isRecycled()) {
                    int[] palette = paletteFor(brandStyle);
                    float span = Math.max(180f, brandDstRect.width() * 1.55f);
                    if (brandLinearShader == null || Math.abs(span - brandShaderSpan) > 20f) {
                        brandLinearShader = new LinearGradient(
                                brandDstRect.left, 0f, brandDstRect.left + span, 0f,
                                palette, null, Shader.TileMode.REPEAT);
                        brandShaderSpan = span;
                    }
                    brandShaderMatrix.setTranslate(brandAnimFrac * brandShaderSpan, 0f);
                    brandLinearShader.setLocalMatrix(brandShaderMatrix);

                    if (brandGlowPercent > 5) {
                        int lead = samplePalette(palette, 1f - brandAnimFrac);
                        int alpha = Math.round(185f * (brandGlowPercent / 100f));
                        brandGlowPaint.setColor(Color.argb(alpha, Color.red(lead), Color.green(lead), Color.blue(lead)));
                        canvas.drawBitmap(brandAlphaMask, null, brandDstRect, brandGlowPaint);
                    }
                    brandFillPaint.setShader(brandLinearShader);
                    canvas.drawBitmap(brandAlphaMask, null, brandDstRect, brandFillPaint);
                } else if (!isBrandHollow()) {
                    canvas.drawBitmap(brandBitmap, null, brandDstRect, bmpPaint);
                }

                if ((whiteOutlineEnabled || isBrandHollow())
                        && brandOutlineAlpha != null && !brandOutlineAlpha.isRecycled()) {
                    drawSlotOutline(canvas, brandOutlineAlpha, brandOutlineRect);
                }
            }

            // === Right Slot: Model Text PNG (Z9 Turbo position) ===
            if (textBitmap != null && !textBitmap.isRecycled() && !textDstRect.isEmpty()) {
                if (hasTextRgbFill() && textAlphaMask != null && !textAlphaMask.isRecycled()) {
                    int[] palette = paletteFor(textStyle);
                    float span = Math.max(200f, textDstRect.width() * 1.45f);
                    if (textLinearShader == null || Math.abs(span - textShaderSpan) > 20f) {
                        textLinearShader = new LinearGradient(
                                textDstRect.left, 0f, textDstRect.left + span, 0f,
                                palette, null, Shader.TileMode.REPEAT);
                        textShaderSpan = span;
                    }
                    textShaderMatrix.setTranslate(textAnimFrac * textShaderSpan, 0f);
                    textLinearShader.setLocalMatrix(textShaderMatrix);

                    if (textGlowPercent > 5) {
                        int lead = samplePalette(palette, 1f - textAnimFrac);
                        int alpha = Math.round(185f * (textGlowPercent / 100f));
                        textGlowPaint.setColor(Color.argb(alpha, Color.red(lead), Color.green(lead), Color.blue(lead)));
                        canvas.drawBitmap(textAlphaMask, null, textDstRect, textGlowPaint);
                    }
                    textFillPaint.setShader(textLinearShader);
                    canvas.drawBitmap(textAlphaMask, null, textDstRect, textFillPaint);
                } else if (!isTextHollow()) {
                    canvas.drawBitmap(textBitmap, null, textDstRect, bmpPaint);
                }

                if ((whiteOutlineEnabled || isTextHollow())
                        && textOutlineAlpha != null && !textOutlineAlpha.isRecycled()) {
                    drawSlotOutline(canvas, textOutlineAlpha, textOutlineRect);
                }
            }
        }

        private void drawSlotOutline(Canvas canvas, Bitmap outlineBmp, RectF rect) {
            if (whiteOutlineEnabled) {
                if (outlineGlowPercent > 5) {
                    outlineGlowPaint.setColor(Color.argb(Math.round(220f * (outlineGlowPercent / 100f)), 255, 255, 255));
                    outlineGlowPaint.setShader(whiteWaveShader);
                    canvas.drawBitmap(outlineBmp, null, rect, outlineGlowPaint);
                }
                outlinePaint.setShader(whiteWaveShader);
                canvas.drawBitmap(outlineBmp, null, rect, outlinePaint);
            } else {
                outlinePaint.setShader(null);
                outlinePaint.setColor(0x66FFFFFF);
                canvas.drawBitmap(outlineBmp, null, rect, outlinePaint);
            }
        }
    }
}
