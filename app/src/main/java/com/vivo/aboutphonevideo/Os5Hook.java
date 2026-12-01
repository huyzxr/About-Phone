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
import android.widget.VideoView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.lang.ref.WeakReference;

/**
 * Verified OriginOS 5 (Android 15 / Settings 15.0) hook implementation.
 */
public class Os5Hook {
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String FRAG_ROM15_CLASS = "com.vivo.settings.deviceinfo.devicetheme.rom14.ThemeDeviceFragmentRom15";
    private static final String FRAG_ROM13_CLASS = "com.vivo.settings.deviceinfo.devicetheme.rom13.ThemeDeviceFragmentRom13";
    private static final String ACTIVITY_CLASS = "com.vivo.settings.deviceinfo.OriginDeviceSettingsActivity";

    private static final String TAG_BG_LAYER = "apv_os5_bg_video_layer";
    private static final String TAG_CARD_OVERLAY = "apv_os5_card_video_overlay";

    private WeakReference<VideoSurfaceView> activeCardVideo = new WeakReference<>(null);
    private WeakReference<VideoSurfaceView> activeBgVideo = new WeakReference<>(null);
    private WeakReference<View> activeBgLayer = new WeakReference<>(null);

    public void init(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedBridge.log("[AboutPhoneVideo] OriginOS 5 mode active in com.android.settings");
        hookOriginOS5AboutPhone(lpparam.classLoader);
    }

    private void hookOriginOS5AboutPhone(ClassLoader classLoader) {
        Class<?> fragRom15 = XposedHelpers.findClassIfExists(FRAG_ROM15_CLASS, classLoader);
        Class<?> fragRom13 = XposedHelpers.findClassIfExists(FRAG_ROM13_CLASS, classLoader);
        Class<?> actClass = XposedHelpers.findClassIfExists(ACTIVITY_CLASS, classLoader);

        if (fragRom15 == null && fragRom13 == null) {
            XposedBridge.log("[AboutPhoneVideo-OS5] ThemeDeviceFragmentRom15/Rom13 not found");
            return;
        }

        Class<?> createTarget = (fragRom15 != null) ? fragRom15 : fragRom13;
        XposedBridge.hookAllMethods(createTarget, "onCreateView", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                Object res = param.getResult();
                if (!(res instanceof View)) {
                    return;
                }
                final View rootView = (View) res;
                final Object fragment = param.thisObject;

                rootView.post(() -> applyAllHooks(fragment, rootView));
                rootView.postDelayed(() -> applyAllHooks(fragment, rootView), 200L);
                rootView.postDelayed(() -> applyAllHooks(fragment, rootView), 600L);
                rootView.postDelayed(() -> applyAllHooks(fragment, rootView), 1200L);

                rootView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                    private int tries = 0;

                    @Override
                    public void onGlobalLayout() {
                        tries++;
                        boolean cardDone = rootView.findViewWithTag(TAG_CARD_OVERLAY) != null;
                        if (cardDone || tries >= 15) {
                            rootView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        }
                        applyAllHooks(fragment, rootView);
                    }
                });
            }
        });

        if (fragRom15 != null) {
            XposedBridge.hookAllMethods(fragRom15, "onResume", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    VideoSurfaceView card = activeCardVideo.get();
                    if (card != null) {
                        card.resumePlayback();
                    }
                    VideoSurfaceView bg = activeBgVideo.get();
                    if (bg != null) {
                        bg.resumePlayback();
                    }
                }
            });

            XposedBridge.hookAllMethods(fragRom15, "onDestroyView", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    cleanupAll();
                }
            });
        }

        if (fragRom13 != null) {
            XposedBridge.hookAllMethods(fragRom13, "onPause", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    VideoSurfaceView card = activeCardVideo.get();
                    if (card != null) {
                        card.pausePlayback();
                    }
                    VideoSurfaceView bg = activeBgVideo.get();
                    if (bg != null) {
                        bg.pausePlayback();
                    }
                }
            });
        }

        if (actClass != null) {
            XposedBridge.hookAllMethods(actClass, "onDestroy", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    cleanupAll();
                }
            });
        }

        XposedBridge.log("[AboutPhoneVideo-OS5] Hooked OriginOS 5 ThemeDeviceFragmentRom15 successfully");
    }

    private Bundle loadConfig(Context context) {
        try {
            return context.getContentResolver().call(
                    MediaBridgeProvider.URI_CONFIG,
                    MediaBridgeProvider.METHOD_GET_CONFIG,
                    "os5",
                    null);
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo-OS5] Failed to read config: " + t.getMessage());
            return null;
        }
    }

    private void applyAllHooks(Object fragment, View fragmentRoot) {
        Context context = fragmentRoot.getContext();
        if (context == null) {
            return;
        }
        Bundle cfg = loadConfig(context);
        if (cfg == null) {
            return;
        }
        Activity activity = null;
        try {
            activity = (Activity) XposedHelpers.callMethod(fragment, "getActivity");
        } catch (Throwable ignored) {
        }

        if (cfg.getBoolean(ConfigStore.KEY_BG_ENABLED, false) && cfg.getBoolean("bg_has_video", false)) {
            attachBackgroundVideo(activity, fragmentRoot, cfg);
        }
        if (cfg.getBoolean(ConfigStore.KEY_CARD_ENABLED, false) && cfg.getBoolean("card_has_video", false)) {
            attachCardVideo(fragmentRoot, cfg);
        }
    }

    private void attachCardVideo(View fragmentRoot, Bundle cfg) {
        if (fragmentRoot.findViewWithTag(TAG_CARD_OVERLAY) != null) {
            return;
        }
        Context ctx = fragmentRoot.getContext();
        Resources res = ctx.getResources();

        int cardViewId = res.getIdentifier("vv_origin_ocean_card_view", "id", SETTINGS_PKG);
        int videoViewId = res.getIdentifier("vv_origin_ocean", "id", SETTINGS_PKG);
        int posterId = res.getIdentifier("vv_origin_ocean_poster", "id", SETTINGS_PKG);

        View cardObj = (cardViewId != 0) ? fragmentRoot.findViewById(cardViewId) : null;
        if (!(cardObj instanceof ViewGroup)) {
            XposedBridge.log("[AboutPhoneVideo-OS5] vv_origin_ocean_card_view not found");
            return;
        }
        ViewGroup cardView = (ViewGroup) cardObj;

        View vvOcean = (videoViewId != 0) ? cardView.findViewById(videoViewId) : null;
        View poster = (posterId != 0) ? cardView.findViewById(posterId) : null;

        int targetW = 0;
        int targetH = 0;
        if (vvOcean != null && vvOcean.getVisibility() == View.VISIBLE) {
            targetW = vvOcean.getWidth();
            targetH = vvOcean.getHeight();
            if ((targetW <= 0 || targetH <= 0) && vvOcean.getLayoutParams() != null) {
                if (vvOcean.getLayoutParams().width > 0) targetW = vvOcean.getLayoutParams().width;
                if (vvOcean.getLayoutParams().height > 0) targetH = vvOcean.getLayoutParams().height;
            }
        }
        if ((targetW <= 0 || targetH <= 0) && poster != null && poster.getVisibility() == View.VISIBLE) {
            targetW = poster.getWidth();
            targetH = poster.getHeight();
        }
        if (targetW <= 0 || targetH <= 0) {
            targetW = cardView.getWidth();
            targetH = cardView.getHeight();
        }
        if (targetW <= 0 || targetH <= 0) {
            return;
        }

        if (vvOcean instanceof VideoView) {
            try {
                ((VideoView) vvOcean).stopPlayback();
            } catch (Throwable ignored) {
            }
        }
        if (vvOcean != null) {
            vvOcean.setVisibility(View.GONE);
        }
        if (poster != null) {
            poster.setVisibility(View.GONE);
        }

        final int cornerPx = dpToPx(ctx, cfg.getInt(ConfigStore.KEY_CARD_CORNER_DP, 18));

        try {
            XposedHelpers.callMethod(cardView, "setRadius", (float) cornerPx);
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.callMethod(cardView, "setCardBackgroundColor", Color.TRANSPARENT);
        } catch (Throwable ignored) {
        }

        FrameLayout wrapper = new FrameLayout(ctx);
        wrapper.setTag(TAG_CARD_OVERLAY);
        wrapper.setClipToOutline(true);
        wrapper.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerPx);
            }
        });

        VideoSurfaceView videoView = new VideoSurfaceView(
                ctx,
                MediaBridgeProvider.URI_CARD_VIDEO,
                cfg.getBoolean(ConfigStore.KEY_CARD_MUTED, true),
                cfg.getInt(ConfigStore.KEY_CARD_VOLUME, 60));
        wrapper.addView(videoView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams wrapLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                targetH);
        cardView.addView(wrapper, wrapLp);

        this.activeCardVideo = new WeakReference<>(videoView);
        XposedBridge.log("[AboutPhoneVideo-OS5] Attached card video into vv_origin_ocean_card_view (" + targetW + "x" + targetH + ")");
    }

    private void attachBackgroundVideo(Activity activity, View fragmentRoot, Bundle cfg) {
        if (activity == null) {
            return;
        }
        Window window = activity.getWindow();
        if (window == null) {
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
            makeContainersTransparent(decorGroup, cardAlpha);
            return;
        }

        window.addFlags(Integer.MIN_VALUE);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        FrameLayout bgLayer = new FrameLayout(activity);
        bgLayer.setTag(TAG_BG_LAYER);

        VideoSurfaceView bgVideo = new VideoSurfaceView(
                activity,
                MediaBridgeProvider.URI_BG_VIDEO,
                cfg.getBoolean(ConfigStore.KEY_BG_MUTED, true),
                cfg.getInt(ConfigStore.KEY_BG_VOLUME, 40));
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
        XposedBridge.log("[AboutPhoneVideo-OS5] Attached full-screen About Phone background video");
    }

    private void clearBackgroundKeepingPadding(View view) {
        int pl = view.getPaddingLeft();
        int pt = view.getPaddingTop();
        int pr = view.getPaddingRight();
        int pb = view.getPaddingBottom();
        view.setBackgroundColor(Color.TRANSPARENT);
        view.setPadding(pl, pt, pr, pb);
    }

    private void makeContainersTransparent(View view, float cardAlpha) {
        if (view == null || TAG_CARD_OVERLAY.equals(view.getTag()) || TAG_BG_LAYER.equals(view.getTag())) {
            return;
        }
        String cls = view.getClass().getName();
        String lower = cls.toLowerCase();
        String idName = null;
        if (view.getId() != View.NO_ID) {
            try {
                idName = view.getResources().getResourceEntryName(view.getId()).toLowerCase();
            } catch (Throwable ignored) {
            }
        }

        if ("vv_origin_ocean_card_view".equals(idName)) {
            return;
        }

        Drawable bg = view.getBackground();
        if (bg != null) {
            String bgCls = bg.getClass().getName().toLowerCase();
            if (bgCls.contains("aboutphonecardbg") || bgCls.contains("vlistitemselector")) {
                bg.mutate().setAlpha((int) (255.0f * cardAlpha));
                return;
            }
        }

        if (idName != null && (idName.equals("device_setting_main")
                || idName.equals("scrollview")
                || idName.equals("origin_background")
                || idName.equals("v_title_holder")
                || idName.equals("v_title_divider")
                || idName.contains("statusbar")
                || idName.contains("navigationbar")
                || idName.contains("action_bar")
                || idName.contains("toolbar")
                || idName.contains("app_bar")
                || idName.contains("title_bar")
                || idName.contains("bbktitle"))) {
            clearBackgroundKeepingPadding(view);
        }

        if (view instanceof ViewGroup) {
            if (lower.contains("vtoolbar") || lower.contains("vfastscrollview") || lower.contains("bbktitle")) {
                clearBackgroundKeepingPadding(view);
            } else if ((lower.contains("scrollview") || lower.contains("framelayout")
                    || lower.contains("linearlayout") || lower.contains("relativelayout")
                    || lower.contains("coordinator") || lower.contains("toolbar")
                    || lower.contains("actionbar") || lower.contains("fitwindows")
                    || lower.contains("recyclerview"))
                    && (view.getBackground() instanceof ColorDrawable)) {
                clearBackgroundKeepingPadding(view);
            }

            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                makeContainersTransparent(vg.getChildAt(i), cardAlpha);
            }
        }
    }

    private void cleanupAll() {
        VideoSurfaceView bg = this.activeBgVideo.get();
        if (bg != null) {
            bg.releasePlayer();
            this.activeBgVideo = new WeakReference<>(null);
        }
        View layer = this.activeBgLayer.get();
        if (layer != null && (layer.getParent() instanceof ViewGroup)) {
            ((ViewGroup) layer.getParent()).removeView(layer);
            this.activeBgLayer = new WeakReference<>(null);
        }
        VideoSurfaceView card = this.activeCardVideo.get();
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
