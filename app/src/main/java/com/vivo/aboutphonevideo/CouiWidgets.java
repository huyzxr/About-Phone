package com.vivo.aboutphonevideo;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Authentic ColorOS 17 (COUI 17) UI Kit modeled after suqi8/coui:
 * - Official COUI 17 Light (#F0F1F2 / #FFFFFF) & OLED Dark (#000000 / #1A1A1A) palettes
 * - 8 official COUI 17 accent color families (COUI Blue, Azure, Green, Mint, Orange, Coral Red, Amber, Violet)
 * - Lamé G2 Squircle cards (22dp–28dp, w=2.5/3.0) & Oplus Soft Capsule pills/switches/sliders/progress bars
 * - Zero external dependencies & Vivo Forced-Dark immunity
 */
public final class CouiWidgets {

    public static final int POS_SINGLE = 0;
    public static final int POS_TOP = 1;
    public static final int POS_MIDDLE = 2;
    public static final int POS_BOTTOM = 3;

    public static final int ICON_CHECK = 1;
    public static final int ICON_ALERT = 2;
    public static final int ICON_MEDIA = 3;
    public static final int ICON_WALLPAPER = 4;
    public static final int ICON_SPARKLES = 5;
    public static final int ICON_CPU = 6;
    public static final int ICON_PERSON = 7;
    public static final int ICON_BOOK = 8;
    public static final int ICON_INFO = 9;
    public static final int ICON_GLOBE = 10;
    public static final int ICON_LINK = 11;
    public static final int ICON_LAYER_BG = 12;
    public static final int ICON_LAYER_BORDER = 13;
    public static final int ICON_LAYER_TEXT = 14;
    public static final int ICON_BATTERY = 15;
    public static final int ICON_UPDATE = 16;
    public static final int ICON_THEME = 17;
    public static final int ICON_REFRESH = 18;
    public static final int ICON_GITHUB = 19;

    /** Official ColorOS 17 (COUI 17) accent color families (suqi8/coui COUIThemeColor.kt). */
    public static final class AccentFamily {
        public final String id;
        public final String labelEn;
        public final String labelVi;
        public final int lightPrimary;
        public final int darkPrimary;
        public final int lightPrimaryText;
        public final int darkPrimaryText;

        public AccentFamily(String id, String labelEn, String labelVi,
                int lightPrimary, int darkPrimary,
                int lightPrimaryText, int darkPrimaryText) {
            this.id = id;
            this.labelEn = labelEn;
            this.labelVi = labelVi;
            this.lightPrimary = lightPrimary;
            this.darkPrimary = darkPrimary;
            this.lightPrimaryText = lightPrimaryText;
            this.darkPrimaryText = darkPrimaryText;
        }

        public int primary(boolean light) {
            return light ? lightPrimary : darkPrimary;
        }

        public int primaryText(boolean light) {
            return light ? lightPrimaryText : darkPrimaryText;
        }
    }

    public static final AccentFamily[] ACCENT_FAMILIES = {
            new AccentFamily("blue",   "COUI Blue", "Xanh COUI",    0xFF0080FF, 0xFF1A8CFF, 0xFF0080FF, 0xFF5C9DFF),
            new AccentFamily("azure",  "Azure",     "Xanh Trời",    0xFF00A1FF, 0xFF209DE5, 0xFF0090E6, 0xFF45ABE5),
            new AccentFamily("green",  "Green",     "Xanh Lá",      0xFF00BD13, 0xFF24B232, 0xFF00990F, 0xFF34C749),
            new AccentFamily("mint",   "Mint",      "Bạc Hà",       0xFF00CC88, 0xFF1AB883, 0xFF00A870, 0xFF34C998),
            new AccentFamily("orange", "Orange",    "Cam Rực",      0xFFFF7700, 0xFFF08222, 0xFFEB6E00, 0xFFFF9838),
            new AccentFamily("red",    "Coral Red", "Đỏ San Hô",    0xFFEB3B2F, 0xFFEB493D, 0xFFDB382C, 0xFFFF6C61),
            new AccentFamily("amber",  "Amber",     "Vàng Hổ Phách",0xFFFFB200, 0xFFE5A100, 0xFFCF8F00, 0xFFFFBE2E),
            new AccentFamily("violet", "Violet",    "Tím Lam",      0xFF5A47FF, 0xFF7161FF, 0xFF5A47FF, 0xFF8E82FF),
    };

    public static AccentFamily accentFamily(int idx) {
        if (idx < 0 || idx >= ACCENT_FAMILIES.length) return ACCENT_FAMILIES[0];
        return ACCENT_FAMILIES[idx];
    }

    /** Active COUI 17 palette with calibrated Light & Dark ColorOS surface hierarchy. */
    public static final class Palette {
        public boolean light;
        public int accentIndex;

        public int canvas;            // #F0F1F2 (Light) / #000000 (Dark OLED)
        public int card;              // #FFFFFF (Light) / #1A1A1A (Dark)
        public int cardElevated;      // #F7F8FA (Light) / #222222 (Dark)
        public int container;         // #EBEBEB (Light) / #262626 (Dark)
        public int containerStrong;   // #DFDFE2 (Light) / #333333 (Dark)
        public int inputBg;           // #F4F5F6 (Light) / #242424 (Dark)
        public int navGlass;          // Frosted COUI Top Bar background
        public int divider;           // Subtle ColorOS hairline divider
        public int cardStroke;        // Subtle border for elevated sheets/dialogs

        public int textPrimary;       // 90% black / 90% white
        public int textSecondary;     // 54% black / 54% white
        public int textTertiary;      // 28% black / 32% white

        public int primary;           // COUI Accent fill (e.g. #0080FF / #1A8CFF)
        public int onPrimary;         // #FFFFFF
        public int primarySoft;       // Soft tinted container (14–22% accent)
        public int primaryText;       // High-contrast COUI accent label

        public int success;           // #00BD13 / #24B232
        public int successSoft;
        public int onSuccessSoft;

        public int error;             // #DB382C / #FF6C61
        public int errorSoft;
        public int onErrorSoft;

        public int warning;           // #FF7700 / #F08222

        // Official COUI 17 category icon accents
        public int accentBlue;
        public int accentAzure;
        public int accentGreen;
        public int accentMint;
        public int accentOrange;
        public int accentRed;
        public int accentAmber;
        public int accentViolet;
    }

    private static Palette activePalette = buildPalette(true, 0);

    private CouiWidgets() {}

    public static Palette palette() {
        return activePalette;
    }

    public static Palette initTheme(boolean lightMode, int accentIndex) {
        activePalette = buildPalette(lightMode, accentIndex);
        return activePalette;
    }

    private static Palette buildPalette(boolean light, int accentIndex) {
        AccentFamily fam = accentFamily(accentIndex);
        Palette p = new Palette();
        p.light = light;
        p.accentIndex = (accentIndex >= 0 && accentIndex < ACCENT_FAMILIES.length) ? accentIndex : 0;

        if (light) {
            p.canvas = 0xFFF0F1F2;
            p.card = 0xFFFFFFFF;
            p.cardElevated = 0xFFF6F7F8;
            p.container = 0xFFEBECEE;
            p.containerStrong = 0xFFDCDDE0;
            p.inputBg = 0xFFF3F4F6;
            p.navGlass = 0xECF0F1F2;
            p.divider = 0x16000000;
            p.cardStroke = 0x0F000000;

            p.textPrimary = 0xE6000000;
            p.textSecondary = 0x8A000000;
            p.textTertiary = 0x47000000;

            p.primary = fam.lightPrimary;
            p.onPrimary = 0xFFFFFFFF;
            p.primarySoft = blend(0xFFFFFFFF, fam.lightPrimary, 0.13f);
            p.primaryText = fam.lightPrimaryText;

            p.success = 0xFF00BD13;
            p.successSoft = 0xFFE6F8E8;
            p.onSuccessSoft = 0xFF007D0C;

            p.error = 0xFFDB382C;
            p.errorSoft = 0xFFFEECEB;
            p.onErrorSoft = 0xFFB5251B;

            p.warning = 0xFFFF7700;

            p.accentBlue = 0xFF0080FF;
            p.accentAzure = 0xFF00A1FF;
            p.accentGreen = 0xFF00BD13;
            p.accentMint = 0xFF00B87A;
            p.accentOrange = 0xFFFF7700;
            p.accentRed = 0xFFEB3B2F;
            p.accentAmber = 0xFFE59E00;
            p.accentViolet = 0xFF5A47FF;
        } else {
            p.canvas = 0xFF000000;
            p.card = 0xFF1A1A1A;
            p.cardElevated = 0xFF222222;
            p.container = 0xFF262626;
            p.containerStrong = 0xFF333333;
            p.inputBg = 0xFF242424;
            p.navGlass = 0xEB0A0A0A;
            p.divider = 0x1FFFFFFF;
            p.cardStroke = 0x18FFFFFF;

            p.textPrimary = 0xEBFFFFFF;
            p.textSecondary = 0x8CFFFFFF;
            p.textTertiary = 0x52FFFFFF;

            p.primary = fam.darkPrimary;
            p.onPrimary = 0xFFFFFFFF;
            p.primarySoft = blend(0xFF1A1A1A, fam.darkPrimary, 0.24f);
            p.primaryText = fam.darkPrimaryText;

            p.success = 0xFF24B232;
            p.successSoft = 0xFF122B16;
            p.onSuccessSoft = 0xFF63E672;

            p.error = 0xFFFF6C61;
            p.errorSoft = 0xFF301715;
            p.onErrorSoft = 0xFFFF9A92;

            p.warning = 0xFFF08222;

            p.accentBlue = 0xFF3399FF;
            p.accentAzure = 0xFF3CB2F5;
            p.accentGreen = 0xFF34C749;
            p.accentMint = 0xFF26CC94;
            p.accentOrange = 0xFFFF9233;
            p.accentRed = 0xFFFF6C61;
            p.accentAmber = 0xFFFFBE2E;
            p.accentViolet = 0xFF8E82FF;
        }
        return p;
    }

    public static int dp(Context ctx, float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }

    public static float dpF(Context ctx, float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics());
    }

    public static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(color), Color.green(color), Color.blue(color));
    }

    public static int blend(int from, int to, float frac) {
        float f = Math.max(0f, Math.min(1f, frac));
        float inv = 1f - f;
        int r = Math.round(Color.red(from) * inv + Color.red(to) * f);
        int g = Math.round(Color.green(from) * inv + Color.green(to) * f);
        int b = Math.round(Color.blue(from) * inv + Color.blue(to) * f);
        return Color.rgb(r, g, b);
    }

    public static int softTint(int accentColor) {
        Palette p = palette();
        return p.light
                ? blend(0xFFFFFFFF, accentColor, 0.13f)
                : blend(p.card, accentColor, 0.22f);
    }

    public static int onSoftTint(int accentColor) {
        Palette p = palette();
        return p.light
                ? blend(accentColor, Color.BLACK, 0.10f)
                : blend(accentColor, Color.WHITE, 0.14f);
    }

    // ==================== COUI 17 TYPOGRAPHY & DIVIDERS ====================

    public static TextView createSectionHeader(Context ctx, String text) {
        Palette p = palette();
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(p.textSecondary);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.8f);
        tv.setLetterSpacing(0.01f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setPadding(dp(ctx, 16), dp(ctx, 18), dp(ctx, 16), dp(ctx, 8));
        return tv;
    }

    public static TextView createSectionFooter(Context ctx, String text) {
        Palette p = palette();
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(p.textSecondary);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tv.setLineSpacing(dpF(ctx, 2.5f), 1.0f);
        tv.setPadding(dp(ctx, 16), dp(ctx, 8), dp(ctx, 16), dp(ctx, 6));
        return tv;
    }

    public static View createHairline(Context ctx, int insetStartDp) {
        Palette p = palette();
        View line = new View(ctx);
        line.setBackgroundColor(p.divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 0.6f)));
        lp.leftMargin = dp(ctx, insetStartDp);
        lp.rightMargin = dp(ctx, insetStartDp > 0 ? 16 : 0);
        line.setLayoutParams(lp);
        return line;
    }

    // ==================== COUI 17 G2 SQUIRCLE CARDS ====================

    public static LinearLayout createCouiCard(Context ctx) {
        return createCouiCard(ctx, palette().card);
    }

    public static LinearLayout createCouiCard(Context ctx, int bgColor) {
        return createCouiGroupCard(ctx, POS_SINGLE, bgColor);
    }

    public static LinearLayout createCouiGroupCard(Context ctx, int position) {
        return createCouiGroupCard(ctx, position, palette().card);
    }

    public static LinearLayout createCouiGroupCard(Context ctx, int position, int bgColor) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(createSquircleDrawable(ctx, position, bgColor, 0, 0f));
        card.setClipToOutline(true);
        RgbLogoEffect.disableVivoNightMode(card);
        return card;
    }

    public static CouiSquircle.SquircleDrawable createSquircleDrawable(
            Context ctx, int position, int bgColor, int strokeColor, float strokeDp) {
        float big = dpF(ctx, 22f);
        float small = dpF(ctx, 8f);
        float tl = (position == POS_SINGLE || position == POS_TOP) ? big : small;
        float tr = tl;
        float bl = (position == POS_SINGLE || position == POS_BOTTOM) ? big : small;
        float br = bl;
        float sw = strokeDp > 0f ? dpF(ctx, strokeDp) : 0f;
        return new CouiSquircle.SquircleDrawable(
                bgColor, tl, tr, br, bl, CouiSquircle.WEIGHT_NORMAL, strokeColor, sw);
    }

    public static CouiSquircle.SquircleDrawable createDialogDrawable(Context ctx, int bgColor) {
        Palette p = palette();
        return new CouiSquircle.SquircleDrawable(
                bgColor, dpF(ctx, 28f), CouiSquircle.WEIGHT_LARGE, p.cardStroke, dpF(ctx, 0.8f));
    }

    public static CouiSquircle.SquircleDrawable createCapsuleDrawable(Context ctx, int bgColor) {
        return new CouiSquircle.SquircleDrawable(bgColor, dpF(ctx, 999f), CouiSquircle.WEIGHT_CAPSULE);
    }

    public static CouiSquircle.SquircleDrawable createCapsuleDrawable(Context ctx, int bgColor, int strokeColor, float strokeDp) {
        return new CouiSquircle.SquircleDrawable(
                bgColor, dpF(ctx, 999f), CouiSquircle.WEIGHT_CAPSULE, strokeColor, dpF(ctx, strokeDp));
    }

    // ==================== COUI 17 TACTILE SPRING INTERACTION ====================

    public static void attachCouiPress(View v) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate()
                            .scaleX(0.972f)
                            .scaleY(0.972f)
                            .alpha(0.86f)
                            .setDuration(85L)
                            .setInterpolator(new DecelerateInterpolator(1.6f))
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .alpha(1.0f)
                            .setDuration(220L)
                            .setInterpolator(new DecelerateInterpolator(2.0f))
                            .start();
                    break;
            }
            return false;
        });
    }

    /** ColorOS 17 Oplus Soft Capsule button with crisp typography and tactile press. */
    public static TextView createCapsuleButton(Context ctx, String label, int bgColor, int textColor, View.OnClickListener listener) {
        TextView btn = new TextView(ctx);
        btn.setText(label);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.8f);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        btn.setSingleLine(true);
        btn.setEllipsize(TextUtils.TruncateAt.END);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 14), dp(ctx, 11), dp(ctx, 14), dp(ctx, 11));
        btn.setBackground(createCapsuleDrawable(ctx, bgColor));
        btn.setClickable(true);
        btn.setFocusable(true);
        RgbLogoEffect.disableVivoNightMode(btn);
        attachCouiPress(btn);
        btn.setOnClickListener(listener);
        return btn;
    }

    public static LinearLayout createActionRow(Context ctx, String label, int textColor, boolean showChevron, View.OnClickListener listener) {
        Palette p = palette();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 14));
        row.setClickable(true);
        row.setFocusable(true);

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (showChevron) {
            TextView chev = new TextView(ctx);
            chev.setText("\u203A");
            chev.setTextColor(p.textTertiary);
            chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
            chev.setIncludeFontPadding(false);
            row.addView(chev);
        }

        attachCouiPress(row);
        row.setOnClickListener(listener);
        return row;
    }

    public static LinearLayout createCardHeaderRow(Context ctx, int iconType, int accentColor, String title, String subtitle) {
        Palette p = palette();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 16), dp(ctx, 15), dp(ctx, 16), dp(ctx, 11));

        CouiIconBadge badge = new CouiIconBadge(ctx, iconType, softTint(accentColor), onSoftTint(accentColor));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(ctx, 36), dp(ctx, 36));
        bLp.rightMargin = dp(ctx, 12);
        row.addView(badge, bLp);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextColor(p.textPrimary);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.8f);
        titleTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        col.addView(titleTv);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subTv = new TextView(ctx);
            subTv.setText(subtitle);
            subTv.setTextColor(p.textSecondary);
            subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
            subTv.setPadding(0, dp(ctx, 2), 0, 0);
            col.addView(subTv);
        }

        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    // ==================== COUI 17 SEGMENTED PILL CONTROL ====================

    /** Authentic ColorOS 17 segmented pill tab group with elevated active G2 squircle. */
    public static final class CouiSegmentedControl extends LinearLayout {
        public interface OnSelectedListener {
            void onSelected(int index);
        }

        private final TextView[] tabs;
        private int selectedIndex;
        private final OnSelectedListener listener;

        public CouiSegmentedControl(Context ctx, String[] items, int initialIndex, OnSelectedListener listener) {
            super(ctx);
            this.selectedIndex = Math.max(0, Math.min(items.length - 1, initialIndex));
            this.listener = listener;
            this.tabs = new TextView[items.length];

            Palette p = palette();
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            int pad = dp(ctx, 3.5f);
            setPadding(pad, pad, pad, pad);
            setBackground(new CouiSquircle.SquircleDrawable(
                    p.container, dpF(ctx, 14f), CouiSquircle.WEIGHT_NORMAL));
            RgbLogoEffect.disableVivoNightMode(this);

            for (int i = 0; i < items.length; i++) {
                final int idx = i;
                TextView tv = new TextView(ctx);
                tv.setText(items[i]);
                tv.setGravity(Gravity.CENTER);
                tv.setSingleLine(true);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, items.length >= 4 ? 12.2f : 13.2f);
                tv.setPadding(dp(ctx, 6), dp(ctx, 9), dp(ctx, 6), dp(ctx, 9));
                tv.setOnClickListener(v -> {
                    if (selectedIndex != idx) {
                        setSelectedIndex(idx, true);
                    }
                });
                tabs[i] = tv;
                addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            refreshVisuals(false);
        }

        public void setSelectedIndex(int idx, boolean notify) {
            if (idx < 0 || idx >= tabs.length) return;
            this.selectedIndex = idx;
            refreshVisuals(true);
            if (notify && listener != null) {
                listener.onSelected(idx);
            }
        }

        private void refreshVisuals(boolean animate) {
            Context ctx = getContext();
            Palette p = palette();
            float itemR = dpF(ctx, 11f);
            int activeBg = p.light ? 0xFFFFFFFF : 0xFF363636;

            for (int i = 0; i < tabs.length; i++) {
                boolean active = (i == selectedIndex);
                TextView tv = tabs[i];
                if (active) {
                    tv.setBackground(new CouiSquircle.SquircleDrawable(
                            activeBg, itemR, CouiSquircle.WEIGHT_LARGE, p.cardStroke, dpF(ctx, 0.5f)));
                    tv.setTextColor(p.primaryText);
                    tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                    if (animate) {
                        tv.setScaleX(0.95f);
                        tv.setScaleY(0.95f);
                        tv.animate().scaleX(1f).scaleY(1f).setDuration(190L)
                                .setInterpolator(new DecelerateInterpolator(2f)).start();
                    }
                } else {
                    tv.setBackground(null);
                    tv.setTextColor(p.textSecondary);
                    tv.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                }
            }
        }
    }

    // ==================== COUI 17 ACCENT COLOR SWATCH BAR ====================

    /** Row of 8 official COUI 17 accent color circles with crisp selection ring. */
    public static final class CouiAccentSwatchBar extends LinearLayout {
        public interface OnAccentSelected {
            void onAccentSelected(int index);
        }

        public CouiAccentSwatchBar(Context ctx, int selectedIdx, OnAccentSelected listener) {
            super(ctx);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            RgbLogoEffect.disableVivoNightMode(this);

            Palette p = palette();
            for (int i = 0; i < ACCENT_FAMILIES.length; i++) {
                final int idx = i;
                final boolean active = (i == selectedIdx);
                final int swatchColor = ACCENT_FAMILIES[i].primary(p.light);

                SwatchDot dot = new SwatchDot(ctx, swatchColor, active, p.card);
                attachCouiPress(dot);
                dot.setOnClickListener(v -> {
                    if (listener != null) listener.onAccentSelected(idx);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(ctx, 32), 1f);
                addView(dot, lp);
            }
        }

        private static final class SwatchDot extends View {
            private final int color;
            private final boolean selected;
            private final int ringBg;
            private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path checkPath = new Path();

            SwatchDot(Context ctx, int color, boolean selected, int ringBg) {
                super(ctx);
                this.color = color;
                this.selected = selected;
                this.ringBg = ringBg;
                RgbLogoEffect.disableVivoNightMode(this);
                fillPaint.setStyle(Paint.Style.FILL);
                ringPaint.setStyle(Paint.Style.STROKE);
                ringPaint.setStrokeWidth(dpF(ctx, 2f));
                checkPaint.setStyle(Paint.Style.STROKE);
                checkPaint.setColor(Color.WHITE);
                checkPaint.setStrokeCap(Paint.Cap.ROUND);
                checkPaint.setStrokeJoin(Paint.Join.ROUND);
                checkPaint.setStrokeWidth(dpF(ctx, 2f));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                RgbLogoEffect.disableCanvasNightMode(canvas);
                float cx = getWidth() * 0.5f;
                float cy = getHeight() * 0.5f;
                float outerR = dpF(getContext(), 13f);
                float innerR = selected ? dpF(getContext(), 10.2f) : dpF(getContext(), 11.2f);

                if (selected) {
                    ringPaint.setColor(color);
                    canvas.drawCircle(cx, cy, outerR, ringPaint);
                    fillPaint.setColor(ringBg);
                    canvas.drawCircle(cx, cy, outerR - dpF(getContext(), 1.2f), fillPaint);
                }

                fillPaint.setColor(color);
                canvas.drawCircle(cx, cy, innerR, fillPaint);

                if (selected) {
                    float s = innerR * 0.48f;
                    checkPath.reset();
                    checkPath.moveTo(cx - s * 0.72f, cy + s * 0.04f);
                    checkPath.lineTo(cx - s * 0.14f, cy + s * 0.62f);
                    checkPath.lineTo(cx + s * 0.76f, cy - s * 0.48f);
                    canvas.drawPath(checkPath, checkPaint);
                }
            }
        }
    }

    // ==================== COUI 17 CAPSULE SWITCH ====================

    /** Authentic ColorOS 17 capsule toggle switch (50dp x 28dp) using Oplus Soft Capsule geometry. */
    public static final class CouiSwitch extends View {
        public interface OnCheckedChangeListener {
            void onCheckedChanged(CouiSwitch sw, boolean isChecked);
        }

        private boolean checked;
        private float animProgress;
        private boolean pressed;
        private ValueAnimator animator;
        private OnCheckedChangeListener listener;

        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path trackPath = new Path();

        private final int wPx;
        private final int hPx;

        public CouiSwitch(Context ctx) {
            super(ctx);
            this.wPx = dp(ctx, 50);
            this.hPx = dp(ctx, 28);
            thumbPaint.setColor(Color.WHITE);
            shadowPaint.setColor(0x24000000);
            setClickable(true);
            setFocusable(true);
            RgbLogoEffect.disableVivoNightMode(this);
        }

        public boolean isChecked() {
            return checked;
        }

        public void setChecked(boolean value) {
            setChecked(value, true);
        }

        public void setChecked(boolean value, boolean notify) {
            boolean changed = (this.checked != value);
            this.checked = value;
            animateTo(value ? 1f : 0f);
            if (changed && notify && listener != null) {
                listener.onCheckedChanged(this, value);
            }
        }

        public void setCheckedSilent(boolean value) {
            this.checked = value;
            this.animProgress = value ? 1f : 0f;
            if (animator != null) animator.cancel();
            invalidate();
        }

        public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
            this.listener = l;
        }

        private void animateTo(float target) {
            if (animator != null) animator.cancel();
            animator = ValueAnimator.ofFloat(animProgress, target);
            animator.setDuration(220L);
            animator.setInterpolator(new DecelerateInterpolator(2.0f));
            animator.addUpdateListener(a -> {
                animProgress = Math.max(0f, Math.min(1f, (Float) a.getAnimatedValue()));
                invalidate();
            });
            animator.start();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(wPx, hPx);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pressed = true;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    pressed = false;
                    setChecked(!checked, true);
                    playSoundEffect(android.view.SoundEffectConstants.CLICK);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    pressed = false;
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            Palette p = palette();
            float w = getWidth();
            float h = getHeight();
            if (w <= 0f || h <= 0f) return;

            int inactiveTrack = p.light ? 0x26000000 : 0x33FFFFFF;
            trackPaint.setColor(blendArgb(inactiveTrack, p.primary, animProgress));
            CouiSquircle.buildPath(trackPath, 0f, 0f, w, h, h * 0.5f, CouiSquircle.WEIGHT_CAPSULE);
            canvas.drawPath(trackPath, trackPaint);

            float pad = h * 0.115f;
            float thumbR = (h - pad * 2f) * 0.5f;
            float cx = pad + thumbR + (w - 2f * (pad + thumbR)) * animProgress;
            float cy = h * 0.5f;

            // Subtle ColorOS thumb press stretch
            float stretch = pressed ? dpF(getContext(), 2.2f) : 0f;
            RectF thumbRect = new RectF(cx - thumbR - stretch * 0.5f, cy - thumbR,
                    cx + thumbR + stretch * 0.5f, cy + thumbR);
            RectF shadowRect = new RectF(thumbRect.left, thumbRect.top + dpF(getContext(), 1f),
                    thumbRect.right, thumbRect.bottom + dpF(getContext(), 1f));
            canvas.drawRoundRect(shadowRect, thumbR, thumbR, shadowPaint);
            canvas.drawRoundRect(thumbRect, thumbR, thumbR, thumbPaint);
        }
    }

    // ==================== COUI 17 CAPSULE SLIDER ====================

    /** Authentic ColorOS 17 thick pill slider with Oplus Soft Capsule clipping and live drag response. */
    public static final class CouiSlider extends View {
        public interface OnValueChangeListener {
            void onValueChanged(int value, boolean fromUser);
        }

        private int min = 0;
        private int max = 100;
        private int value = 50;
        private int accentColor = 0;
        private boolean dragging;
        private OnValueChangeListener listener;

        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final int viewH;

        public CouiSlider(Context ctx) {
            super(ctx);
            this.viewH = dp(ctx, 34);
            glossPaint.setColor(0xD8FFFFFF);
            RgbLogoEffect.disableVivoNightMode(this);
        }

        public void setAccentColor(int color) {
            this.accentColor = color;
            invalidate();
        }

        public void setRange(int min, int max) {
            this.min = min;
            this.max = Math.max(min + 1, max);
            this.value = Math.max(this.min, Math.min(this.max, this.value));
            invalidate();
        }

        public void setValue(int val) {
            int clamped = Math.max(min, Math.min(max, val));
            if (this.value != clamped) {
                this.value = clamped;
                invalidate();
            }
        }

        public int getValue() {
            return value;
        }

        public void setOnValueChangeListener(OnValueChangeListener l) {
            this.listener = l;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            setMeasuredDimension(w, viewH);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragging = true;
                    ViewParent parent = getParent();
                    if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
                    updateFromX(event.getX());
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragging) updateFromX(event.getX());
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    ViewParent p = getParent();
                    if (p != null) p.requestDisallowInterceptTouchEvent(false);
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(event);
        }

        private void updateFromX(float x) {
            float w = Math.max(1f, getWidth());
            float frac = Math.max(0f, Math.min(1f, x / w));
            int next = min + Math.round(frac * (max - min));
            if (next != value) {
                value = next;
                invalidate();
                if (listener != null) {
                    listener.onValueChanged(value, true);
                }
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            Palette p = palette();
            int accent = (accentColor != 0) ? accentColor : p.primary;

            float w = getWidth();
            float h = getHeight();
            if (w <= 0f || h <= 0f) return;

            float barH = dpF(getContext(), dragging ? 17f : 13.5f);
            float top = (h - barH) * 0.5f;
            float bottom = top + barH;
            float r = barH * 0.5f;

            CouiSquircle.buildPath(clipPath, 0f, top, w, bottom, r, CouiSquircle.WEIGHT_CAPSULE);
            canvas.save();
            canvas.clipPath(clipPath);

            trackPaint.setColor(p.light ? 0x18000000 : 0x26FFFFFF);
            canvas.drawRect(0f, top, w, bottom, trackPaint);

            float frac = (float) (value - min) / Math.max(1, max - min);
            float fillW = Math.max(barH, w * frac);
            fillPaint.setColor(accent);
            canvas.drawRoundRect(0f, top, fillW, bottom, r, r, fillPaint);

            // Subtle white COUI handle indicator pill inside right edge of active fill
            float indW = dpF(getContext(), 2.8f);
            float indH = barH * 0.44f;
            float indCx = Math.max(r, fillW - r * 0.85f);
            float cy = h * 0.5f;
            canvas.drawRoundRect(indCx - indW * 0.5f, cy - indH * 0.5f,
                    indCx + indW * 0.5f, cy + indH * 0.5f, indW * 0.5f, indW * 0.5f, glossPaint);

            canvas.restore();
        }
    }

    // ==================== COUI 17 CAPSULE PROGRESS BAR (FOR IN-APP UPDATER) ====================

    public static final class CouiProgressBar extends View {
        private int progress = 0; // 0..100
        private boolean indeterminate = false;
        private float shimmerPhase = 0f;
        private ValueAnimator shimmerAnim;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();

        public CouiProgressBar(Context ctx) {
            super(ctx);
            RgbLogoEffect.disableVivoNightMode(this);
        }

        public void setIndeterminate(boolean indet) {
            this.indeterminate = indet;
            if (indet) {
                if (shimmerAnim == null) {
                    shimmerAnim = ValueAnimator.ofFloat(0f, 1f);
                    shimmerAnim.setDuration(1100L);
                    shimmerAnim.setRepeatCount(ValueAnimator.INFINITE);
                    shimmerAnim.addUpdateListener(a -> {
                        shimmerPhase = (Float) a.getAnimatedValue();
                        invalidate();
                    });
                }
                if (!shimmerAnim.isStarted()) shimmerAnim.start();
            } else if (shimmerAnim != null) {
                shimmerAnim.cancel();
            }
            invalidate();
        }

        public void setProgress(int pct) {
            if (indeterminate) setIndeterminate(false);
            this.progress = Math.max(0, Math.min(100, pct));
            invalidate();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (shimmerAnim != null) shimmerAnim.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            setMeasuredDimension(w, dp(getContext(), 9));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            Palette p = palette();
            float w = getWidth();
            float h = getHeight();
            if (w <= 0f || h <= 0f) return;

            CouiSquircle.buildPath(clipPath, 0f, 0f, w, h, h * 0.5f, CouiSquircle.WEIGHT_CAPSULE);
            canvas.save();
            canvas.clipPath(clipPath);

            trackPaint.setColor(p.container);
            canvas.drawRect(0f, 0f, w, h, trackPaint);

            fillPaint.setColor(p.primary);
            if (indeterminate) {
                float segW = w * 0.36f;
                float start = (w + segW) * shimmerPhase - segW;
                canvas.drawRoundRect(start, 0f, start + segW, h, h * 0.5f, h * 0.5f, fillPaint);
            } else if (progress > 0) {
                float fillW = Math.max(h, w * (progress / 100f));
                canvas.drawRoundRect(0f, 0f, fillW, h, h * 0.5f, h * 0.5f, fillPaint);
            }
            canvas.restore();
        }
    }

    // ==================== COUI 17 G2 SQUIRCLE ICON BADGE ====================

    /** Authentic ColorOS 17 rounded-squircle icon container (weight 2.5) with crisp vector glyphs. */
    public static final class CouiIconBadge extends View {
        private final int iconType;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path squirclePath = new Path();
        private final Path iconPath = new Path();

        public CouiIconBadge(Context ctx, int iconType, int containerColor, int iconColor) {
            super(ctx);
            this.iconType = iconType;
            RgbLogoEffect.disableVivoNightMode(this);

            bgPaint.setColor(containerColor);
            bgPaint.setStyle(Paint.Style.FILL);

            strokePaint.setColor(iconColor);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);

            fillPaint.setColor(iconColor);
            fillPaint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas c) {
            RgbLogoEffect.disableCanvasNightMode(c);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float minDim = Math.min(w, h);

            // True COUI 17 G2 Squircle icon container (radius ~31% of size, weight 2.5)
            CouiSquircle.buildPath(squirclePath, 0f, 0f, w, h, minDim * 0.31f, CouiSquircle.WEIGHT_NORMAL);
            c.drawPath(squirclePath, bgPaint);

            strokePaint.setStrokeWidth(Math.max(1.8f, minDim * 0.068f));

            switch (iconType) {
                case ICON_CHECK: {
                    iconPath.reset();
                    iconPath.moveTo(w * 0.28f, h * 0.52f);
                    iconPath.lineTo(w * 0.44f, h * 0.67f);
                    iconPath.lineTo(w * 0.73f, h * 0.35f);
                    c.drawPath(iconPath, strokePaint);
                    break;
                }
                case ICON_ALERT: {
                    c.drawLine(cx, h * 0.28f, cx, h * 0.56f, strokePaint);
                    c.drawCircle(cx, h * 0.70f, w * 0.048f, fillPaint);
                    break;
                }
                case ICON_MEDIA: {
                    iconPath.reset();
                    iconPath.moveTo(w * 0.39f, h * 0.31f);
                    iconPath.lineTo(w * 0.70f, cy);
                    iconPath.lineTo(w * 0.39f, h * 0.69f);
                    iconPath.close();
                    c.drawPath(iconPath, fillPaint);
                    break;
                }
                case ICON_WALLPAPER: {
                    rect.set(w * 0.24f, h * 0.27f, w * 0.76f, h * 0.73f);
                    c.drawRoundRect(rect, w * 0.09f, w * 0.09f, strokePaint);
                    c.drawCircle(w * 0.38f, h * 0.41f, w * 0.048f, fillPaint);
                    iconPath.reset();
                    iconPath.moveTo(w * 0.29f, h * 0.67f);
                    iconPath.lineTo(w * 0.47f, h * 0.50f);
                    iconPath.lineTo(w * 0.59f, h * 0.60f);
                    iconPath.lineTo(w * 0.71f, h * 0.47f);
                    c.drawPath(iconPath, strokePaint);
                    break;
                }
                case ICON_SPARKLES: {
                    iconPath.reset();
                    iconPath.moveTo(cx, h * 0.22f);
                    iconPath.quadTo(cx, cy, w * 0.78f, cy);
                    iconPath.quadTo(cx, cy, cx, h * 0.78f);
                    iconPath.quadTo(cx, cy, w * 0.22f, cy);
                    iconPath.quadTo(cx, cy, cx, h * 0.22f);
                    iconPath.close();
                    c.drawPath(iconPath, fillPaint);
                    break;
                }
                case ICON_CPU: {
                    rect.set(w * 0.32f, h * 0.32f, w * 0.68f, h * 0.68f);
                    c.drawRoundRect(rect, w * 0.08f, w * 0.08f, strokePaint);
                    float[] pts = {0.43f, 0.57f};
                    for (float pt : pts) {
                        c.drawLine(w * pt, h * 0.21f, w * pt, h * 0.30f, strokePaint);
                        c.drawLine(w * pt, h * 0.70f, w * pt, h * 0.79f, strokePaint);
                        c.drawLine(w * 0.21f, h * pt, w * 0.30f, h * pt, strokePaint);
                        c.drawLine(w * 0.70f, h * pt, w * 0.79f, h * pt, strokePaint);
                    }
                    break;
                }
                case ICON_PERSON: {
                    c.drawCircle(cx, h * 0.38f, w * 0.12f, fillPaint);
                    rect.set(w * 0.27f, h * 0.54f, w * 0.73f, h * 0.86f);
                    c.drawArc(rect, 180f, 180f, true, fillPaint);
                    break;
                }
                case ICON_BOOK: {
                    c.drawLine(w * 0.30f, h * 0.35f, w * 0.70f, h * 0.35f, strokePaint);
                    c.drawLine(w * 0.30f, h * 0.50f, w * 0.70f, h * 0.50f, strokePaint);
                    c.drawLine(w * 0.30f, h * 0.65f, w * 0.56f, h * 0.65f, strokePaint);
                    break;
                }
                case ICON_GLOBE: {
                    c.drawCircle(cx, cy, w * 0.25f, strokePaint);
                    c.drawLine(w * 0.25f, cy, w * 0.75f, cy, strokePaint);
                    rect.set(w * 0.39f, h * 0.25f, w * 0.61f, h * 0.75f);
                    c.drawOval(rect, strokePaint);
                    break;
                }
                case ICON_LAYER_BG: {
                    rect.set(w * 0.27f, h * 0.27f, w * 0.73f, h * 0.73f);
                    c.drawRoundRect(rect, w * 0.14f, w * 0.14f, fillPaint);
                    break;
                }
                case ICON_LAYER_BORDER: {
                    rect.set(w * 0.27f, h * 0.27f, w * 0.73f, h * 0.73f);
                    c.drawRoundRect(rect, w * 0.14f, w * 0.14f, strokePaint);
                    break;
                }
                case ICON_LAYER_TEXT: {
                    c.drawLine(w * 0.30f, h * 0.33f, w * 0.70f, h * 0.33f, strokePaint);
                    c.drawLine(cx, h * 0.33f, cx, h * 0.70f, strokePaint);
                    break;
                }
                case ICON_BATTERY: {
                    rect.set(w * 0.22f, h * 0.34f, w * 0.74f, h * 0.66f);
                    c.drawRoundRect(rect, w * 0.09f, w * 0.09f, strokePaint);
                    rect.set(w * 0.28f, h * 0.40f, w * 0.68f, h * 0.60f);
                    c.drawRoundRect(rect, w * 0.04f, w * 0.04f, fillPaint);
                    rect.set(w * 0.77f, h * 0.44f, w * 0.82f, h * 0.56f);
                    c.drawRoundRect(rect, w * 0.03f, w * 0.03f, fillPaint);
                    break;
                }
                case ICON_UPDATE: {
                    c.drawLine(cx, h * 0.26f, cx, h * 0.60f, strokePaint);
                    iconPath.reset();
                    iconPath.moveTo(w * 0.35f, h * 0.48f);
                    iconPath.lineTo(cx, h * 0.63f);
                    iconPath.lineTo(w * 0.65f, h * 0.48f);
                    c.drawPath(iconPath, strokePaint);
                    c.drawLine(w * 0.30f, h * 0.73f, w * 0.70f, h * 0.73f, strokePaint);
                    break;
                }
                case ICON_THEME: {
                    c.drawCircle(cx, cy, w * 0.17f, strokePaint);
                    for (int i = 0; i < 8; i++) {
                        double ang = i * Math.PI / 4.0;
                        float x1 = cx + (float) (Math.cos(ang) * w * 0.24f);
                        float y1 = cy + (float) (Math.sin(ang) * h * 0.24f);
                        float x2 = cx + (float) (Math.cos(ang) * w * 0.31f);
                        float y2 = cy + (float) (Math.sin(ang) * h * 0.31f);
                        c.drawLine(x1, y1, x2, y2, strokePaint);
                    }
                    break;
                }
                case ICON_REFRESH: {
                    rect.set(w * 0.27f, h * 0.27f, w * 0.73f, h * 0.73f);
                    c.drawArc(rect, -60f, 290f, false, strokePaint);
                    iconPath.reset();
                    iconPath.moveTo(w * 0.57f, h * 0.22f);
                    iconPath.lineTo(w * 0.66f, h * 0.33f);
                    iconPath.lineTo(w * 0.53f, h * 0.37f);
                    c.drawPath(iconPath, strokePaint);
                    break;
                }
                default: {
                    c.drawCircle(cx, cy, w * 0.18f, fillPaint);
                    break;
                }
            }
        }
    }

    // ==================== COUI 17 REAL-TIME GITHUB AUTHOR AVATAR ====================

    public static final class AuthorAvatarView extends View {
        private Bitmap bitmap;
        private BitmapShader shader;
        private boolean liveSynced;
        private final boolean showLiveDot;
        private final String fallbackLetter;

        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix shaderMatrix = new Matrix();

        public AuthorAvatarView(Context ctx, String fallbackLetter, boolean showLiveDot) {
            super(ctx);
            this.fallbackLetter = (fallbackLetter == null || fallbackLetter.isEmpty()) ? "H" : fallbackLetter;
            this.showLiveDot = showLiveDot;
            RgbLogoEffect.disableVivoNightMode(this);

            ringPaint.setStyle(Paint.Style.STROKE);
            bmpPaint.setFilterBitmap(true);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        }

        public void setAvatarBitmap(Bitmap bmp, boolean isLive) {
            this.bitmap = bmp;
            this.liveSynced = isLive;
            if (bmp != null && !bmp.isRecycled()) {
                this.shader = new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                this.bmpPaint.setShader(this.shader);
            } else {
                this.shader = null;
                this.bmpPaint.setShader(null);
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            Palette p = palette();
            float w = getWidth();
            float h = getHeight();
            float size = Math.min(w, h);
            if (size <= 0) return;

            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float ringW = Math.max(dpF(getContext(), 2f), size * 0.052f);
            float outerR = size * 0.5f - ringW * 0.5f;
            float innerR = outerR - ringW * 1.15f;

            ringPaint.setStrokeWidth(ringW);
            ringPaint.setShader(new LinearGradient(
                    0f, 0f, w, h,
                    new int[]{p.primary, p.accentAzure, p.accentMint},
                    null, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, outerR, ringPaint);

            if (bitmap != null && !bitmap.isRecycled() && shader != null) {
                float bw = bitmap.getWidth();
                float bh = bitmap.getHeight();
                float targetD = innerR * 2f;
                float scale = Math.max(targetD / Math.max(1f, bw), targetD / Math.max(1f, bh));
                float dx = cx - (bw * scale) * 0.5f;
                float dy = cy - (bh * scale) * 0.5f;
                shaderMatrix.reset();
                shaderMatrix.setScale(scale, scale);
                shaderMatrix.postTranslate(dx, dy);
                shader.setLocalMatrix(shaderMatrix);
                canvas.drawCircle(cx, cy, innerR, bmpPaint);
            } else {
                bgPaint.setColor(p.primarySoft);
                canvas.drawCircle(cx, cy, innerR, bgPaint);
                textPaint.setColor(p.primaryText);
                textPaint.setTextSize(innerR * 0.92f);
                Paint.FontMetrics fm = textPaint.getFontMetrics();
                float textY = cy - (fm.ascent + fm.descent) * 0.5f;
                canvas.drawText(fallbackLetter, cx, textY, textPaint);
            }

            if (showLiveDot) {
                float dotR = Math.max(dpF(getContext(), 3.6f), size * 0.115f);
                float dotCx = cx + outerR * 0.68f;
                float dotCy = cy + outerR * 0.68f;
                dotBgPaint.setColor(p.card);
                canvas.drawCircle(dotCx, dotCy, dotR + dpF(getContext(), 1.8f), dotBgPaint);
                dotFillPaint.setColor(liveSynced ? p.success : p.textTertiary);
                canvas.drawCircle(dotCx, dotCy, dotR, dotFillPaint);
            }
        }
    }

    private static int blendArgb(int c0, int c1, float t) {
        int a = Math.round(((c0 >>> 24) & 0xFF) + (((c1 >>> 24) & 0xFF) - ((c0 >>> 24) & 0xFF)) * t);
        int r = Math.round(((c0 >>> 16) & 0xFF) + (((c1 >>> 16) & 0xFF) - ((c0 >>> 16) & 0xFF)) * t);
        int g = Math.round(((c0 >>> 8) & 0xFF) + (((c1 >>> 8) & 0xFF) - ((c0 >>> 8) & 0xFF)) * t);
        int b = Math.round((c0 & 0xFF) + ((c1 & 0xFF) - (c0 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
