package com.vivo.aboutphonevideo;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Exact original OriginOS 6 hook implementation (100% preserved from v1.0.0).
 */
public class Os6Hook {
    private static final String DEVICE_INFO_LAYOUT_CLASS = "com.vivo.settings.aboutphone.deviceinfo.VivoDeviceInfoLayout";
    private static final String FRAGMENT_CLASS = "com.vivo.settings.aboutphone.deviceinfo.VivoAboutPhoneFragment";
    private static final String[] ROM_DRAWABLE_NAMES = {
            "about_phone_origin_os_rom16",
            "about_phone_origin_os_rom",
            "about_phone_rom15"
    };
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String TAG_BG_LAYER = "apv_bg_video_layer";
    private static final String TAG_CARD_OVERLAY = "apv_card_video_overlay";
    private static final String TAG_ROM_IMAGE_MARK = "apv_rom_image_target";

    private final Set<Integer> romDrawableIds = new HashSet<>();
    private final Set<Drawable> romDrawables = Collections.newSetFromMap(new WeakHashMap<>());
    private volatile boolean romIdsResolved = false;
    private volatile boolean prewarmed = false;

    private WeakReference<MediaHostView> activeCardVideo = new WeakReference<>(null);
    private WeakReference<MediaHostView> activeBgVideo = new WeakReference<>(null);
    private WeakReference<View> activeBgLayer = new WeakReference<>(null);
    private int bgTransparentPasses = 0;
    private boolean specsApplied = false;

    public void init(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedBridge.log("[AboutPhoneVideo] OriginOS 6 mode active in com.android.settings");
        DeviceSpecsHook.initTextHook();
        try {
            XposedBridge.hookAllMethods(Activity.class, "onCreate", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!prewarmed && param.thisObject instanceof Activity) {
                        prewarmed = true;
                        ConfigCache.prewarmAsync((Activity) param.thisObject, "os6");
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        hookDrawableLoadingAndViews();
        hookAboutPhoneFragment(lpparam.classLoader);
    }

    private void ensureRomIdsResolved(Resources res) {
        if (this.romIdsResolved || res == null) {
            return;
        }
        this.romIdsResolved = true;
        for (String name : ROM_DRAWABLE_NAMES) {
            try {
                int id = res.getIdentifier(name, "drawable", SETTINGS_PKG);
                if (id != 0) {
                    this.romDrawableIds.add(id);
                    XposedBridge.log("[AboutPhoneVideo] Resolved " + name + " -> 0x" + Integer.toHexString(id));
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private void trackDrawableIfMatch(Resources res, int id, Object result) {
        if (id == 0 || !(result instanceof Drawable)) {
            return;
        }
        ensureRomIdsResolved(res);
        if (this.romDrawableIds.contains(id)) {
            this.romDrawables.add((Drawable) result);
        }
    }

    private void hookDrawableLoadingAndViews() {
        try {
            XposedBridge.hookAllMethods(Resources.class, "getDrawable", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args.length > 0 && (param.args[0] instanceof Integer)) {
                        trackDrawableIfMatch((Resources) param.thisObject, (Integer) param.args[0], param.getResult());
                    }
                }
            });
            XposedBridge.hookAllMethods(Resources.class, "getDrawableForDensity", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args.length > 0 && (param.args[0] instanceof Integer)) {
                        trackDrawableIfMatch((Resources) param.thisObject, (Integer) param.args[0], param.getResult());
                    }
                }
            });
            Class<?> resImpl = XposedHelpers.findClassIfExists("android.content.res.ResourcesImpl", null);
            if (resImpl != null) {
                XposedBridge.hookAllMethods(resImpl, "loadDrawable", new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (param.args.length >= 3 && (param.args[0] instanceof Resources) && (param.args[2] instanceof Integer)) {
                            trackDrawableIfMatch((Resources) param.args[0], (Integer) param.args[2], param.getResult());
                        }
                    }
                });
            }
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] Resources hook warning: " + t.getMessage());
        }

        try {
            XposedHelpers.findAndHookMethod(ImageView.class, "setImageResource", int.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    ImageView iv = (ImageView) param.thisObject;
                    int resId = (Integer) param.args[0];
                    if (iv.getContext() != null) {
                        ensureRomIdsResolved(iv.getContext().getResources());
                        if (!prewarmed) {
                            prewarmed = true;
                            ConfigCache.prewarmAsync(iv.getContext(), "os6");
                        }
                    }
                    if (resId != 0 && romDrawableIds.contains(resId)) {
                        iv.setTag(TAG_ROM_IMAGE_MARK);
                    }
                }
            });
            XposedHelpers.findAndHookMethod(ImageView.class, "setImageDrawable", Drawable.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    ImageView iv = (ImageView) param.thisObject;
                    Drawable d = (Drawable) param.args[0];
                    if (d != null && romDrawables.contains(d)) {
                        iv.setTag(TAG_ROM_IMAGE_MARK);
                    }
                }
            });
            XposedHelpers.findAndHookMethod(View.class, "setBackground", Drawable.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    View v = (View) param.thisObject;
                    Drawable d = (Drawable) param.args[0];
                    if (d != null && romDrawables.contains(d)) {
                        v.setTag(TAG_ROM_IMAGE_MARK);
                    }
                }
            });
        } catch (Throwable t2) {
            XposedBridge.log("[AboutPhoneVideo] View hook warning: " + t2.getMessage());
        }
    }

    private void hookAboutPhoneFragment(ClassLoader classLoader) {
        Class<?> fragClass = XposedHelpers.findClassIfExists(FRAGMENT_CLASS, classLoader);
        if (fragClass == null) {
            XposedBridge.log("[AboutPhoneVideo] VivoAboutPhoneFragment not found");
            return;
        }
        XposedBridge.hookAllMethods(fragClass, "onViewCreated", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (param.args.length == 0 || !(param.args[0] instanceof View)) {
                    return;
                }
                final View rootView = (View) param.args[0];
                final Object fragment = param.thisObject;
                bgTransparentPasses = 0;
                specsApplied = false;

                // Attach background & poster immediately during transition (0ms delay!)
                applyAllHooks(fragment, rootView);
                rootView.post(() -> applyAllHooks(fragment, rootView));
                rootView.postDelayed(() -> {
                    if (activeCardVideo.get() == null || activeBgLayer.get() == null || !specsApplied) {
                        applyAllHooks(fragment, rootView);
                    }
                }, 150L);
                rootView.postDelayed(() -> {
                    if (activeCardVideo.get() == null || activeBgLayer.get() == null || !specsApplied) {
                        applyAllHooks(fragment, rootView);
                    }
                }, 450L);
                rootView.postDelayed(() -> {
                    if (!specsApplied) {
                        applyAllHooks(fragment, rootView);
                    }
                }, 900L);

                rootView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                    private int tries = 0;

                    @Override
                    public void onGlobalLayout() {
                        tries++;
                        View searchRoot = getSearchRoot(fragment, rootView);
                        if ((searchRoot.findViewWithTag(TAG_CARD_OVERLAY) != null && specsApplied) || tries >= 10) {
                            rootView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                            return;
                        }
                        applyAllHooks(fragment, rootView);
                    }
                });
            }
        });
        XposedBridge.hookAllMethods(fragClass, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                RgbLogoEffect.resumeAll();
                MediaHostView card = activeCardVideo.get();
                if (card != null) {
                    card.resumePlayback();
                }
                MediaHostView bg = activeBgVideo.get();
                if (bg != null) {
                    bg.resumePlayback();
                }
            }
        });
        XposedBridge.hookAllMethods(fragClass, "onPause", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                RgbLogoEffect.pauseAll();
                MediaHostView card = activeCardVideo.get();
                if (card != null) {
                    card.pausePlayback();
                }
                MediaHostView bg = activeBgVideo.get();
                if (bg != null) {
                    bg.pausePlayback();
                }
            }
        });
        XposedBridge.hookAllMethods(fragClass, "onDestroyView", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                RgbLogoEffect.stopAll();
                ConfigCache.invalidate();
                cleanupBackgroundLayer();
                MediaHostView card = activeCardVideo.get();
                if (card != null) {
                    card.releasePlayer();
                    activeCardVideo = new WeakReference<>(null);
                }
            }
        });
    }

    private View getSearchRoot(Object fragment, View fragmentRoot) {
        try {
            Activity activity = (Activity) XposedHelpers.callMethod(fragment, "getActivity");
            if (activity != null) {
                View content = activity.findViewById(android.R.id.content);
                if (content != null) {
                    return content;
                }
            }
        } catch (Throwable ignored) {
        }
        return fragmentRoot;
    }

    private Bundle loadConfig(Context context) {
        return ConfigCache.getFast(context, "os6");
    }

    private void applyAllHooks(Object fragment, View fragmentRoot) {
        Context context = fragmentRoot.getContext();
        if (context == null) {
            return;
        }
        ensureRomIdsResolved(context.getResources());
        Bundle cfg = loadConfig(context);
        if (cfg == null) {
            return;
        }
        Activity activity = null;
        try {
            activity = (Activity) XposedHelpers.callMethod(fragment, "getActivity");
        } catch (Throwable ignored) {
        }
        View searchRoot = (activity != null && activity.findViewById(android.R.id.content) != null)
                ? activity.findViewById(android.R.id.content)
                : fragmentRoot;
        if (cfg.getBoolean(ConfigStore.KEY_BG_ENABLED, false) && cfg.getBoolean("bg_has_video", false)) {
            attachBackgroundVideo(activity, fragmentRoot, cfg);
        }
        if (cfg.getBoolean(ConfigStore.KEY_CARD_ENABLED, false) && cfg.getBoolean("card_has_video", false)) {
            attachCardVideo(searchRoot, cfg);
        }
        boolean specsOk = !ConfigStore.hasAnyCustomSpec(cfg)
                || DeviceSpecsHook.applySpecs(searchRoot, cfg);
        boolean logoOk = !ConfigStore.hasCustomLogo(cfg)
                || DeviceSpecsHook.applyDeviceLogo(searchRoot, cfg);
        if (specsOk && logoOk) {
            specsApplied = true;
        }
    }

    private void attachCardVideo(View searchRoot, Bundle cfg) {
        if (searchRoot.findViewWithTag(TAG_CARD_OVERLAY) != null) {
            return;
        }
        View target = findRomCardView(searchRoot);
        if (target == null || !(target.getParent() instanceof ViewGroup)) {
            return;
        }
        int targetW = target.getWidth();
        int targetH = target.getHeight();
        if (targetW <= 0 || targetH <= 0) {
            return;
        }
        ViewGroup parent = (ViewGroup) target.getParent();
        Context ctx = target.getContext();
        final int cornerPx = dpToPx(ctx, cfg.getInt(ConfigStore.KEY_CARD_CORNER_DP, 18));

        final FrameLayout wrapper = new FrameLayout(ctx);
        wrapper.setTag(TAG_CARD_OVERLAY);
        wrapper.setClipToOutline(true);
        wrapper.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerPx);
            }
        });
        MediaHostView videoView = new MediaHostView(ctx, true, cfg);
        wrapper.addView(videoView, new FrameLayout.LayoutParams(-1, -1));

        int index = parent.indexOfChild(target);
        ViewGroup.LayoutParams origLp = target.getLayoutParams();
        if (origLp == null) {
            origLp = new ViewGroup.LayoutParams(targetW, targetH);
        } else {
            if (origLp.width == -2) {
                origLp.width = targetW;
            }
            if (origLp.height == -2) {
                origLp.height = targetH;
            }
        }
        target.setAlpha(0.0f);

        if (parent instanceof FrameLayout) {
            FrameLayout.LayoutParams wrapperLp = new FrameLayout.LayoutParams(targetW, targetH);
            if (origLp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) origLp;
                wrapperLp.setMargins(mlp.leftMargin, mlp.topMargin, mlp.rightMargin, mlp.bottomMargin);
            }
            if (origLp instanceof FrameLayout.LayoutParams) {
                wrapperLp.gravity = ((FrameLayout.LayoutParams) origLp).gravity;
            }
            parent.addView(wrapper, index + 1, wrapperLp);
        } else {
            parent.removeViewAt(index);
            FrameLayout slot = new FrameLayout(ctx);
            slot.setId(target.getId());
            target.setId(-1);
            slot.addView(target, new FrameLayout.LayoutParams(-1, -1));
            slot.addView(wrapper, new FrameLayout.LayoutParams(-1, -1));
            parent.addView(slot, index, origLp);
        }

        target.addOnLayoutChangeListener((v, left, top, right, bottom, oldL, oldT, oldR, oldB) -> {
            int nw = right - left;
            int nh = bottom - top;
            if (nw > 0 && nh > 0 && (wrapper.getWidth() != nw || wrapper.getHeight() != nh)) {
                ViewGroup.LayoutParams wlp = wrapper.getLayoutParams();
                if (wlp != null) {
                    wlp.width = nw;
                    wlp.height = nh;
                    wrapper.setLayoutParams(wlp);
                }
            }
        });
        this.activeCardVideo = new WeakReference<>(videoView);
        XposedBridge.log("[AboutPhoneVideo] Attached card video overlay on "
                + target.getClass().getSimpleName() + " (" + targetW + "x" + targetH + ")");
    }

    private View findRomCardView(View root) {
        List<View> allViews = new ArrayList<>();
        collectAllViews(root, allViews);
        for (View v : allViews) {
            if (TAG_ROM_IMAGE_MARK.equals(v.getTag())) {
                return v;
            }
        }
        for (View v2 : allViews) {
            if (v2.getId() != -1) {
                try {
                    String name = v2.getResources().getResourceEntryName(v2.getId()).toLowerCase();
                    if (name.contains("rom") || name.contains("origin") || name.contains("banner")
                            || name.contains("os_img") || name.contains("os_logo") || name.contains("about_phone_img")) {
                        if (v2.getWidth() > 200 && v2.getHeight() > 100) {
                            return v2;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        int screenW = root.getResources().getDisplayMetrics().widthPixels;
        int screenH = root.getResources().getDisplayMetrics().heightPixels;
        int[] loc = new int[2];
        View best = null;
        int bestArea = 0;
        for (View v3 : allViews) {
            if (!(v3 instanceof ViewGroup) || ((ViewGroup) v3).getChildCount() <= 0) {
                if (v3.getVisibility() == View.VISIBLE) {
                    int w = v3.getWidth();
                    int h = v3.getHeight();
                    if (w >= screenW * 0.5f && h >= dpToPx(root.getContext(), 100)
                            && h <= dpToPx(root.getContext(), 360) && w > h) {
                        v3.getLocationOnScreen(loc);
                        if (loc[1] >= 0 && loc[1] < screenH * 0.55f) {
                            int area = w * h;
                            if (area > bestArea) {
                                bestArea = area;
                                best = v3;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    private void collectAllViews(View v, List<View> out) {
        if (TAG_BG_LAYER.equals(v.getTag()) || TAG_CARD_OVERLAY.equals(v.getTag())) {
            return;
        }
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                collectAllViews(vg.getChildAt(i), out);
            }
        }
    }

    private void attachBackgroundVideo(Activity activity, View fragmentRoot, Bundle cfg) {
        Window window;
        if (activity == null || (window = activity.getWindow()) == null) {
            return;
        }
        View decor = window.getDecorView();
        if (!(decor instanceof ViewGroup)) {
            return;
        }
        ViewGroup decorGroup = (ViewGroup) decor;
        if (decorGroup.findViewWithTag(TAG_BG_LAYER) != null) {
            if (bgTransparentPasses < 2) {
                bgTransparentPasses++;
                int cardAlphaPercent = Math.max(20, Math.min(100, cfg.getInt(ConfigStore.KEY_BG_CARD_ALPHA, 75)));
                makeContainersTransparent(decorGroup, cardAlphaPercent / 100.0f);
            }
            return;
        }
        window.addFlags(Integer.MIN_VALUE);
        window.setStatusBarColor(0);
        window.setNavigationBarColor(0);
        window.setBackgroundDrawable(new ColorDrawable(Color.parseColor("#0B0F18")));
        FrameLayout bgLayer = new FrameLayout(activity);
        bgLayer.setTag(TAG_BG_LAYER);
        MediaHostView bgVideo = new MediaHostView(activity, false, cfg);
        bgLayer.addView(bgVideo, new FrameLayout.LayoutParams(-1, -1));
        int dimPercent = Math.max(0, Math.min(85, cfg.getInt(ConfigStore.KEY_BG_DIM_ALPHA, 35)));
        View scrim = new View(activity);
        scrim.setBackgroundColor(Color.argb((int) (dimPercent * 2.55f), 0, 0, 0));
        bgLayer.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        decorGroup.addView(bgLayer, 0, new FrameLayout.LayoutParams(-1, -1));
        int cardAlphaPercent2 = Math.max(20, Math.min(100, cfg.getInt(ConfigStore.KEY_BG_CARD_ALPHA, 75)));
        makeContainersTransparent(decorGroup, cardAlphaPercent2 / 100.0f);
        this.activeBgVideo = new WeakReference<>(bgVideo);
        this.activeBgLayer = new WeakReference<>(bgLayer);
        XposedBridge.log("[AboutPhoneVideo] Attached full-screen About Phone background video");
    }

    private void clearBgIfNeeded(View view) {
        Drawable bg = view.getBackground();
        if (bg == null) {
            return;
        }
        if ((bg instanceof ColorDrawable) && ((ColorDrawable) bg).getColor() == 0) {
            return;
        }
        view.setBackgroundColor(0);
    }

    private void makeContainersTransparent(View view, float cardAlpha) {
        if (view == null || TAG_CARD_OVERLAY.equals(view.getTag()) || TAG_BG_LAYER.equals(view.getTag())) {
            return;
        }
        String cls = view.getClass().getName();
        String lower = cls.toLowerCase();
        if (cls.equals(DEVICE_INFO_LAYOUT_CLASS)) {
            Drawable bg = view.getBackground();
            if (bg != null) {
                int targetAlpha = (int) (255.0f * cardAlpha);
                if (bg.getAlpha() != targetAlpha) {
                    bg.mutate().setAlpha(targetAlpha);
                }
            }
            return;
        }
        if (view.getId() != -1) {
            try {
                String idName = view.getResources().getResourceEntryName(view.getId()).toLowerCase();
                if (idName.contains("statusbar") || idName.contains("navigationbar")
                        || idName.contains("action_bar") || idName.contains("toolbar")
                        || idName.contains("app_bar") || idName.contains("appbar")
                        || idName.contains("collapsing") || idName.contains("title_bar")
                        || idName.contains("header")) {
                    clearBgIfNeeded(view);
                }
            } catch (Throwable ignored) {
            }
        }
        if (view instanceof ViewGroup) {
            Drawable bg = view.getBackground();
            if ((lower.contains("recyclerview") || lower.contains("scrollview")
                    || lower.contains("coordinator") || lower.contains("appbar")
                    || lower.contains("collapsing") || lower.contains("framelayout")
                    || lower.contains("linearlayout") || lower.contains("toolbar")
                    || lower.contains("actionbar") || lower.contains("fitwindows"))
                    && (bg instanceof ColorDrawable) && ((ColorDrawable) bg).getColor() != 0) {
                view.setBackgroundColor(0);
            }
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                makeContainersTransparent(vg.getChildAt(i), cardAlpha);
            }
        }
    }

    private void cleanupBackgroundLayer() {
        MediaHostView bg = this.activeBgVideo.get();
        if (bg != null) {
            bg.releasePlayer();
            this.activeBgVideo = new WeakReference<>(null);
        }
        View layer = this.activeBgLayer.get();
        if (layer != null && (layer.getParent() instanceof ViewGroup)) {
            ((ViewGroup) layer.getParent()).removeView(layer);
            this.activeBgLayer = new WeakReference<>(null);
        }
    }

    private int dpToPx(Context ctx, int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }
}
