package com.vivo.aboutphonevideo;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

/**
 * Custom full-screen background color, animated RGB gradient, and seamless grouped
 * Liquid / Frosted Glass card blur engine for Vivo Account (com.bbk.account / com.vivo.account).
 */
public final class VivoAccountPageHook {
    private static final String TAG_BBK_BG_LAYER = "apv_bbk_account_bg_layer";
    private static final int TAG_LAYOUT_WATCHED = 0x5A705340;
    private static final int TAG_FROSTED_CARD = 0x5A705341;
    private static final int TAG_LOCKED_GLASS_BG = 0x5A705342;
    private static final int TAG_LOCKED_CLEAR_BG = 0x5A705343;
    private static final int TAG_HIERARCHY_WATCHED = 0x5A705344;
    private static final int TAG_ORIG_CARD_BG = 0x5A705345;
    private static final int TAG_BBK_NAME_RGB = 0x5A705346;

    public static final int POS_SINGLE = 0;
    public static final int POS_TOP = 1;
    public static final int POS_MIDDLE = 2;
    public static final int POS_BOTTOM = 3;

    private static volatile WeakReference<Activity> activeActivityRef = new WeakReference<>(null);
    private static volatile WeakReference<BbkPageBgDrawable> activeBgRef = new WeakReference<>(null);
    private static volatile int activeCardAlphaPct = 55;
    private static volatile int activeCardBlurPct = 65;
    private static volatile boolean activeCardBlurEnabled = true;
    private static volatile boolean activeCardBorderEnabled = false;
    private static volatile int activeCardBorderStyle = 0;
    private static volatile int activeCardBorderSpeed = 5;
    private static volatile int activeCardBorderGlow = 80;
    private static volatile boolean activeEnabled = false;
    private static final SharedBorderClock activeBorderClock = new SharedBorderClock();

    public static final int STYLE_RAINBOW = 0;
    public static final int STYLE_CYBER = 1;
    public static final int STYLE_FIRE = 2;
    public static final int STYLE_AURORA = 3;

    private static final int[] PALETTE_RAINBOW = {
            0xFFFF2A6D, 0xFFFF8C00, 0xFFFFD60A, 0xFF00F5A0, 0xFF00D9F5, 0xFF5C6BFF, 0xFFD946EF, 0xFFFF2A6D
    };
    private static final int[] PALETTE_CYBER = {
            0xFF00F5FF, 0xFF3B82F6, 0xFF8B5CF6, 0xFFEC4899, 0xFF06B6D4, 0xFF00F5FF
    };
    private static final int[] PALETTE_FIRE = {
            0xFFFF2442, 0xFFFF6B00, 0xFFFFC300, 0xFFFF3D7F, 0xFFFF2442
    };
    private static final int[] PALETTE_AURORA = {
            0xFF00F5A0, 0xFF00D9F5, 0xFF6366F1, 0xFFA855F7, 0xFF14B8A6, 0xFF00F5A0
    };
    private static final int[] PALETTE_WHITE_BORDER = {
            0xFF64748B, 0xFFFFFFFF, 0xFFBAE6FD, 0xFFFFFFFF, 0xFF94A3B8, 0xFF64748B
    };

    private static Method methodSetBgBlurRadius;
    private static boolean blurMethodChecked = false;

    private VivoAccountPageHook() {}

    public static void init(ClassLoader classLoader) {
        XposedBridge.log("[AboutPhoneVideo-BBK] Vivo Account Page hook active (com.bbk.account)");
        hookBackgroundLock();
        try {
            XposedBridge.hookAllMethods(Activity.class, "onCreate", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.thisObject instanceof Activity) {
                        ConfigCache.prewarmAsync((Activity) param.thisObject, "bbk");
                    }
                }
            });

            XposedBridge.hookAllMethods(Activity.class, "onResume", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof Activity)) return;
                    final Activity act = (Activity) param.thisObject;
                    if (shouldSkipActivity(act)) return;

                    applyNow(act, false);

                    ConfigCache.getInstantAndRefreshAsync(act, "bbk", () -> {
                        if (!act.isFinishing() && !act.isDestroyed()) {
                            act.runOnUiThread(() -> applyNow(act, true));
                        }
                    });

                    View decor = getDecorViewSafe(act);
                    if (decor != null) {
                        attachLayoutWatcher(act, decor);
                        decor.post(() -> applyNow(act, true));
                        decor.postDelayed(() -> applyNow(act, true), 150L);
                        decor.postDelayed(() -> applyNow(act, true), 450L);
                        decor.postDelayed(() -> applyNow(act, true), 900L);
                    }
                }
            });

            XposedBridge.hookAllMethods(Activity.class, "onWindowFocusChanged", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof Activity)) return;
                    if (param.args.length == 0 || !Boolean.TRUE.equals(param.args[0])) return;
                    final Activity act = (Activity) param.thisObject;
                    if (shouldSkipActivity(act)) return;
                    applyNow(act, true);
                }
            });

            XposedBridge.hookAllMethods(Activity.class, "onPause", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof Activity)) return;
                    View layer = findBgLayer((Activity) param.thisObject);
                    if (layer != null && layer.getBackground() instanceof BbkPageBgDrawable) {
                        ((BbkPageBgDrawable) layer.getBackground()).pause();
                    }
                    activeBorderClock.pause();
                    RgbLogoEffect.pauseAll();
                }
            });

            XposedBridge.hookAllMethods(Activity.class, "onDestroy", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof Activity)) return;
                    cleanupActivity((Activity) param.thisObject);
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo-BBK] Hook warning: " + t.getMessage());
        }
    }

    /**
     * Prevents com.bbk.account async data loaders (vivo Cloud quota, Find My Device status,
     * RecyclerView re-binds, or OriginUI selector refreshes) from overwriting our
     * FrostedGlassCardDrawable back to solid black when Card Blur is enabled!
     */
    private static void hookBackgroundLock() {
        try {
            XposedHelpers.findAndHookMethod(
                    View.class,
                    "setBackgroundDrawable",
                    Drawable.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (!activeEnabled || (!activeCardBlurEnabled && !activeCardBorderEnabled)) return;
                            View v = (View) param.thisObject;
                            Object lockedGlass = v.getTag(TAG_LOCKED_GLASS_BG);
                            if (lockedGlass instanceof FrostedGlassCardDrawable && param.args[0] != lockedGlass) {
                                if (param.args[0] instanceof Drawable && v.getTag(TAG_ORIG_CARD_BG) == null) {
                                    v.setTag(TAG_ORIG_CARD_BG, param.args[0]);
                                }
                                param.args[0] = lockedGlass;
                                return;
                            }
                            if (Boolean.TRUE.equals(v.getTag(TAG_LOCKED_CLEAR_BG))) {
                                Drawable incoming = (Drawable) param.args[0];
                                if (incoming != null && !((incoming instanceof ColorDrawable)
                                        && ((ColorDrawable) incoming).getColor() == Color.TRANSPARENT)) {
                                    param.args[0] = new ColorDrawable(Color.TRANSPARENT);
                                }
                            }
                        }

                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (!activeEnabled || (!activeCardBlurEnabled && !activeCardBorderEnabled)) return;
                            Drawable d = (Drawable) param.args[0];
                            if (d == null || d instanceof FrostedGlassCardDrawable) return;
                            if ((d instanceof ColorDrawable) && ((ColorDrawable) d).getColor() == Color.TRANSPARENT) return;
                            View v = (View) param.thisObject;
                            if (!(v instanceof ViewGroup) || TAG_BBK_BG_LAYER.equals(v.getTag())) return;
                            if (v.getTag(TAG_LOCKED_GLASS_BG) != null || Boolean.TRUE.equals(v.getTag(TAG_LOCKED_CLEAR_BG))) return;

                            BbkPageBgDrawable bg = activeBgRef.get();
                            if (bg == null || v.getContext() == null) return;
                            int screenW = v.getResources().getDisplayMetrics().widthPixels;
                            int screenH = v.getResources().getDisplayMetrics().heightPixels;
                            int w = v.getWidth();
                            int h = v.getHeight();
                            int dp40 = dpToPx(v.getContext(), 40);
                            if (screenW > 0 && w >= screenW * 0.65f && w < screenW * 0.955f
                                    && h >= dp40 && (screenH == 0 || h < screenH * 0.68f)) {
                                if (hasFrostedAncestor(v)) {
                                    v.setTag(TAG_LOCKED_CLEAR_BG, Boolean.TRUE);
                                    clearBgKeepingPadding(v);
                                } else {
                                    int[] stats = {0, 0};
                                    styleFrostedCard(v.getContext(), v, bg,
                                            activeCardBlurEnabled, activeCardAlphaPct, activeCardBlurPct,
                                            activeCardBorderEnabled, activeCardBorderStyle, activeCardBorderGlow,
                                            activeBorderClock, stats);
                                    lockChildrenTransparent(v, screenW);
                                }
                            }
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo-BBK] Background lock hook warning: " + t.getMessage());
        }
    }

    private static boolean hasFrostedAncestor(View v) {
        View cur = (v != null && v.getParent() instanceof View) ? (View) v.getParent() : null;
        int depth = 0;
        while (cur != null && depth < 6) {
            if (Boolean.TRUE.equals(cur.getTag(TAG_FROSTED_CARD))
                    || cur.getTag(TAG_LOCKED_GLASS_BG) instanceof FrostedGlassCardDrawable) {
                return true;
            }
            if (!(cur.getParent() instanceof View)) break;
            cur = (View) cur.getParent();
            depth++;
        }
        return false;
    }

    private static void lockChildrenTransparent(View parent, int screenW) {
        if (!(parent instanceof ViewGroup)) return;
        ViewGroup vg = (ViewGroup) parent;
        for (int i = 0; i < vg.getChildCount(); i++) {
            View child = vg.getChildAt(i);
            if (child instanceof ViewGroup) {
                Drawable bg = child.getBackground();
                if (bg != null && !(bg instanceof FrostedGlassCardDrawable)) {
                    int w = child.getWidth();
                    if (bg instanceof ColorDrawable || (w > 0 && w >= screenW * 0.65f)) {
                        child.setTag(TAG_LOCKED_CLEAR_BG, Boolean.TRUE);
                        clearBgKeepingPadding(child);
                    }
                }
                lockChildrenTransparent(child, screenW);
            }
        }
    }

    private static void attachLayoutWatcher(final Activity act, final View decor) {
        if (decor.getTag(TAG_LAYOUT_WATCHED) != null) {
            return;
        }
        decor.setTag(TAG_LAYOUT_WATCHED, Boolean.TRUE);
        decor.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            private int count = 0;

            @Override
            public void onGlobalLayout() {
                count++;
                if (act.isFinishing() || act.isDestroyed() || count > 16) {
                    try {
                        decor.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    } catch (Throwable ignored) {
                    }
                    return;
                }
                applyNow(act, true);
            }
        });
    }

    private static boolean shouldSkipActivity(Activity act) {
        if (act == null || act.isFinishing() || act.isDestroyed()) return true;
        String cls = act.getClass().getName().toLowerCase(Locale.ROOT);
        if (cls.contains("scan") || cls.contains("qrcode") || cls.contains("camera")
                || cls.contains("capture") || cls.contains("crop") || cls.contains("webview")
                || cls.contains("browser") || cls.contains("dialog") || cls.contains("translucent")
                || cls.contains("floating") || cls.contains("permission")) {
            return true;
        }
        try {
            Window w = act.getWindow();
            if (w == null || w.isFloating()) return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static View getDecorViewSafe(Activity act) {
        try {
            Window w = act.getWindow();
            return (w != null) ? w.getDecorView() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static View findBgLayer(Activity act) {
        View decor = getDecorViewSafe(act);
        return (decor != null) ? decor.findViewWithTag(TAG_BBK_BG_LAYER) : null;
    }

    private static void applyNow(Activity act, boolean cachedOnly) {
        if (act == null || act.isFinishing() || act.isDestroyed()) return;
        Bundle cfg = cachedOnly
                ? ConfigCache.getCachedOnly()
                : ConfigCache.getFast(act, "bbk");
        if (cfg == null) {
            if (!cachedOnly) return;
            cfg = ConfigCache.getFast(act, "bbk");
            if (cfg == null) return;
        }

        boolean enabled = cfg.getBoolean(ConfigStore.KEY_BBK_BG_ENABLED, false);
        activeEnabled = enabled;
        if (!enabled) {
            cleanupActivity(act);
            return;
        }

        int mode = cfg.getInt(ConfigStore.KEY_BBK_BG_MODE, ConfigStore.BBK_BG_MODE_SOLID);
        int solidColor = cfg.getInt(ConfigStore.KEY_BBK_BG_COLOR, ConfigStore.DEFAULT_BBK_BG_COLOR);
        int rgbStyle = cfg.getInt(ConfigStore.KEY_BBK_BG_RGB_STYLE, STYLE_CYBER);
        int rgbSpeed = cfg.getInt(ConfigStore.KEY_BBK_BG_RGB_SPEED, 4);
        int rgbAlpha = cfg.getInt(ConfigStore.KEY_BBK_BG_RGB_ALPHA, 55);
        boolean cardBlurEnabled = cfg.getBoolean(ConfigStore.KEY_BBK_BG_CARD_BLUR_ENABLED, true);
        int cardAlphaPct = Math.max(15, Math.min(100, cfg.getInt(ConfigStore.KEY_BBK_BG_CARD_ALPHA, 55)));
        int cardBlurPct = Math.max(0, Math.min(100, cfg.getInt(ConfigStore.KEY_BBK_BG_CARD_BLUR, 65)));

        boolean nameRgbEnabled = cfg.getBoolean(ConfigStore.KEY_BBK_NAME_RGB_ENABLED, false);
        int nameRgbStyle = cfg.getInt(ConfigStore.KEY_BBK_NAME_RGB_STYLE, 0);
        int nameRgbSpeed = Math.max(1, Math.min(10, cfg.getInt(ConfigStore.KEY_BBK_NAME_RGB_SPEED, 5)));
        int nameRgbGlow = Math.max(0, Math.min(100, cfg.getInt(ConfigStore.KEY_BBK_NAME_RGB_GLOW, 75)));

        boolean cardBorderEnabled = cfg.getBoolean(ConfigStore.KEY_BBK_CARD_BORDER_ENABLED, false);
        int cardBorderStyle = cfg.getInt(ConfigStore.KEY_BBK_CARD_BORDER_STYLE, 0);
        int cardBorderSpeed = Math.max(1, Math.min(10, cfg.getInt(ConfigStore.KEY_BBK_CARD_BORDER_SPEED, 5)));
        int cardBorderGlow = Math.max(15, Math.min(100, cfg.getInt(ConfigStore.KEY_BBK_CARD_BORDER_GLOW, 80)));

        activeCardBlurEnabled = cardBlurEnabled;
        activeCardAlphaPct = cardAlphaPct;
        activeCardBlurPct = cardBlurPct;
        activeCardBorderEnabled = cardBorderEnabled;
        activeCardBorderStyle = cardBorderStyle;
        activeCardBorderSpeed = cardBorderSpeed;
        activeCardBorderGlow = cardBorderGlow;
        activeActivityRef = new WeakReference<>(act);

        if (cardBorderEnabled) {
            activeBorderClock.updateSpeed(cardBorderSpeed);
            activeBorderClock.resumeOrStart();
        } else {
            activeBorderClock.stop();
        }
        RgbLogoEffect.resumeAll();

        Window window = act.getWindow();
        if (window == null) return;
        View decor = window.getDecorView();
        if (!(decor instanceof ViewGroup)) return;
        ViewGroup decorGroup = (ViewGroup) decor;

        window.addFlags(Integer.MIN_VALUE);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        boolean firstAttach = false;
        View layer = decorGroup.findViewWithTag(TAG_BBK_BG_LAYER);
        BbkPageBgDrawable bgDrawable;
        if (layer != null && layer.getBackground() instanceof BbkPageBgDrawable) {
            bgDrawable = (BbkPageBgDrawable) layer.getBackground();
            bgDrawable.updateConfig(mode, solidColor, rgbStyle, rgbSpeed, rgbAlpha);
        } else {
            firstAttach = true;
            if (layer != null && layer.getParent() instanceof ViewGroup) {
                ((ViewGroup) layer.getParent()).removeView(layer);
            }
            View bgView = new View(act);
            bgView.setTag(TAG_BBK_BG_LAYER);
            RgbLogoEffect.disableVivoNightMode(bgView);
            bgDrawable = new BbkPageBgDrawable(mode, solidColor, rgbStyle, rgbSpeed, rgbAlpha);
            bgView.setBackground(bgDrawable);
            decorGroup.addView(bgView, 0, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }
        bgDrawable.resumeOrStart();
        activeBgRef = new WeakReference<>(bgDrawable);

        int screenW = act.getResources().getDisplayMetrics().widthPixels;
        int screenH = act.getResources().getDisplayMetrics().heightPixels;
        int[] stats = {0, 0};
        makePageTransparent(act, decorGroup, bgDrawable,
                cardBlurEnabled, cardAlphaPct, cardBlurPct,
                cardBorderEnabled, cardBorderStyle, cardBorderGlow, activeBorderClock,
                screenW, screenH, true, false, stats);

        applyAccountNameRgb(act, decorGroup, nameRgbEnabled, nameRgbStyle, nameRgbSpeed, nameRgbGlow, screenW, screenH);

        if (firstAttach) {
            XposedBridge.log("[AboutPhoneVideo-BBK] Attached bg on " + act.getClass().getSimpleName()
                    + " (mode=" + mode + ", blur=" + cardBlurEnabled + ", borderRgb=" + cardBorderEnabled
                    + ", nameRgb=" + nameRgbEnabled + ", cleared=" + stats[0] + ", cards=" + stats[1] + ")");
        }
    }

    private static void cleanupActivity(Activity act) {
        activeBorderClock.stop();
        View layer = findBgLayer(act);
        if (layer != null) {
            if (layer.getBackground() instanceof BbkPageBgDrawable) {
                ((BbkPageBgDrawable) layer.getBackground()).stop();
            }
            if (layer.getParent() instanceof ViewGroup) {
                ((ViewGroup) layer.getParent()).removeView(layer);
            }
        }
        View decor = getDecorViewSafe(act);
        if (decor != null) {
            restoreAllFrostedCards(decor);
            detachAllAccountNameRgb(decor);
        }
    }

    private static void detachAllAccountNameRgb(View view) {
        if (view == null) return;
        if (view instanceof TextView && Boolean.TRUE.equals(view.getTag(TAG_BBK_NAME_RGB))) {
            TextView tv = (TextView) view;
            RgbLogoEffect.detachFromText(tv);
            tv.setTextColor(Color.WHITE);
            tv.setTag(TAG_BBK_NAME_RGB, null);
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                detachAllAccountNameRgb(vg.getChildAt(i));
            }
        }
    }

    private static void applyAccountNameRgb(
            Context ctx, View decor,
            boolean enabled, int style, int speed, int glow,
            int screenW, int screenH) {
        if (!enabled) {
            detachAllAccountNameRgb(decor);
            return;
        }
        TextView[] bestHolder = new TextView[1];
        float[] bestScore = {-1f};
        int[] loc = new int[2];
        int minY = dpToPx(ctx, 54);
        int maxY = (screenH > 0) ? (int) (screenH * 0.50f) : dpToPx(ctx, 420);
        float minSpPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 15.0f, ctx.getResources().getDisplayMetrics());
        scanAccountNameCandidate(decor, screenW, minY, maxY, minSpPx, loc, bestHolder, bestScore);

        TextView target = bestHolder[0];
        if (target != null) {
            RgbLogoEffect.disableVivoNightMode(target);
            target.setTag(TAG_BBK_NAME_RGB, Boolean.TRUE);
            RgbLogoEffect.attachToText(target, null, style, speed, glow);
        }
    }

    private static void scanAccountNameCandidate(
            View view, int screenW, int minY, int maxY, float minSpPx,
            int[] loc, TextView[] bestHolder, float[] bestScore) {
        if (view == null || view.getVisibility() != View.VISIBLE || TAG_BBK_BG_LAYER.equals(view.getTag())) {
            return;
        }
        String cls = view.getClass().getName().toLowerCase(Locale.ROOT);
        if (cls.contains("toolbar") || cls.contains("actionbar") || cls.contains("vblurlinearlayout")) {
            return;
        }
        if (Boolean.TRUE.equals(view.getTag(TAG_FROSTED_CARD))
                || view.getTag(TAG_LOCKED_GLASS_BG) instanceof FrostedGlassCardDrawable) {
            return;
        }
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            CharSequence cs = tv.getText();
            if (cs == null) return;
            String text = cs.toString().trim();
            if (text.isEmpty() || text.length() > 42) return;
            String low = text.toLowerCase(Locale.ROOT);
            if (low.contains("****") || low.equals("tài khoản vivo") || low.equals("vivo account")
                    || low.equals("vivo账号") || low.equals("vivo 账号") || low.equals("account")) {
                return;
            }
            if (text.matches("^[+0-9*\\-\\s()]{5,}$")) {
                return;
            }
            int w = tv.getWidth();
            int h = tv.getHeight();
            if (w <= 0 || h <= 0) return;
            tv.getLocationOnScreen(loc);
            int topY = loc[1];
            if (topY < minY || topY > maxY) return;

            String idName = "";
            if (tv.getId() != View.NO_ID) {
                try {
                    idName = tv.getResources().getResourceEntryName(tv.getId()).toLowerCase(Locale.ROOT);
                } catch (Throwable ignored) {
                }
            }
            if (idName.contains("phone") || idName.contains("mobile") || idName.contains("num")
                    || idName.contains("sub") || idName.contains("summary") || idName.contains("desc")
                    || idName.contains("toolbar") || idName.contains("action_bar")) {
                return;
            }

            float centerX = loc[0] + w * 0.5f;
            boolean isCentered = (screenW > 0) && (Math.abs(centerX - screenW * 0.5f) < screenW * 0.16f);
            boolean idMatches = idName.contains("nick") || idName.contains("user_name")
                    || idName.contains("username") || idName.contains("account_name")
                    || idName.contains("member_name") || idName.contains("tv_name")
                    || idName.contains("profile_name");

            if (!idMatches && (!isCentered || tv.getTextSize() < minSpPx)) {
                return;
            }

            float score = tv.getTextSize() * 4f;
            if (idMatches) score += 1000f;
            if (isCentered) score += 260f;
            if (tv.getTypeface() != null && tv.getTypeface().isBold()) score += 80f;
            if (score > bestScore[0]) {
                bestScore[0] = score;
                bestHolder[0] = tv;
            }
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                scanAccountNameCandidate(vg.getChildAt(i), screenW, minY, maxY, minSpPx, loc, bestHolder, bestScore);
            }
        }
    }

    private static void restoreAllFrostedCards(View view) {
        if (view == null) return;
        if (view.getTag(TAG_LOCKED_GLASS_BG) != null || Boolean.TRUE.equals(view.getTag(TAG_FROSTED_CARD))) {
            restoreSingleFrostedCard(view);
        }
        if (Boolean.TRUE.equals(view.getTag(TAG_LOCKED_CLEAR_BG))) {
            view.setTag(TAG_LOCKED_CLEAR_BG, null);
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                restoreAllFrostedCards(vg.getChildAt(i));
            }
        }
    }

    private static void restoreSingleFrostedCard(View cardView) {
        cardView.setTag(TAG_FROSTED_CARD, null);
        cardView.setTag(TAG_LOCKED_GLASS_BG, null);
        tryNativeViewBlur(cardView, 0);
        Object orig = cardView.getTag(TAG_ORIG_CARD_BG);
        if (orig instanceof Drawable) {
            int pl = cardView.getPaddingLeft();
            int pt = cardView.getPaddingTop();
            int pr = cardView.getPaddingRight();
            int pb = cardView.getPaddingBottom();
            cardView.setBackground((Drawable) orig);
            cardView.setPadding(pl, pt, pr, pb);
        }
    }

    private static boolean clearBgKeepingPadding(View view) {
        Drawable bg = view.getBackground();
        if (bg == null) return false;
        if ((bg instanceof ColorDrawable) && ((ColorDrawable) bg).getColor() == Color.TRANSPARENT) {
            return false;
        }
        int pl = view.getPaddingLeft();
        int pt = view.getPaddingTop();
        int pr = view.getPaddingRight();
        int pb = view.getPaddingBottom();
        view.setBackgroundColor(Color.TRANSPARENT);
        view.setPadding(pl, pt, pr, pb);
        return true;
    }

    private static void tryNativeViewBlur(View view, int blurPercent) {
        if (view == null) return;
        if (!blurMethodChecked) {
            blurMethodChecked = true;
            try {
                methodSetBgBlurRadius = View.class.getMethod("setBackgroundBlurRadius", int.class);
            } catch (Throwable ignored) {
            }
        }
        if (methodSetBgBlurRadius != null) {
            try {
                int radius = Math.round(blurPercent * 0.65f);
                methodSetBgBlurRadius.invoke(view, radius);
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Determines whether a row is POS_TOP, POS_MIDDLE, POS_BOTTOM, or POS_SINGLE inside its
     * visual group by inspecting adjacent sibling spacing (<= 6dp = connected in same group,
     * > 6dp = separate section!). Handles both direct siblings and single-child wrappers.
     */
    static int detectGroupPosition(View cardView) {
        if (cardView == null || cardView.getContext() == null) {
            return POS_SINGLE;
        }
        int minRowH = dpToPx(cardView.getContext(), 34);
        int minRowW = (int) (cardView.getResources().getDisplayMetrics().widthPixels * 0.60f);
        int wrapSlack = dpToPx(cardView.getContext(), 12);

        View target = cardView;
        ViewGroup listParent = null;
        for (int step = 0; step < 3; step++) {
            if (!(target.getParent() instanceof ViewGroup)) {
                return POS_SINGLE;
            }
            ViewGroup p = (ViewGroup) target.getParent();
            int otherRowSibs = 0;
            for (int i = 0; i < p.getChildCount(); i++) {
                View sib = p.getChildAt(i);
                if (sib == target || sib.getVisibility() != View.VISIBLE) continue;
                if (sib.getHeight() >= minRowH && sib.getWidth() >= minRowW) {
                    otherRowSibs++;
                }
            }
            if (otherRowSibs > 0) {
                listParent = p;
                break;
            }
            if (p.getHeight() > target.getHeight() + wrapSlack) {
                listParent = p;
                break;
            }
            target = p;
        }
        if (listParent == null) {
            return POS_SINGLE;
        }
        int tTop = target.getTop();
        int tBot = target.getBottom();
        if (tBot <= tTop) {
            return POS_SINGLE;
        }

        int gapLimit = dpToPx(cardView.getContext(), 8);

        boolean connectedTop = false;
        boolean connectedBottom = false;
        for (int i = 0; i < listParent.getChildCount(); i++) {
            View sib = listParent.getChildAt(i);
            if (sib == target || sib.getVisibility() != View.VISIBLE) continue;
            int sh = sib.getHeight();
            int sw = sib.getWidth();
            if (sh < minRowH || sw < minRowW) continue;

            int sTop = sib.getTop();
            int sBot = sib.getBottom();
            int gapAbove = tTop - sBot;
            if (gapAbove >= -gapLimit && gapAbove <= gapLimit) {
                connectedTop = true;
            }
            int gapBelow = sTop - tBot;
            if (gapBelow >= -gapLimit && gapBelow <= gapLimit) {
                connectedBottom = true;
            }
        }

        if (connectedTop && connectedBottom) return POS_MIDDLE;
        if (!connectedTop && connectedBottom) return POS_TOP;
        if (connectedTop) return POS_BOTTOM;
        return POS_SINGLE;
    }

    private static void styleFrostedCard(
            Context ctx, View cardView, BbkPageBgDrawable bgSource,
            boolean blurEnabled, int cardAlphaPct, int cardBlurPct,
            boolean borderRgbEnabled, int borderRgbStyle, int borderRgbGlow,
            SharedBorderClock borderClock, int[] stats) {
        if (cardView.getClass().getName().toLowerCase(Locale.ROOT).contains("cardview")) {
            try {
                XposedHelpers.callMethod(cardView, "setCardBackgroundColor", Color.TRANSPARENT);
                XposedHelpers.callMethod(cardView, "setCardElevation", 0f);
            } catch (Throwable ignored) {
            }
        }
        cardView.setElevation(0f);
        RgbLogoEffect.disableVivoNightMode(cardView);

        Drawable cur = cardView.getBackground();
        if (cur != null && !(cur instanceof FrostedGlassCardDrawable) && cardView.getTag(TAG_ORIG_CARD_BG) == null) {
            cardView.setTag(TAG_ORIG_CARD_BG, cur);
        }

        FrostedGlassCardDrawable glass;
        if (cur instanceof FrostedGlassCardDrawable) {
            glass = (FrostedGlassCardDrawable) cur;
            glass.updateConfig(bgSource, blurEnabled, cardAlphaPct, cardBlurPct,
                    borderRgbEnabled, borderRgbStyle, borderRgbGlow);
        } else {
            int pl = cardView.getPaddingLeft();
            int pt = cardView.getPaddingTop();
            int pr = cardView.getPaddingRight();
            int pb = cardView.getPaddingBottom();
            Object prevLocked = cardView.getTag(TAG_LOCKED_GLASS_BG);
            if (prevLocked instanceof FrostedGlassCardDrawable) {
                glass = (FrostedGlassCardDrawable) prevLocked;
                glass.updateConfig(bgSource, blurEnabled, cardAlphaPct, cardBlurPct,
                        borderRgbEnabled, borderRgbStyle, borderRgbGlow);
            } else {
                glass = new FrostedGlassCardDrawable(ctx, cardView, bgSource,
                        blurEnabled, cardAlphaPct, cardBlurPct,
                        borderRgbEnabled, borderRgbStyle, borderRgbGlow, 20f);
            }
            cardView.setTag(TAG_LOCKED_GLASS_BG, glass);
            cardView.setBackground(glass);
            cardView.setPadding(pl, pt, pr, pb);
        }
        glass.setHostView(cardView);
        cardView.setTag(TAG_FROSTED_CARD, Boolean.TRUE);
        cardView.setTag(TAG_LOCKED_GLASS_BG, glass);
        if (bgSource != null) {
            bgSource.attachGlassFollower(glass);
        }
        if (borderClock != null) {
            if (borderRgbEnabled) {
                borderClock.attach(glass);
            } else {
                borderClock.detach(glass);
            }
        }
        tryNativeViewBlur(cardView, blurEnabled ? cardBlurPct : 0);
        stats[1]++;
    }

    private static void watchListHierarchy(final ViewGroup listParent) {
        if (listParent == null || listParent.getTag(TAG_HIERARCHY_WATCHED) != null) {
            return;
        }
        listParent.setTag(TAG_HIERARCHY_WATCHED, Boolean.TRUE);
        listParent.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override
            public void onChildViewAdded(View parent, View child) {
                if (!activeEnabled || child == null) return;
                child.post(() -> {
                    Activity act = activeActivityRef.get();
                    if (act != null && !act.isFinishing() && !act.isDestroyed()) {
                        applyNow(act, true);
                    }
                });
            }

            @Override
            public void onChildViewRemoved(View parent, View child) {
            }
        });
    }

    private static void makePageTransparent(
            Context ctx, View view, BbkPageBgDrawable bgSource,
            boolean cardBlurEnabled, int cardAlphaPct, int cardBlurPct,
            boolean cardBorderEnabled, int cardBorderStyle, int cardBorderGlow,
            SharedBorderClock borderClock,
            int screenW, int screenH, boolean isRootDecor, boolean insideFrostedCard, int[] stats) {
        if (view == null || TAG_BBK_BG_LAYER.equals(view.getTag())) {
            return;
        }
        String cls = view.getClass().getName();
        String lower = cls.toLowerCase(Locale.ROOT);
        String idName = null;
        if (view.getId() != View.NO_ID) {
            try {
                idName = view.getResources().getResourceEntryName(view.getId()).toLowerCase(Locale.ROOT);
            } catch (Throwable ignored) {
            }
        }

        int w = view.getWidth();
        int h = view.getHeight();
        int dp6 = dpToPx(ctx, 6);
        int dp40 = dpToPx(ctx, 40);

        if (insideFrostedCard) {
            if (view instanceof ViewGroup) {
                Drawable childBg = view.getBackground();
                if (childBg != null && !(childBg instanceof FrostedGlassCardDrawable)) {
                    if (childBg instanceof ColorDrawable && ((ColorDrawable) childBg).getColor() != Color.TRANSPARENT) {
                        view.setTag(TAG_LOCKED_CLEAR_BG, Boolean.TRUE);
                        if (clearBgKeepingPadding(view)) stats[0]++;
                    } else if (w > 0 && w >= screenW * 0.65f) {
                        String bgCls = childBg.getClass().getName().toLowerCase(Locale.ROOT);
                        if (bgCls.contains("vlistitemselector") || bgCls.contains("card")
                                || bgCls.contains("layer") || bgCls.contains("gradient")
                                || bgCls.contains("statelist") || bgCls.contains("click")
                                || bgCls.contains("ripple")) {
                            view.setTag(TAG_LOCKED_CLEAR_BG, Boolean.TRUE);
                            if (clearBgKeepingPadding(view)) stats[0]++;
                        }
                    }
                }
                ViewGroup vg = (ViewGroup) view;
                for (int i = 0; i < vg.getChildCount(); i++) {
                    makePageTransparent(ctx, vg.getChildAt(i), bgSource,
                            cardBlurEnabled, cardAlphaPct, cardBlurPct,
                            cardBorderEnabled, cardBorderStyle, cardBorderGlow, borderClock,
                            screenW, screenH, false, true, stats);
                }
            }
            return;
        }

        if (lower.contains("vtoolbar")) {
            if (clearBgKeepingPadding(view)) stats[0]++;
            view.setElevation(0f);
            if (Build.VERSION.SDK_INT >= 23) view.setForeground(null);
            try {
                XposedHelpers.callMethod(view, "setUseVToolbarOSBackground", false);
            } catch (Throwable ignored) {
            }
            try {
                XposedHelpers.callMethod(view, "setVToolbarBlureAlpha", 0.0f);
            } catch (Throwable ignored) {
            }
        } else if (lower.contains("vblurlinearlayout")) {
            if (clearBgKeepingPadding(view)) stats[0]++;
            view.setElevation(0f);
            if (Build.VERSION.SDK_INT >= 23) view.setForeground(null);
            try {
                XposedHelpers.callMethod(view, "setBlurAlpha", 0.0f);
            } catch (Throwable ignored) {
            }
        }

        boolean isScrollOrList = lower.contains("scroll") || lower.contains("recycler")
                || lower.contains("listview") || lower.contains("refresh")
                || lower.contains("coordinator") || lower.contains("drawer")
                || lower.contains("appbar") || lower.contains("collapsing")
                || lower.contains("toolbar") || lower.contains("actionbar")
                || lower.contains("fitwindows") || lower.contains("viewpager");

        if (isScrollOrList) {
            try {
                view.setVerticalFadingEdgeEnabled(false);
                view.setFadingEdgeLength(0);
            } catch (Throwable ignored) {
            }
            if (lower.contains("appbar") || lower.contains("toolbar") || lower.contains("collapsing")) {
                view.setElevation(0f);
                try {
                    XposedHelpers.callMethod(view, "setStateListAnimator", (Object) null);
                } catch (Throwable ignored) {
                }
            }
        }

        if (isRootDecor || view.getId() == android.R.id.content
                || (idName != null && (idName.contains("statusbar")
                || idName.contains("navigationbar")
                || idName.contains("action_bar")
                || idName.contains("toolbar")
                || idName.contains("app_bar")
                || idName.contains("appbar")
                || idName.contains("collapsing")
                || idName.contains("title_bar")
                || idName.contains("bbktitle")
                || idName.contains("shadow")
                || idName.contains("mask")
                || idName.equals("v_title_holder")
                || idName.equals("v_title_divider")
                || idName.equals("scrollview")))) {
            if (clearBgKeepingPadding(view)) stats[0]++;
            if (Build.VERSION.SDK_INT >= 23 && !isRootDecor) {
                view.setForeground(null);
            }
        }

        if (view instanceof ViewGroup) {
            Drawable bg = view.getBackground();
            boolean isCardView = lower.contains("cardview");
            boolean isFullWidth = (screenW > 0 && w >= screenW * 0.95f);
            boolean isInsetCard = (screenW > 0 && w >= screenW * 0.65f && w < screenW * 0.955f)
                    && (h >= dp40 && (screenH == 0 || h < screenH * 0.68f));

            boolean isMenuCard = Boolean.TRUE.equals(view.getTag(TAG_FROSTED_CARD))
                    || (isInsetCard && (bg != null || isCardView) && !isScrollOrList)
                    || (isCardView && h >= dp40 && w >= screenW * 0.60f);

            if (isMenuCard) {
                if (cardBlurEnabled || cardBorderEnabled) {
                    styleFrostedCard(ctx, view, bgSource,
                            cardBlurEnabled, cardAlphaPct, cardBlurPct,
                            cardBorderEnabled, cardBorderStyle, cardBorderGlow,
                            borderClock, stats);
                    if (view.getParent() instanceof ViewGroup) {
                        watchListHierarchy((ViewGroup) view.getParent());
                    }
                    ViewGroup vg = (ViewGroup) view;
                    for (int i = 0; i < vg.getChildCount(); i++) {
                        makePageTransparent(ctx, vg.getChildAt(i), bgSource,
                                cardBlurEnabled, cardAlphaPct, cardBlurPct,
                                cardBorderEnabled, cardBorderStyle, cardBorderGlow, borderClock,
                                screenW, screenH, false, true, stats);
                    }
                } else if (Boolean.TRUE.equals(view.getTag(TAG_FROSTED_CARD))
                        || view.getTag(TAG_LOCKED_GLASS_BG) != null) {
                    // Both Blur and RGB Border turned OFF -> restore stock Vivo Account card cleanly!
                    restoreSingleFrostedCard(view);
                }
                return;
            }

            if (isScrollOrList) {
                watchListHierarchy((ViewGroup) view);
            }

            if (isFullWidth || isScrollOrList) {
                if (bg != null && clearBgKeepingPadding(view)) stats[0]++;
                if (Build.VERSION.SDK_INT >= 23 && !isRootDecor && view.getForeground() != null) {
                    view.setForeground(null);
                }
            } else if (bg instanceof ColorDrawable && ((ColorDrawable) bg).getColor() != Color.TRANSPARENT && w == 0) {
                if (clearBgKeepingPadding(view)) stats[0]++;
            }

            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                makePageTransparent(ctx, vg.getChildAt(i), bgSource,
                        cardBlurEnabled, cardAlphaPct, cardBlurPct,
                        cardBorderEnabled, cardBorderStyle, cardBorderGlow, borderClock,
                        screenW, screenH, false, false, stats);
            }
        } else if (view instanceof ImageView) {
            if (screenW > 0 && w >= screenW * 0.90f && h >= dp6) {
                if (clearBgKeepingPadding(view)) stats[0]++;
                if (view.getAlpha() != 0.0f) {
                    view.setAlpha(0.0f);
                    stats[0]++;
                }
            }
        } else if (!(view instanceof TextView) && !(view instanceof SurfaceView) && !(view instanceof TextureView)) {
            if (screenW > 0 && w >= screenW * 0.90f && h >= dp6) {
                if (clearBgKeepingPadding(view)) stats[0]++;
                if (view.getAlpha() != 0.0f) {
                    view.setAlpha(0.0f);
                    stats[0]++;
                }
            }
        }
    }

    private static int dpToPx(Context ctx, int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }

    /**
     * Single shared 60fps clock driving synchronized RGB card borders across all grouped menu cards.
     */
    public static final class SharedBorderClock {
        private final List<WeakReference<FrostedGlassCardDrawable>> followers = new LinkedList<>();
        private ValueAnimator animator;
        private int speed = 5;
        private float animFrac = 0f;

        private static long durationForSpeed(int speed) {
            int s = Math.max(1, Math.min(10, speed));
            return Math.round(6200L - s * 520L);
        }

        public float getAnimFrac() {
            return animFrac;
        }

        public void attach(FrostedGlassCardDrawable card) {
            if (card == null) return;
            Iterator<WeakReference<FrostedGlassCardDrawable>> it = followers.iterator();
            while (it.hasNext()) {
                FrostedGlassCardDrawable existing = it.next().get();
                if (existing == null) {
                    it.remove();
                } else if (existing == card) {
                    card.setBorderAnimFrac(animFrac);
                    return;
                }
            }
            followers.add(new WeakReference<>(card));
            card.setBorderAnimFrac(animFrac);
        }

        public void detach(FrostedGlassCardDrawable card) {
            Iterator<WeakReference<FrostedGlassCardDrawable>> it = followers.iterator();
            while (it.hasNext()) {
                FrostedGlassCardDrawable existing = it.next().get();
                if (existing == null || existing == card) {
                    it.remove();
                }
            }
        }

        public void updateSpeed(int newSpeed) {
            int clamped = Math.max(1, Math.min(10, newSpeed));
            if (this.speed != clamped) {
                this.speed = clamped;
                if (animator != null) {
                    animator.setDuration(durationForSpeed(clamped));
                }
            }
        }

        public void resumeOrStart() {
            if (animator != null) {
                if (animator.isPaused()) {
                    animator.resume();
                } else if (!animator.isStarted()) {
                    animator.start();
                }
                return;
            }
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(durationForSpeed(speed));
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.RESTART);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(va -> {
                animFrac = (Float) va.getAnimatedValue();
                Iterator<WeakReference<FrostedGlassCardDrawable>> it = followers.iterator();
                while (it.hasNext()) {
                    FrostedGlassCardDrawable card = it.next().get();
                    if (card == null) {
                        it.remove();
                    } else {
                        card.setBorderAnimFrac(animFrac);
                    }
                }
            });
            animator.start();
        }

        public void pause() {
            if (animator != null && animator.isRunning()) {
                animator.pause();
            }
        }

        public void stop() {
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
            followers.clear();
        }
    }

    /**
     * Seamless Group-Aware Liquid / Frosted Glass & RGB Border Card Drawable.
     *
     * Auto-detects POS_TOP / POS_MIDDLE / POS_BOTTOM / POS_SINGLE from sibling vertical spacing
     * so stacked rows (Hồ sơ + Bảo mật + Tài sản + Hình đại diện) merge into ONE unbroken
     * glass panel with 20dp outer corners, flush interior joins, optional continuous RGB neon
     * outer border, and subtle 0.5dp hairlines!
     */
    public static final class FrostedGlassCardDrawable extends Drawable {
        private final float cornerPx;
        private final float strokePx;
        private final float rgbStrokePx;
        private final float rgbGlowStrokePx;
        private final float dividerInsetPx;

        private WeakReference<View> hostViewRef;
        private BbkPageBgDrawable bgSource;
        private boolean blurEnabled;
        private int cardAlphaPct;
        private int cardBlurPct;
        private boolean borderRgbEnabled;
        private int borderRgbStyle;
        private int borderRgbGlow;
        private float borderAnimFrac = 0f;
        private int forcedPosition = -1; // -1 = auto-detect from live hostView

        private final RectF cardRect = new RectF();
        private final RectF borderRect = new RectF();
        private final Path clipPath = new Path();
        private final Path borderPath = new Path();
        private final Paint darkGlassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bloomPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint frostHazePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix bloomMatrix = new Matrix();
        private final Matrix borderMatrix = new Matrix();

        private LinearGradient bloomShader;
        private LinearGradient hazeShader;
        private LinearGradient rgbBorderShader;
        private int lastShaderSig = 0;
        private int lastBorderSig = 0;
        private float lastW = -1f;
        private float lastH = -1f;

        public FrostedGlassCardDrawable(
                Context ctx, View hostView, BbkPageBgDrawable bgSource,
                boolean blurEnabled, int cardAlphaPct, int cardBlurPct,
                boolean borderRgbEnabled, int borderRgbStyle, int borderRgbGlow,
                float cornerDp) {
            this.hostViewRef = new WeakReference<>(hostView);
            this.bgSource = bgSource;
            this.blurEnabled = blurEnabled;
            this.cardAlphaPct = cardAlphaPct;
            this.cardBlurPct = cardBlurPct;
            this.borderRgbEnabled = borderRgbEnabled;
            this.borderRgbStyle = borderRgbStyle;
            this.borderRgbGlow = borderRgbGlow;
            this.cornerPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, cornerDp, ctx.getResources().getDisplayMetrics());
            this.strokePx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 0.9f, ctx.getResources().getDisplayMetrics());
            this.rgbStrokePx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 1.65f, ctx.getResources().getDisplayMetrics());
            this.rgbGlowStrokePx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 4.0f, ctx.getResources().getDisplayMetrics());
            this.dividerInsetPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 18f, ctx.getResources().getDisplayMetrics());

            darkGlassPaint.setStyle(Paint.Style.FILL);
            bloomPaint.setStyle(Paint.Style.FILL);
            frostHazePaint.setStyle(Paint.Style.FILL);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(strokePx);
            borderGlowPaint.setStyle(Paint.Style.STROKE);
            borderGlowPaint.setStrokeWidth(rgbGlowStrokePx);
            dividerPaint.setStyle(Paint.Style.STROKE);
            dividerPaint.setStrokeWidth(Math.max(1f, strokePx * 0.6f));
        }

        public void setHostView(View hostView) {
            this.hostViewRef = new WeakReference<>(hostView);
        }

        public void setForcedPosition(int pos) {
            this.forcedPosition = pos;
            invalidateSelf();
        }

        public void setBorderAnimFrac(float frac) {
            this.borderAnimFrac = frac;
            if (borderRgbEnabled) {
                invalidateSelf();
            }
        }

        public void updateConfig(
                BbkPageBgDrawable bgSource,
                boolean blurEnabled, int cardAlphaPct, int cardBlurPct,
                boolean borderRgbEnabled, int borderRgbStyle, int borderRgbGlow) {
            this.bgSource = bgSource;
            this.blurEnabled = blurEnabled;
            this.cardAlphaPct = cardAlphaPct;
            this.cardBlurPct = cardBlurPct;
            this.borderRgbEnabled = borderRgbEnabled;
            this.borderRgbStyle = borderRgbStyle;
            this.borderRgbGlow = borderRgbGlow;
            this.lastShaderSig = 0;
            this.lastBorderSig = 0;
            invalidateSelf();
        }

        private static int[] borderPaletteFor(int style) {
            if (style == 1) return PALETTE_CYBER;
            if (style == 2) return PALETTE_FIRE;
            if (style == 3) return PALETTE_WHITE_BORDER;
            return PALETTE_RAINBOW;
        }

        private float[] radiiForPosition(int pos) {
            float r = cornerPx;
            if (pos == POS_TOP) return new float[]{r, r, r, r, 0f, 0f, 0f, 0f};
            if (pos == POS_MIDDLE) return new float[]{0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f};
            if (pos == POS_BOTTOM) return new float[]{0f, 0f, 0f, 0f, r, r, r, r};
            return new float[]{r, r, r, r, r, r, r, r};
        }

        private void drawOuterBorder(Canvas canvas, Rect b, int pos, float inset, Paint paint) {
            if (pos == POS_SINGLE) {
                borderRect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
                borderPath.reset();
                borderPath.addRoundRect(borderRect, Math.max(0f, cornerPx - inset * 0.5f),
                        Math.max(0f, cornerPx - inset * 0.5f), Path.Direction.CW);
                canvas.drawPath(borderPath, paint);
            } else if (pos == POS_TOP) {
                canvas.save();
                canvas.clipRect(b.left, b.top, b.right, b.bottom);
                borderRect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom + cornerPx);
                borderPath.reset();
                borderPath.addRoundRect(borderRect, Math.max(0f, cornerPx - inset * 0.5f),
                        Math.max(0f, cornerPx - inset * 0.5f), Path.Direction.CW);
                canvas.drawPath(borderPath, paint);
                canvas.restore();
            } else if (pos == POS_BOTTOM) {
                canvas.save();
                canvas.clipRect(b.left, b.top, b.right, b.bottom);
                borderRect.set(b.left + inset, b.top - cornerPx, b.right - inset, b.bottom - inset);
                borderPath.reset();
                borderPath.addRoundRect(borderRect, Math.max(0f, cornerPx - inset * 0.5f),
                        Math.max(0f, cornerPx - inset * 0.5f), Path.Direction.CW);
                canvas.drawPath(borderPath, paint);
                canvas.restore();
            } else {
                canvas.drawLine(b.left + inset, b.top, b.left + inset, b.bottom, paint);
                canvas.drawLine(b.right - inset, b.top, b.right - inset, b.bottom, paint);
            }
        }

        @Override
        public void draw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float w = b.width();
            float h = b.height();
            cardRect.set(b.left, b.top, b.right, b.bottom);

            int pos = (forcedPosition >= 0) ? forcedPosition : detectGroupPosition(hostViewRef.get());
            float[] radii = radiiForPosition(pos);

            clipPath.reset();
            clipPath.addRoundRect(cardRect, radii, Path.Direction.CW);

            View hv = hostViewRef.get();
            float yOff = (hv != null) ? -hv.getTop() : 0f;

            float opacityFrac = Math.max(0.10f, Math.min(1.0f, cardAlphaPct / 100f));
            float blurFrac = blurEnabled ? Math.max(0f, Math.min(1.0f, cardBlurPct / 100f)) : 0f;

            int mode = (bgSource != null) ? bgSource.getMode() : ConfigStore.BBK_BG_MODE_SOLID;
            int solidColor = (bgSource != null) ? bgSource.getSolidColor() : ConfigStore.DEFAULT_BBK_BG_COLOR;
            int rgbStyle = (bgSource != null) ? bgSource.getRgbStyle() : STYLE_CYBER;
            float animFrac = (bgSource != null) ? bgSource.getAnimFrac() : 0f;

            if (blurEnabled) {
                int sig = ((mode * 31 + rgbStyle) * 31 + (solidColor & 0x00FFFFFF)) * 31 + cardBlurPct * 7 + pos;
                if (hazeShader == null || sig != lastShaderSig
                        || Math.abs(w - lastW) > 6f || Math.abs(h - lastH) > 6f) {
                    lastW = w;
                    lastH = h;
                    lastShaderSig = sig;

                    if (mode == ConfigStore.BBK_BG_MODE_RGB) {
                        int[] pal = BbkPageBgDrawable.paletteFor(rgbStyle);
                        float span = Math.max(w, h) * 2.4f;
                        bloomShader = new LinearGradient(0f, 0f, span, span * 0.45f,
                                pal, null, Shader.TileMode.REPEAT);
                    } else {
                        int r = Math.min(255, Color.red(solidColor) + 52);
                        int g = Math.min(255, Color.green(solidColor) + 52);
                        int bl = Math.min(255, Color.blue(solidColor) + 52);
                        int softCol = Color.argb(115, r, g, bl);
                        bloomShader = new LinearGradient(0f, 0f, w, 0f,
                                new int[]{softCol, softCol}, null, Shader.TileMode.CLAMP);
                    }

                    int topAlpha = (pos == POS_SINGLE || pos == POS_TOP)
                            ? Math.round(36f * blurFrac) : Math.round(24f * blurFrac);
                    int botAlpha = (pos == POS_SINGLE || pos == POS_BOTTOM)
                            ? Math.round(20f * blurFrac) : Math.round(24f * blurFrac);
                    hazeShader = new LinearGradient(0f, 0f, 0f, h,
                            new int[]{Color.argb(topAlpha, 255, 255, 255), Color.argb(botAlpha, 232, 242, 255)},
                            null, Shader.TileMode.CLAMP);
                }

                // 1. Translucent smoked dark glass base
                int darkAlpha = Math.round(255f * opacityFrac * (1f - 0.36f * blurFrac));
                darkGlassPaint.setColor(Color.argb(Math.max(16, Math.min(248, darkAlpha)), 18, 21, 28));
                canvas.drawPath(clipPath, darkGlassPaint);

                // 2. Diffused frosted backdrop light bloom
                if (blurFrac > 0.03f && bloomShader != null) {
                    if (mode == ConfigStore.BBK_BG_MODE_RGB) {
                        float span = Math.max(w, h) * 2.4f;
                        bloomMatrix.setTranslate(animFrac * span * 0.65f, animFrac * span * 0.30f + yOff);
                        bloomShader.setLocalMatrix(bloomMatrix);
                    }
                    bloomPaint.setShader(bloomShader);
                    bloomPaint.setAlpha(Math.round(80f * blurFrac));
                    canvas.drawPath(clipPath, bloomPaint);
                }

                // 3. Uniform milky frosted glass diffusion mist
                if (blurFrac > 0.03f && hazeShader != null) {
                    frostHazePaint.setShader(hazeShader);
                    canvas.drawPath(clipPath, frostHazePaint);
                }
            } else {
                // Blur OFF + RGB Border ON -> clean stock OLED dark grouped card base
                darkGlassPaint.setColor(0xFF1A1A1D);
                canvas.drawPath(clipPath, darkGlassPaint);
            }

            // 4. Outer Rim: Animated Seamless RGB Neon Border OR subtle Liquid Glass Rim
            if (borderRgbEnabled) {
                float span = Math.max(w, cornerPx * 10f) * 1.9f;
                int bSig = borderRgbStyle * 31 + Math.round(w);
                if (rgbBorderShader == null || bSig != lastBorderSig) {
                    lastBorderSig = bSig;
                    rgbBorderShader = new LinearGradient(
                            0f, 0f, span, span * 0.65f,
                            borderPaletteFor(borderRgbStyle), null, Shader.TileMode.REPEAT);
                }
                borderMatrix.setTranslate(borderAnimFrac * span, borderAnimFrac * span * 0.65f + yOff);
                rgbBorderShader.setLocalMatrix(borderMatrix);

                float glowFrac = Math.max(0.15f, Math.min(1.0f, borderRgbGlow / 100f));

                // Soft neon inner/outer glow clipped cleanly to card shape
                canvas.save();
                canvas.clipPath(clipPath);
                borderGlowPaint.setShader(rgbBorderShader);
                borderGlowPaint.setAlpha(Math.round(35f + 95f * glowFrac));
                drawOuterBorder(canvas, b, pos, rgbGlowStrokePx * 0.42f, borderGlowPaint);
                canvas.restore();

                // Crisp vivid flowing RGB rim
                borderPaint.setShader(rgbBorderShader);
                borderPaint.setStrokeWidth(rgbStrokePx);
                borderPaint.setAlpha(Math.round(175f + 80f * glowFrac));
                drawOuterBorder(canvas, b, pos, rgbStrokePx * 0.5f, borderPaint);
            } else if (blurFrac > 0.03f) {
                borderPaint.setShader(null);
                borderPaint.setStrokeWidth(strokePx);
                borderPaint.setColor(Color.argb(Math.round(18f + 46f * blurFrac), 255, 255, 255));
                drawOuterBorder(canvas, b, pos, strokePx * 0.5f, borderPaint);
            }

            // 5. Subtle 0.5dp inset hairline divider between connected rows
            if (pos == POS_TOP || pos == POS_MIDDLE) {
                int divAlpha = blurEnabled ? Math.round(16f + 22f * blurFrac) : 26;
                dividerPaint.setColor(Color.argb(divAlpha, 255, 255, 255));
                float y = b.bottom - strokePx * 0.5f;
                canvas.drawLine(b.left + dividerInsetPx, y, b.right - dividerInsetPx, y, dividerPaint);
            }
        }

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(ColorFilter colorFilter) {}

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * Full-screen solid or 60fps animated RGB gradient background drawable.
     * Shared between com.bbk.account runtime hook and MainActivity live preview.
     */
    public static final class BbkPageBgDrawable extends Drawable {
        private int mode;
        private int solidColor;
        private int rgbStyle;
        private int rgbSpeed;
        private int rgbAlpha;

        private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gradPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix matrix = new Matrix();
        private final List<WeakReference<FrostedGlassCardDrawable>> glassFollowers = new LinkedList<>();

        private LinearGradient rgbShader;
        private RadialGradient solidSheenShader;
        private float lastW = -1f;
        private float lastH = -1f;
        private float animFrac = 0f;
        private ValueAnimator animator;

        public BbkPageBgDrawable(int mode, int solidColor, int rgbStyle, int rgbSpeed, int rgbAlpha) {
            this.mode = mode;
            this.solidColor = solidColor;
            this.rgbStyle = rgbStyle;
            this.rgbSpeed = rgbSpeed;
            this.rgbAlpha = rgbAlpha;
            this.basePaint.setStyle(Paint.Style.FILL);
            this.gradPaint.setStyle(Paint.Style.FILL);
            this.sheenPaint.setStyle(Paint.Style.FILL);
        }

        public int getMode() {
            return mode;
        }

        public int getSolidColor() {
            return solidColor;
        }

        public int getRgbStyle() {
            return rgbStyle;
        }

        public float getAnimFrac() {
            return animFrac;
        }

        public void attachGlassFollower(FrostedGlassCardDrawable card) {
            if (card == null) return;
            Iterator<WeakReference<FrostedGlassCardDrawable>> it = glassFollowers.iterator();
            while (it.hasNext()) {
                FrostedGlassCardDrawable existing = it.next().get();
                if (existing == null) {
                    it.remove();
                } else if (existing == card) {
                    return;
                }
            }
            glassFollowers.add(new WeakReference<>(card));
        }

        private void invalidateGlassFollowers() {
            Iterator<WeakReference<FrostedGlassCardDrawable>> it = glassFollowers.iterator();
            while (it.hasNext()) {
                FrostedGlassCardDrawable card = it.next().get();
                if (card == null) {
                    it.remove();
                } else {
                    card.invalidateSelf();
                }
            }
        }

        public void updateConfig(int mode, int solidColor, int rgbStyle, int rgbSpeed, int rgbAlpha) {
            boolean needRebuild = (this.mode != mode || this.rgbStyle != rgbStyle || this.solidColor != solidColor);
            boolean speedChanged = (this.rgbSpeed != rgbSpeed);
            this.mode = mode;
            this.solidColor = solidColor;
            this.rgbStyle = rgbStyle;
            this.rgbSpeed = rgbSpeed;
            this.rgbAlpha = rgbAlpha;

            if (needRebuild) {
                this.rgbShader = null;
                this.solidSheenShader = null;
            }
            if (this.mode == ConfigStore.BBK_BG_MODE_RGB) {
                if (speedChanged && animator != null) {
                    animator.setDuration(durationForSpeed(rgbSpeed));
                }
                resumeOrStart();
            } else {
                stop();
            }
            invalidateSelf();
            invalidateGlassFollowers();
        }

        static int[] paletteFor(int style) {
            if (style == STYLE_RAINBOW) return PALETTE_RAINBOW;
            if (style == STYLE_FIRE) return PALETTE_FIRE;
            if (style == STYLE_AURORA) return PALETTE_AURORA;
            return PALETTE_CYBER;
        }

        private static long durationForSpeed(int speed) {
            int s = Math.max(1, Math.min(10, speed));
            return Math.round(9800L - s * 820L);
        }

        public void resumeOrStart() {
            if (mode != ConfigStore.BBK_BG_MODE_RGB) {
                stop();
                return;
            }
            if (animator != null) {
                if (animator.isPaused()) {
                    animator.resume();
                } else if (!animator.isStarted()) {
                    animator.start();
                }
                return;
            }
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(durationForSpeed(rgbSpeed));
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.RESTART);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(va -> {
                animFrac = (Float) va.getAnimatedValue();
                invalidateSelf();
                invalidateGlassFollowers();
            });
            animator.start();
        }

        public void pause() {
            if (animator != null && animator.isRunning()) {
                animator.pause();
            }
        }

        public void stop() {
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
        }

        @Override
        public void draw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float w = b.width();
            float h = b.height();

            if (mode == ConfigStore.BBK_BG_MODE_SOLID) {
                basePaint.setColor(0xFF000000 | (solidColor & 0x00FFFFFF));
                canvas.drawRect(b, basePaint);

                if (solidSheenShader == null || Math.abs(w - lastW) > 8f || Math.abs(h - lastH) > 8f) {
                    lastW = w;
                    lastH = h;
                    solidSheenShader = new RadialGradient(
                            b.left + w * 0.5f, b.top + h * 0.22f, Math.max(w, h) * 0.65f,
                            new int[]{0x26FFFFFF, 0x00FFFFFF},
                            new float[]{0f, 1f},
                            Shader.TileMode.CLAMP);
                }
                sheenPaint.setShader(solidSheenShader);
                canvas.drawRect(b, sheenPaint);
                return;
            }

            basePaint.setColor(0xFF090B12);
            canvas.drawRect(b, basePaint);

            float span = Math.max(w, h) * 1.45f;
            if (rgbShader == null || Math.abs(w - lastW) > 8f || Math.abs(h - lastH) > 8f) {
                lastW = w;
                lastH = h;
                rgbShader = new LinearGradient(
                        0f, 0f, span, span * 0.75f,
                        paletteFor(rgbStyle), null, Shader.TileMode.REPEAT);
            }
            matrix.setTranslate(animFrac * span, animFrac * span * 0.75f);
            rgbShader.setLocalMatrix(matrix);
            gradPaint.setShader(rgbShader);
            int alpha = Math.max(30, Math.min(255, Math.round(255f * (rgbAlpha / 100f))));
            gradPaint.setAlpha(alpha);
            canvas.drawRect(b, gradPaint);
        }

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(ColorFilter colorFilter) {}

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }
}
