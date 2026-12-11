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
import android.widget.VideoView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Dedicated OriginOS 7 (Android 17 / Settings 17.0 / ROM 17.0) hook implementation.
 *
 * Verified against OriginOS 7 Settings (versionName=17.0):
 *  - Fragment: com.vivo.settings.aboutphone.deviceinfo.VivoAboutPhoneFragment
 *  - Activity: com.vivo.settings.deviceinfo.OriginDeviceSettingsActivity
 *  - Banner layout: layout/vivo_origin_logo_image_layout
 *      vv_origin_ocean_card_view (FrameLayout)
 *        ├── origin_logo_video (VideoView, GONE)
 *        ├── origin_logo_image_bg (ImageView, drawable/about_phone_origin_os_img_bg ambient glow)
 *        └── origin_logo_image_grid_layout (VGridFrameLayout)
 *              └── origin_logo_image (ImageView, drawable/about_phone_origin_os_img 1248x824)
 *  - Top toolbar blur: VToolbar (setUseVToolbarOSBackground / setVToolbarBlureAlpha) + VBlurLinearLayout
 *  - Root layout: RelativeLayout -> VFastScrollView (@id/scrollView) -> LinearLayout
 */
public class Os7Hook {
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String FRAGMENT_CLASS = "com.vivo.settings.aboutphone.deviceinfo.VivoAboutPhoneFragment";
    private static final String ACTIVITY_CLASS = "com.vivo.settings.deviceinfo.OriginDeviceSettingsActivity";
    private static final String DEVICE_INFO_LAYOUT_CLASS = "com.vivo.settings.aboutphone.deviceinfo.VivoDeviceInfoLayout";
    private static final String PREF_VIEW_CLASS = "com.vivo.settings.aboutphone.deviceinfo.VivoAboutPhonePreferenceView";

    private static final String[] ROM_DRAWABLE_NAMES = {
            "about_phone_origin_os_img",
            "about_phone_origin_os_rom17",
            "about_phone_origin_os_rom16",
            "about_phone_origin_os_rom"
    };

    private static final String TAG_BG_LAYER = "apv_os7_bg_video_layer";
    private static final String TAG_CARD_OVERLAY = "apv_os7_card_video_overlay";
    private static final String TAG_ROM_IMAGE_MARK = "apv_os7_rom_image_target";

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
        XposedBridge.log("[AboutPhoneVideo] OriginOS 7 mode active in com.android.settings");
        DeviceSpecsHook.initTextHook();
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
                    XposedBridge.log("[AboutPhoneVideo-OS7] Resolved " + name + " -> 0x" + Integer.toHexString(id));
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
            XposedBridge.log("[AboutPhoneVideo-OS7] Resources hook warning: " + t.getMessage());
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
                            ConfigCache.prewarmAsync(iv.getContext(), "os7");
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
        } catch (Throwable t2) {
            XposedBridge.log("[AboutPhoneVideo-OS7] View hook warning: " + t2.getMessage());
        }
    }

    private void hookAboutPhoneFragment(ClassLoader classLoader) {
        Class<?> actClass = XposedHelpers.findClassIfExists(ACTIVITY_CLASS, classLoader);
        if (actClass != null) {
            XposedBridge.hookAllMethods(actClass, "onCreate", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.thisObject instanceof Context) {
                        prewarmed = true;
                        ConfigCache.prewarmAsync((Context) param.thisObject, "os7");
                    }
                }
            });
            XposedBridge.hookAllMethods(actClass, "onDestroy", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    cleanupAll();
                }
            });
        }

        Class<?> fragClass = XposedHelpers.findClassIfExists(FRAGMENT_CLASS, classLoader);
        if (fragClass == null) {
            XposedBridge.log("[AboutPhoneVideo-OS7] VivoAboutPhoneFragment not found");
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

                // Attach immediately during Activity transition (0ms delay!)
                applyAllHooks(fragment, rootView);
                rootView.post(() -> applyAllHooks(fragment, rootView));
                rootView.postDelayed(() -> {
                    if (activeCardVideo.get() == null || activeBgLayer.get() == null || !specsApplied || bgTransparentPasses < 3) {
                        applyAllHooks(fragment, rootView);
                    }
                }, 150L);
                rootView.postDelayed(() -> {
                    if (activeCardVideo.get() == null || activeBgLayer.get() == null || !specsApplied || bgTransparentPasses < 3) {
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
                        if ((searchRoot.findViewWithTag(TAG_CARD_OVERLAY) != null && specsApplied) || tries >= 12) {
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
                cleanupAll();
            }
        });

        XposedBridge.log("[AboutPhoneVideo-OS7] Hooked OriginOS 7 VivoAboutPhoneFragment successfully");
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
        return ConfigCache.getFast(context, "os7");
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
            suppressOs7AmbientBg(searchRoot);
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

    /**
     * OriginOS 7 renders a large soft ambient glow ImageView (origin_logo_image_bg, 1440x995)
     * behind origin_logo_image (1248x824) and uses its height to calculate topMargin for
     * about_phone_device_info. Setting alpha=0 (instead of GONE) hides the stock glow cleanly
     * while preserving 100% exact stock spacing & layout geometry!
     */
    private void suppressOs7AmbientBg(View searchRoot) {
        Context ctx = searchRoot.getContext();
        if (ctx == null) return;
        Resources res = ctx.getResources();
        try {
            int bgId = res.getIdentifier("origin_logo_image_bg", "id", SETTINGS_PKG);
            if (bgId != 0) {
                View ambientBg = searchRoot.findViewById(bgId);
                if (ambientBg != null && ambientBg.getAlpha() != 0.0f) {
                    ambientBg.setAlpha(0.0f);
                }
            }
            int vidId = res.getIdentifier("origin_logo_video", "id", SETTINGS_PKG);
            if (vidId != 0) {
                View origVid = searchRoot.findViewById(vidId);
                if (origVid != null && origVid.getVisibility() == View.VISIBLE) {
                    if (origVid instanceof VideoView) {
                        try {
                            ((VideoView) origVid).stopPlayback();
                        } catch (Throwable ignored) {
                        }
                    }
                    origVid.setAlpha(0.0f);
                    origVid.setVisibility(View.GONE);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void attachCardVideo(View searchRoot, Bundle cfg) {
        if (searchRoot.findViewWithTag(TAG_CARD_OVERLAY) != null) {
            return;
        }
        View target = findOs7BannerView(searchRoot);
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
        wrapper.addView(videoView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        int index = parent.indexOfChild(target);
        ViewGroup.LayoutParams origLp = target.getLayoutParams();
        if (origLp == null) {
            origLp = new ViewGroup.LayoutParams(targetW, targetH);
        } else {
            if (origLp.width == ViewGroup.LayoutParams.WRAP_CONTENT) {
                origLp.width = targetW;
            }
            if (origLp.height == ViewGroup.LayoutParams.WRAP_CONTENT) {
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
            target.setId(View.NO_ID);
            slot.addView(target, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            slot.addView(wrapper, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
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
        XposedBridge.log("[AboutPhoneVideo-OS7] Attached card media overlay on "
                + target.getClass().getSimpleName() + " (" + targetW + "x" + targetH + ")");
    }

    private View findOs7BannerView(View root) {
        Context ctx = root.getContext();
        // Priority 1: Exact OriginOS 7 banner ImageView ID (origin_logo_image)
        if (ctx != null) {
            try {
                int logoImgId = ctx.getResources().getIdentifier("origin_logo_image", "id", SETTINGS_PKG);
                if (logoImgId != 0) {
                    View exact = root.findViewById(logoImgId);
                    if (exact != null && exact.getVisibility() == View.VISIBLE) {
                        return exact;
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        List<View> allViews = new ArrayList<>();
        collectAllViews(root, allViews);

        // Priority 2: View tagged via drawable loading (about_phone_origin_os_img)
        for (View v : allViews) {
            if (TAG_ROM_IMAGE_MARK.equals(v.getTag()) && !isAmbientBgId(v)) {
                return v;
            }
        }

        // Priority 3: Heuristic ID name (strictly excluding origin_logo_image_bg!)
        for (View v2 : allViews) {
            if (v2.getId() != View.NO_ID && !isAmbientBgId(v2)) {
                try {
                    String name = v2.getResources().getResourceEntryName(v2.getId()).toLowerCase(Locale.ROOT);
                    if (name.contains("origin_logo_image") || name.contains("os_img")
                            || name.contains("about_phone_img") || name.contains("banner")) {
                        if (!(v2 instanceof ViewGroup) && v2.getWidth() > 200 && v2.getHeight() > 100) {
                            return v2;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }

        // Priority 4: Largest visible non-ViewGroup in top half (excluding origin_logo_image_bg)
        int screenW = root.getResources().getDisplayMetrics().widthPixels;
        int screenH = root.getResources().getDisplayMetrics().heightPixels;
        int[] loc = new int[2];
        View best = null;
        int bestArea = 0;
        for (View v3 : allViews) {
            if (isAmbientBgId(v3)) continue;
            if (!(v3 instanceof ViewGroup) && v3.getVisibility() == View.VISIBLE) {
                int w = v3.getWidth();
                int h = v3.getHeight();
                if (w >= screenW * 0.5f && h >= dpToPx(root.getContext(), 100)
                        && h <= dpToPx(root.getContext(), 380) && w > h) {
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
        return best;
    }

    private boolean isAmbientBgId(View v) {
        if (v == null || v.getId() == View.NO_ID) return false;
        try {
            String name = v.getResources().getResourceEntryName(v.getId()).toLowerCase(Locale.ROOT);
            return name.contains("image_bg") || name.equals("origin_logo_image_bg");
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void collectAllViews(View v, List<View> out) {
        if (v == null || TAG_BG_LAYER.equals(v.getTag()) || TAG_CARD_OVERLAY.equals(v.getTag())) {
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
        int cardAlphaPercent = Math.max(20, Math.min(100, cfg.getInt(ConfigStore.KEY_BG_CARD_ALPHA, 75)));
        float cardAlpha = cardAlphaPercent / 100.0f;

        if (decorGroup.findViewWithTag(TAG_BG_LAYER) != null) {
            if (bgTransparentPasses < 3) {
                bgTransparentPasses++;
                makeContainersTransparent(decorGroup, cardAlpha);
            }
            return;
        }

        window.addFlags(Integer.MIN_VALUE);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setBackgroundDrawable(new ColorDrawable(Color.parseColor("#0B0F18")));

        FrameLayout bgLayer = new FrameLayout(activity);
        bgLayer.setTag(TAG_BG_LAYER);

        MediaHostView bgVideo = new MediaHostView(activity, false, cfg);
        bgLayer.addView(bgVideo, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        int dimPercent = Math.max(0, Math.min(85, cfg.getInt(ConfigStore.KEY_BG_DIM_ALPHA, 35)));
        View scrim = new View(activity);
        scrim.setBackgroundColor(Color.argb((int) (dimPercent * 2.55f), 0, 0, 0));
        bgLayer.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        decorGroup.addView(bgLayer, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        makeContainersTransparent(decorGroup, cardAlpha);
        this.activeBgVideo = new WeakReference<>(bgVideo);
        this.activeBgLayer = new WeakReference<>(bgLayer);
        XposedBridge.log("[AboutPhoneVideo-OS7] Attached full-screen About Phone background media");
    }

    private void clearBgKeepingPadding(View view) {
        Drawable bg = view.getBackground();
        if (bg == null) {
            return;
        }
        if ((bg instanceof ColorDrawable) && ((ColorDrawable) bg).getColor() == Color.TRANSPARENT) {
            return;
        }
        int pl = view.getPaddingLeft();
        int pt = view.getPaddingTop();
        int pr = view.getPaddingRight();
        int pb = view.getPaddingBottom();
        view.setBackgroundColor(Color.TRANSPARENT);
        view.setPadding(pl, pt, pr, pb);
    }

    private void applyCardAlphaIfBg(View view, float cardAlpha) {
        Drawable bg = view.getBackground();
        if (bg != null) {
            int targetAlpha = (int) (255.0f * cardAlpha);
            if (bg.getAlpha() != targetAlpha) {
                bg.mutate().setAlpha(targetAlpha);
            }
        }
    }

    private void makeContainersTransparent(View view, float cardAlpha) {
        if (view == null || TAG_CARD_OVERLAY.equals(view.getTag()) || TAG_BG_LAYER.equals(view.getTag())) {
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

        if ("vv_origin_ocean_card_view".equals(idName) || "origin_logo_image_grid_layout".equals(idName)) {
            return;
        }

        if (cls.equals(DEVICE_INFO_LAYOUT_CLASS)) {
            applyCardAlphaIfBg(view, cardAlpha);
            return;
        }
        if (cls.equals(PREF_VIEW_CLASS)) {
            applyCardAlphaIfBg(view, cardAlpha);
            if (view instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) view;
                for (int i = 0; i < vg.getChildCount(); i++) {
                    applyCardAlphaIfBg(vg.getChildAt(i), cardAlpha);
                }
            }
            return;
        }

        if (lower.contains("vtoolbar")) {
            clearBgKeepingPadding(view);
            try {
                XposedHelpers.callMethod(view, "setUseVToolbarOSBackground", false);
            } catch (Throwable ignored) {
            }
            try {
                XposedHelpers.callMethod(view, "setVToolbarBlureAlpha", 0.0f);
            } catch (Throwable ignored) {
            }
        } else if (lower.contains("vblurlinearlayout")) {
            clearBgKeepingPadding(view);
            try {
                XposedHelpers.callMethod(view, "setBlurAlpha", 0.0f);
            } catch (Throwable ignored) {
            }
        }

        if (idName != null && (idName.equals("scrollview")
                || idName.equals("device_setting_main")
                || idName.equals("v_title_holder")
                || idName.equals("v_title_divider")
                || idName.contains("statusbar")
                || idName.contains("navigationbar")
                || idName.contains("action_bar")
                || idName.contains("toolbar")
                || idName.contains("app_bar")
                || idName.contains("appbar")
                || idName.contains("collapsing")
                || idName.contains("title_bar")
                || idName.contains("bbktitle")
                || idName.contains("header"))) {
            clearBgKeepingPadding(view);
        }

        if (view instanceof ViewGroup) {
            Drawable bg = view.getBackground();
            if ((lower.contains("recyclerview") || lower.contains("scrollview")
                    || lower.contains("vfastscrollview") || lower.contains("vgridlinearlayout")
                    || lower.contains("coordinator") || lower.contains("appbar")
                    || lower.contains("collapsing") || lower.contains("framelayout")
                    || lower.contains("linearlayout") || lower.contains("relativelayout")
                    || lower.contains("toolbar") || lower.contains("actionbar")
                    || lower.contains("fitwindows"))
                    && (bg instanceof ColorDrawable) && ((ColorDrawable) bg).getColor() != Color.TRANSPARENT) {
                clearBgKeepingPadding(view);
            }
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                makeContainersTransparent(vg.getChildAt(i), cardAlpha);
            }
        }
    }

    private void cleanupAll() {
        RgbLogoEffect.stopAll();
        ConfigCache.invalidate();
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
        MediaHostView card = this.activeCardVideo.get();
        if (card != null) {
            card.releasePlayer();
            this.activeCardVideo = new WeakReference<>(null);
        }
    }

    private int dpToPx(Context ctx, int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                (float) dp,
                ctx.getResources().getDisplayMetrics());
    }
}
