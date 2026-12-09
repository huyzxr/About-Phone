package com.vivo.aboutphonevideo;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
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
     * Unified vector-contour LED logo view supporting ANY combination of:
     *  - Transparent Hollow interior OR Flowing RGB Fill (Rainbow / Cyber Neon / Fire Gold)
     *  - Independent luminous white neon beam racing around EVERY letter contour + stock brand icon!
     *  - Preserves exact stock horizontal alignment (RIGHT on OriginOS 6, CENTER/LEFT on OriginOS 5).
     */
    public static final class HollowTraceTextView extends View {
        private String text = "";
        private float textSizePx;
        private Typeface typeface = Typeface.create("sans-serif-medium", Typeface.BOLD);
        private boolean rgbFillEnabled;
        private int fillStyle;
        private boolean whiteOutlineEnabled;
        private int fillSpeed;
        private int fillGlowPercent;
        private int outlineSpeed;
        private int outlineGlowPercent;
        private int horizontalGravity = Gravity.CENTER_HORIZONTAL;

        private Bitmap brandFillAlpha;
        private Bitmap brandOutlineAlpha;
        private int brandOutlinePadPx;
        private int brandDrawW;
        private int brandDrawH;
        private int brandGapPx;

        private final Paint measurePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint fillGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        private final Paint baseStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tailStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint midStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint headStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final Paint brandOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint brandOutlineGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Matrix fillShaderMatrix = new Matrix();
        private final Matrix whiteWaveMatrix = new Matrix();
        private final RectF brandFillRect = new RectF();
        private final RectF brandOutlineRect = new RectF();

        private final Path fullPath = new Path();
        private final Path tailPath = new Path();
        private final Path midPath = new Path();
        private final Path headPath = new Path();
        private final List<Path> contours = new ArrayList<>();
        private final List<Float> contourLengths = new ArrayList<>();
        private final PathMeasure tempPm = new PathMeasure();

        private LinearGradient fillShader;
        private float fillShaderSpan = 0f;
        private LinearGradient whiteWaveShader;
        private float whiteWaveSpan = 0f;
        private float fillAnimFrac = 0f;
        private float outlineAnimFrac = 0f;
        private ValueAnimator fillAnimator;
        private ValueAnimator outlineAnimator;
        private boolean pathsDirty = true;

        public HollowTraceTextView(Context context, String text, float textSizePx, Typeface tf,
                                   Drawable brandDrawable, int brandGapPx,
                                   boolean rgbFillEnabled, int fillStyle, boolean whiteOutlineEnabled,
                                   int fillSpeed, int fillGlowPercent, int outlineSpeed, int outlineGlowPercent) {
            super(context);
            this.text = text != null ? text : "";
            this.textSizePx = textSizePx > 0 ? textSizePx : spToPx(28f);
            if (tf != null) this.typeface = tf;
            this.brandGapPx = brandGapPx;
            this.rgbFillEnabled = rgbFillEnabled;
            this.fillStyle = fillStyle;
            this.whiteOutlineEnabled = whiteOutlineEnabled;
            this.fillSpeed = fillSpeed;
            this.fillGlowPercent = fillGlowPercent;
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

            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(Color.WHITE);
            fillGlowPaint.setStyle(Paint.Style.FILL);

            baseStrokePaint.setStyle(Paint.Style.STROKE);
            baseStrokePaint.setStrokeWidth(dpToPx(1.1f));
            baseStrokePaint.setStrokeJoin(Paint.Join.ROUND);
            baseStrokePaint.setStrokeCap(Paint.Cap.ROUND);
            baseStrokePaint.setColor(0x48FFFFFF);

            tailStrokePaint.setStyle(Paint.Style.STROKE);
            tailStrokePaint.setStrokeWidth(dpToPx(1.5f));
            tailStrokePaint.setStrokeJoin(Paint.Join.ROUND);
            tailStrokePaint.setStrokeCap(Paint.Cap.ROUND);
            tailStrokePaint.setColor(0x78FFFFFF);

            midStrokePaint.setStyle(Paint.Style.STROKE);
            midStrokePaint.setStrokeWidth(dpToPx(1.85f));
            midStrokePaint.setStrokeJoin(Paint.Join.ROUND);
            midStrokePaint.setStrokeCap(Paint.Cap.ROUND);
            midStrokePaint.setColor(0xD8FFFFFF);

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
            float fillGlowFrac = Math.max(0f, Math.min(1f, fillGlowPercent / 100f));
            if (fillGlowFrac > 0.05f) {
                fillGlowPaint.setMaskFilter(new BlurMaskFilter(
                        Math.max(1.5f, dpToPx(8.5f * fillGlowFrac)), BlurMaskFilter.Blur.NORMAL));
            } else {
                fillGlowPaint.setMaskFilter(null);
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
            if (brandFillAlpha != null && !brandFillAlpha.isRecycled()) {
                brandFillAlpha.recycle();
            }
            if (brandOutlineAlpha != null && !brandOutlineAlpha.isRecycled()) {
                brandOutlineAlpha.recycle();
            }
            brandFillAlpha = null;
            brandOutlineAlpha = null;
            brandOutlinePadPx = 0;
            brandDrawW = 0;
            brandDrawH = 0;
            this.brandGapPx = gapPx;
            if (d != null) {
                Rect bounds = d.getBounds();
                int w = bounds.width() > 0 ? bounds.width() : d.getIntrinsicWidth();
                int h = bounds.height() > 0 ? bounds.height() : d.getIntrinsicHeight();
                if (w > 0 && h > 0) {
                    Bitmap raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(raw);
                    disableCanvasNightMode(c);
                    Drawable copy = d.getConstantState() != null ? d.getConstantState().newDrawable().mutate() : d.mutate();
                    copy.setBounds(0, 0, w, h);
                    copy.clearColorFilter();
                    copy.draw(c);
                    brandFillAlpha = raw.extractAlpha();
                    int[] padOut = new int[1];
                    brandOutlineAlpha = buildHollowOutlineAlpha(raw, dpToPx(1.35f), padOut);
                    brandOutlinePadPx = padOut[0];
                    raw.recycle();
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
            this.rgbFillEnabled = rgbFillEnabled;
            this.fillStyle = fillStyle;
            this.whiteOutlineEnabled = whiteOutlineEnabled;
            this.fillSpeed = fillSpeed;
            this.fillGlowPercent = fillGlowPercent;
            this.outlineSpeed = outlineSpeed;
            this.outlineGlowPercent = outlineGlowPercent;
            this.fillShader = null;
            this.whiteWaveShader = null;
            updateGlowStyle();
            restartAnimator();
            invalidate();
        }

        private boolean hasColoredRgbFill() {
            return rgbFillEnabled && fillStyle != STYLE_HOLLOW_WHITE;
        }

        private void rebuildGlyphPaths(int viewW, int viewH) {
            fullPath.reset();
            contours.clear();
            contourLengths.clear();
            brandFillRect.setEmpty();
            brandOutlineRect.setEmpty();
            fillShader = null;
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
                // Align brand icon vertically with capital glyph height (slight visual optical lift)
                float bTop = (viewH - bh) * 0.5f;
                brandFillRect.set(startX, bTop, startX + bw, bTop + bh);
                // Exact sub-pixel alignment with buildHollowOutlineAlpha's exact padding!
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

        private void appendWrappedSegment(Path dst, Path contour, float len, float startFrac, float spanFrac) {
            tempPm.setPath(contour, false);
            float s = (startFrac - (float) Math.floor(startFrac)) * len;
            float segLen = Math.min(len * 0.96f, len * spanFrac);
            float e = s + segLen;
            if (e <= len) {
                tempPm.getSegment(s, e, dst, true);
            } else {
                tempPm.getSegment(s, len, dst, true);
                tempPm.getSegment(0f, e - len, dst, true);
            }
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
            if (fillAnimator != null) {
                fillAnimator.cancel();
                fillAnimator = null;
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
            if (hasColoredRgbFill()) {
                fillAnimator = ValueAnimator.ofFloat(0f, 1f);
                fillAnimator.setDuration(durationForSpeed(fillSpeed));
                fillAnimator.setRepeatCount(ValueAnimator.INFINITE);
                fillAnimator.setRepeatMode(ValueAnimator.RESTART);
                fillAnimator.setInterpolator(new LinearInterpolator());
                fillAnimator.addUpdateListener(va -> {
                    fillAnimFrac = (Float) va.getAnimatedValue();
                    invalidate();
                });
                trackAnimator(fillAnimator);
                fillAnimator.start();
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

            boolean coloredFill = hasColoredRgbFill();
            int leadColor = Color.WHITE;
            if (coloredFill) {
                int[] palette = paletteFor(fillStyle);
                float span = Math.max(260f, getWidth() * 1.35f);
                if (fillShader == null || Math.abs(span - fillShaderSpan) > 40f) {
                    fillShader = new LinearGradient(0f, 0f, span, 0f, palette, null, Shader.TileMode.REPEAT);
                    fillShaderSpan = span;
                }
                fillShaderMatrix.setTranslate(fillAnimFrac * fillShaderSpan, 0f);
                fillShader.setLocalMatrix(fillShaderMatrix);
                fillPaint.setShader(fillShader);
                leadColor = samplePalette(palette, 1f - fillAnimFrac);
            }

            // Sync a single continuous white neon shimmer wave across BOTH iQOO and Z9 Turbo!
            if (whiteOutlineEnabled) {
                float wSpan = Math.max(260f, getWidth() * 1.35f);
                if (whiteWaveShader == null || Math.abs(wSpan - whiteWaveSpan) > 40f) {
                    whiteWaveShader = new LinearGradient(0f, 0f, wSpan, 0f, WHITE_BEAM_WAVE, null, Shader.TileMode.REPEAT);
                    whiteWaveSpan = wSpan;
                }
                whiteWaveMatrix.setTranslate(outlineAnimFrac * whiteWaveSpan, 0f);
                whiteWaveShader.setLocalMatrix(whiteWaveMatrix);
            }

            // 1. Stock brand icon (e.g. iQOO) — pure ALPHA_8 rendering
            if (brandFillAlpha != null && !brandFillAlpha.isRecycled() && !brandFillRect.isEmpty()) {
                if (coloredFill) {
                    if (fillGlowPercent > 5) {
                        int gAlpha = Math.round(165f * (fillGlowPercent / 100f));
                        fillGlowPaint.setColor(Color.argb(gAlpha, Color.red(leadColor), Color.green(leadColor), Color.blue(leadColor)));
                        canvas.drawBitmap(brandFillAlpha, null, brandFillRect, fillGlowPaint);
                    }
                    canvas.drawBitmap(brandFillAlpha, null, brandFillRect, fillPaint);
                }

                if (brandOutlineAlpha != null && !brandOutlineAlpha.isRecycled() && !brandOutlineRect.isEmpty()) {
                    if (whiteOutlineEnabled) {
                        if (outlineGlowPercent > 5) {
                            brandOutlineGlowPaint.setShader(whiteWaveShader);
                            canvas.drawBitmap(brandOutlineAlpha, null, brandOutlineRect, brandOutlineGlowPaint);
                        }
                        brandOutlinePaint.setShader(whiteWaveShader);
                        canvas.drawBitmap(brandOutlineAlpha, null, brandOutlineRect, brandOutlinePaint);
                    } else if (!coloredFill) {
                        brandOutlinePaint.setShader(null);
                        brandOutlinePaint.setColor(0x55FFFFFF);
                        canvas.drawBitmap(brandOutlineAlpha, null, brandOutlineRect, brandOutlinePaint);
                    }
                }
            }

            if (fullPath.isEmpty()) {
                return;
            }

            // 2. Interior Fill of Text (independent fillSpeed & fillGlowPercent)
            if (coloredFill) {
                if (fillGlowPercent > 5) {
                    int gAlpha = Math.round(165f * (fillGlowPercent / 100f));
                    fillGlowPaint.setColor(Color.argb(gAlpha, Color.red(leadColor), Color.green(leadColor), Color.blue(leadColor)));
                    canvas.drawPath(fullPath, fillGlowPaint);
                }
                canvas.drawPath(fullPath, fillPaint);
            } else if (!whiteOutlineEnabled) {
                canvas.drawPath(fullPath, baseStrokePaint);
            }

            // 3. Unified White Outline Shimmer Wave on Text — exact same continuous wave as iQOO!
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
     * Custom logo renderer for transparent PNG logos supporting independent layering of:
     *  - Interior Fill: Original PNG / Flowing RGB (Rainbow, Cyber, Fire) / Transparent Hollow
     *  - Independent Pure-White Outline Beam (ALPHA_8 mask -> zero black artifacts!)
     *  - Respects stock horizontal alignment (RIGHT on OriginOS 6, CENTER/LEFT on OriginOS 5).
     */
    public static final class RgbLogoImageView extends View {
        private Bitmap bitmap;
        private Bitmap alphaMask;
        private Bitmap hollowOutlineAlpha;
        private int hollowPadPx;
        private boolean rgbEnabled;
        private int style;
        private boolean whiteOutlineEnabled;
        private int fillSpeed;
        private int fillGlowPercent;
        private int outlineSpeed;
        private int outlineGlowPercent;
        private int horizontalGravity = Gravity.CENTER_HORIZONTAL;

        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint fillShaderPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint fillGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint outlineGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Matrix shaderMatrix = new Matrix();
        private final Matrix whiteWaveMatrix = new Matrix();
        private final RectF dstRect = new RectF();
        private final RectF outlineRect = new RectF();

        private LinearGradient linearShader;
        private LinearGradient whiteWaveShader;
        private float shaderSpan = 0f;
        private float whiteSpan = 0f;
        private float fillAnimFrac = 0f;
        private float outlineAnimFrac = 0f;
        private ValueAnimator fillAnimator;
        private ValueAnimator outlineAnimator;

        public RgbLogoImageView(Context context, boolean rgbEnabled, int style,
                                boolean whiteOutlineEnabled,
                                int fillSpeed, int fillGlowPercent, int outlineSpeed, int outlineGlowPercent) {
            super(context);
            this.rgbEnabled = rgbEnabled;
            this.style = style;
            this.whiteOutlineEnabled = whiteOutlineEnabled;
            this.fillSpeed = fillSpeed;
            this.fillGlowPercent = fillGlowPercent;
            this.outlineSpeed = outlineSpeed;
            this.outlineGlowPercent = outlineGlowPercent;
            this.fillShaderPaint.setColor(Color.WHITE);
            this.outlinePaint.setColor(Color.WHITE);
            disableVivoNightMode(this);
            updateGlowFilter();
        }

        public void setHorizontalGravity(int gravity) {
            this.horizontalGravity = gravity;
            computeDstRect();
            invalidate();
        }

        private boolean needsOutlineMask() {
            return whiteOutlineEnabled || (rgbEnabled && style == STYLE_HOLLOW_WHITE);
        }

        private boolean hasRgbFill() {
            return rgbEnabled && style != STYLE_HOLLOW_WHITE;
        }

        private boolean needsAnimation() {
            return hasRgbFill() || whiteOutlineEnabled;
        }

        public void setLogoBitmap(Bitmap bmp) {
            this.bitmap = bmp;
            if (this.alphaMask != null && !this.alphaMask.isRecycled()) {
                this.alphaMask.recycle();
            }
            if (this.hollowOutlineAlpha != null && !this.hollowOutlineAlpha.isRecycled()) {
                this.hollowOutlineAlpha.recycle();
            }
            this.alphaMask = null;
            this.hollowOutlineAlpha = null;
            this.hollowPadPx = 0;
            if (bmp != null && !bmp.isRecycled()) {
                try {
                    this.alphaMask = bmp.extractAlpha();
                } catch (Throwable ignored) {
                }
                if (needsOutlineMask()) {
                    float stroke = Math.max(2f, Math.min(6f, bmp.getHeight() * 0.03f));
                    int[] padOut = new int[1];
                    this.hollowOutlineAlpha = buildHollowOutlineAlpha(bmp, stroke, padOut);
                    this.hollowPadPx = padOut[0];
                }
            }
            computeDstRect();
            invalidate();
        }

        public void updateRgbConfig(boolean rgbEnabled, int style, boolean whiteOutlineEnabled,
                                    int fillSpeed, int fillGlowPercent, int outlineSpeed, int outlineGlowPercent) {
            this.rgbEnabled = rgbEnabled;
            this.style = style;
            this.whiteOutlineEnabled = whiteOutlineEnabled;
            this.fillSpeed = fillSpeed;
            this.fillGlowPercent = fillGlowPercent;
            this.outlineSpeed = outlineSpeed;
            this.outlineGlowPercent = outlineGlowPercent;
            this.linearShader = null;
            this.whiteWaveShader = null;
            if (needsOutlineMask() && hollowOutlineAlpha == null
                    && bitmap != null && !bitmap.isRecycled()) {
                float stroke = Math.max(2f, Math.min(6f, bitmap.getHeight() * 0.03f));
                int[] padOut = new int[1];
                this.hollowOutlineAlpha = buildHollowOutlineAlpha(bitmap, stroke, padOut);
                this.hollowPadPx = padOut[0];
            }
            updateGlowFilter();
            restartAnimatorIfNeeded();
            invalidate();
        }

        private void updateGlowFilter() {
            float fillFrac = Math.max(0f, Math.min(1f, fillGlowPercent / 100f));
            float outlineFrac = Math.max(0f, Math.min(1f, outlineGlowPercent / 100f));
            boolean anyGlow = (hasRgbFill() && fillFrac > 0.05f) || (whiteOutlineEnabled && outlineFrac > 0.05f);
            if (hasRgbFill() && fillFrac > 0.05f) {
                float blurPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, 9f * fillFrac, getResources().getDisplayMetrics());
                fillGlowPaint.setMaskFilter(new BlurMaskFilter(Math.max(1f, blurPx), BlurMaskFilter.Blur.NORMAL));
            } else {
                fillGlowPaint.setMaskFilter(null);
            }
            if (whiteOutlineEnabled && outlineFrac > 0.05f) {
                float blurPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, 9f * outlineFrac, getResources().getDisplayMetrics());
                outlineGlowPaint.setMaskFilter(new BlurMaskFilter(Math.max(1f, blurPx), BlurMaskFilter.Blur.NORMAL));
            } else {
                outlineGlowPaint.setMaskFilter(null);
            }
            setLayerType(anyGlow ? LAYER_TYPE_SOFTWARE : LAYER_TYPE_NONE, null);
        }

        private void computeDstRect() {
            int vw = getWidth() - getPaddingLeft() - getPaddingRight();
            int vh = getHeight() - getPaddingTop() - getPaddingBottom();
            if (vw <= 0 || vh <= 0 || bitmap == null || bitmap.isRecycled()) {
                dstRect.setEmpty();
                outlineRect.setEmpty();
                return;
            }
            float bw = bitmap.getWidth();
            float bh = bitmap.getHeight();
            if (bw <= 0 || bh <= 0) {
                dstRect.setEmpty();
                outlineRect.setEmpty();
                return;
            }
            boolean hasGlow = (hasRgbFill() && fillGlowPercent > 5) || (whiteOutlineEnabled && outlineGlowPercent > 5);
            float pad = hasGlow
                    ? TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 6f, getResources().getDisplayMetrics())
                    : 0f;
            float availW = Math.max(1f, vw - pad * 2f);
            float availH = Math.max(1f, vh - pad * 2f);
            float scale = Math.min(availW / bw, availH / bh);
            float dw = bw * scale;
            float dh = bh * scale;
            float left;
            if (horizontalGravity == Gravity.RIGHT || horizontalGravity == Gravity.END) {
                left = getPaddingLeft() + vw - pad - dw;
            } else if (horizontalGravity == Gravity.LEFT || horizontalGravity == Gravity.START) {
                left = getPaddingLeft() + pad;
            } else {
                left = getPaddingLeft() + (vw - dw) * 0.5f;
            }
            float top = getPaddingTop() + (vh - dh) * 0.5f;
            dstRect.set(left, top, left + dw, top + dh);
            float padScaled = hollowPadPx * scale;
            outlineRect.set(left - padScaled, top - padScaled, left + dw + padScaled, top + dh + padScaled);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            computeDstRect();
            linearShader = null;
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
            if (fillAnimator != null) {
                fillAnimator.cancel();
                fillAnimator = null;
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
            if (hasRgbFill()) {
                fillAnimator = ValueAnimator.ofFloat(0f, 1f);
                fillAnimator.setDuration(durationForSpeed(fillSpeed));
                fillAnimator.setRepeatCount(ValueAnimator.INFINITE);
                fillAnimator.setRepeatMode(ValueAnimator.RESTART);
                fillAnimator.setInterpolator(new LinearInterpolator());
                fillAnimator.addUpdateListener(va -> {
                    fillAnimFrac = (Float) va.getAnimatedValue();
                    invalidate();
                });
                trackAnimator(fillAnimator);
                fillAnimator.start();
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
            if (bitmap == null || bitmap.isRecycled() || dstRect.isEmpty()) {
                return;
            }

            boolean isHollow = rgbEnabled && style == STYLE_HOLLOW_WHITE;
            boolean hasFill = hasRgbFill();

            // 1. Interior fill layer (independent fillSpeed & fillGlowPercent)
            if (hasFill && alphaMask != null && !alphaMask.isRecycled()) {
                int[] palette = paletteFor(style);
                float span = Math.max(240f, dstRect.width() * 1.4f);
                if (linearShader == null || Math.abs(span - shaderSpan) > 20f) {
                    linearShader = new LinearGradient(0f, 0f, span, 0f, palette, null, Shader.TileMode.REPEAT);
                    shaderSpan = span;
                }
                shaderMatrix.setTranslate(fillAnimFrac * shaderSpan, 0f);
                linearShader.setLocalMatrix(shaderMatrix);

                if (fillGlowPercent > 5) {
                    int leadColor = samplePalette(palette, 1f - fillAnimFrac);
                    int alpha = Math.round(185f * (fillGlowPercent / 100f));
                    fillGlowPaint.setColor(Color.argb(alpha, Color.red(leadColor), Color.green(leadColor), Color.blue(leadColor)));
                    canvas.drawBitmap(alphaMask, null, dstRect, fillGlowPaint);
                }

                fillShaderPaint.setShader(linearShader);
                canvas.drawBitmap(alphaMask, null, dstRect, fillShaderPaint);
            } else if (!isHollow) {
                canvas.drawBitmap(bitmap, null, dstRect, bmpPaint);
            }

            // 2. Independent Luminous White Outline Beam (independent outlineSpeed & outlineGlowPercent)
            if ((whiteOutlineEnabled || isHollow) && hollowOutlineAlpha != null && !hollowOutlineAlpha.isRecycled()) {
                if (whiteOutlineEnabled) {
                    float wSpan = Math.max(200f, outlineRect.width() * 1.5f);
                    if (whiteWaveShader == null || Math.abs(wSpan - whiteSpan) > 20f) {
                        whiteWaveShader = new LinearGradient(0f, 0f, wSpan, 0f, WHITE_BEAM_WAVE, null, Shader.TileMode.REPEAT);
                        whiteSpan = wSpan;
                    }
                    whiteWaveMatrix.setTranslate(outlineAnimFrac * whiteSpan, 0f);
                    whiteWaveShader.setLocalMatrix(whiteWaveMatrix);

                    if (outlineGlowPercent > 5) {
                        outlineGlowPaint.setColor(Color.argb(Math.round(220f * (outlineGlowPercent / 100f)), 255, 255, 255));
                        outlineGlowPaint.setShader(whiteWaveShader);
                        canvas.drawBitmap(hollowOutlineAlpha, null, outlineRect, outlineGlowPaint);
                    }
                    outlinePaint.setShader(whiteWaveShader);
                    canvas.drawBitmap(hollowOutlineAlpha, null, outlineRect, outlinePaint);
                } else {
                    outlinePaint.setShader(null);
                    outlinePaint.setColor(0x55FFFFFF);
                    canvas.drawBitmap(hollowOutlineAlpha, null, outlineRect, outlinePaint);
                }
            }
        }
    }
}
