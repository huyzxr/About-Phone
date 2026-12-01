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
import de.robv.android.xposed.IXposedHookLoadPackage;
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

public class HookEntry implements IXposedHookLoadPackage {
    private static final String DEVICE_INFO_LAYOUT_CLASS = "com.vivo.settings.aboutphone.deviceinfo.VivoDeviceInfoLayout";
    private static final String FRAGMENT_CLASS = "com.vivo.settings.aboutphone.deviceinfo.VivoAboutPhoneFragment";
    private static final String[] ROM_DRAWABLE_NAMES = {"about_phone_origin_os_rom16", "about_phone_origin_os_rom", "about_phone_rom15"};
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String TAG_BG_LAYER = "apv_bg_video_layer";
    private static final String TAG_CARD_OVERLAY = "apv_card_video_overlay";
    private static final String TAG_ROM_IMAGE_MARK = "apv_rom_image_target";
    private final Set<Integer> romDrawableIds = new HashSet();
    private final Set<Drawable> romDrawables = Collections.newSetFromMap(new WeakHashMap());
    private volatile boolean romIdsResolved = false;
    private WeakReference<VideoSurfaceView> activeCardVideo = new WeakReference<>(null);
    private WeakReference<VideoSurfaceView> activeBgVideo = new WeakReference<>(null);
    private WeakReference<View> activeBgLayer = new WeakReference<>(null);

    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (SETTINGS_PKG.equals(lpparam.packageName)) {
            XposedBridge.log("[AboutPhoneVideo] Loaded in com.android.settings");
            hookDrawableLoadingAndViews();
            hookAboutPhoneFragment(lpparam.classLoader);
        }
    }

    public void ensureRomIdsResolved(Resources res) {
        if (this.romIdsResolved || res == null) {
            return;
        }
        this.romIdsResolved = true;
        for (String name : ROM_DRAWABLE_NAMES) {
            try {
                int id = res.getIdentifier(name, "drawable", SETTINGS_PKG);
                if (id != 0) {
                    this.romDrawableIds.add(Integer.valueOf(id));
                    XposedBridge.log("[AboutPhoneVideo] Resolved " + name + " -> 0x" + Integer.toHexString(id));
                }
            } catch (Throwable th) {
            }
        }
    }

    public void trackDrawableIfMatch(Resources res, int id, Object result) {
        if (id == 0 || !(result instanceof Drawable)) {
            return;
        }
        ensureRomIdsResolved(res);
        if (this.romDrawableIds.contains(Integer.valueOf(id))) {
            this.romDrawables.add((Drawable) result);
        }
    }

    private void hookDrawableLoadingAndViews() {
        try {
            XposedBridge.hookAllMethods(Resources.class, "getDrawable", new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.1
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (param.args.length > 0 && (param.args[0] instanceof Integer)) {
                        HookEntry.this.trackDrawableIfMatch((Resources) param.thisObject, ((Integer) param.args[0]).intValue(), param.getResult());
                    }
                }
            });
            XposedBridge.hookAllMethods(Resources.class, "getDrawableForDensity", new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.2
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    if (param.args.length > 0 && (param.args[0] instanceof Integer)) {
                        HookEntry.this.trackDrawableIfMatch((Resources) param.thisObject, ((Integer) param.args[0]).intValue(), param.getResult());
                    }
                }
            });
            Class<?> resImpl = XposedHelpers.findClassIfExists("android.content.res.ResourcesImpl", (ClassLoader) null);
            if (resImpl != null) {
                XposedBridge.hookAllMethods(resImpl, "loadDrawable", new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.3
                    protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                        if (param.args.length >= 3 && (param.args[0] instanceof Resources) && (param.args[2] instanceof Integer)) {
                            HookEntry.this.trackDrawableIfMatch((Resources) param.args[0], ((Integer) param.args[2]).intValue(), param.getResult());
                        }
                    }
                });
            }
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] Resources hook warning: " + t.getMessage());
        }
        try {
            XposedHelpers.findAndHookMethod(ImageView.class, "setImageResource", new Object[]{Integer.TYPE, new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.4
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    ImageView iv = (ImageView) param.thisObject;
                    int resId = ((Integer) param.args[0]).intValue();
                    if (iv.getContext() != null) {
                        HookEntry.this.ensureRomIdsResolved(iv.getContext().getResources());
                    }
                    if (resId != 0 && HookEntry.this.romDrawableIds.contains(Integer.valueOf(resId))) {
                        iv.setTag(HookEntry.TAG_ROM_IMAGE_MARK);
                    }
                }
            }});
            XposedHelpers.findAndHookMethod(ImageView.class, "setImageDrawable", new Object[]{Drawable.class, new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.5
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    ImageView iv = (ImageView) param.thisObject;
                    Drawable d = (Drawable) param.args[0];
                    if (d != null && HookEntry.this.romDrawables.contains(d)) {
                        iv.setTag(HookEntry.TAG_ROM_IMAGE_MARK);
                    }
                }
            }});
            XposedHelpers.findAndHookMethod(View.class, "setBackground", new Object[]{Drawable.class, new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.6
                protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                    View v = (View) param.thisObject;
                    Drawable d = (Drawable) param.args[0];
                    if (d != null && HookEntry.this.romDrawables.contains(d)) {
                        v.setTag(HookEntry.TAG_ROM_IMAGE_MARK);
                    }
                }
            }});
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
        XposedBridge.hookAllMethods(fragClass, "onViewCreated", new AnonymousClass7());
        XposedBridge.hookAllMethods(fragClass, "onResume", new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.8
            protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
                VideoSurfaceView card = (VideoSurfaceView) HookEntry.this.activeCardVideo.get();
                if (card != null) {
                    card.resumePlayback();
                }
                VideoSurfaceView bg = (VideoSurfaceView) HookEntry.this.activeBgVideo.get();
                if (bg != null) {
                    bg.resumePlayback();
                }
            }
        });
        XposedBridge.hookAllMethods(fragClass, "onPause", new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.9
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                VideoSurfaceView card = (VideoSurfaceView) HookEntry.this.activeCardVideo.get();
                if (card != null) {
                    card.pausePlayback();
                }
                VideoSurfaceView bg = (VideoSurfaceView) HookEntry.this.activeBgVideo.get();
                if (bg != null) {
                    bg.pausePlayback();
                }
            }
        });
        XposedBridge.hookAllMethods(fragClass, "onDestroyView", new XC_MethodHook() { // from class: com.vivo.aboutphonevideo.HookEntry.10
            protected void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
                HookEntry.this.cleanupBackgroundLayer();
                VideoSurfaceView card = (VideoSurfaceView) HookEntry.this.activeCardVideo.get();
                if (card != null) {
                    card.releasePlayer();
                    HookEntry.this.activeCardVideo = new WeakReference(null);
                }
            }
        });
    }

    class AnonymousClass7 extends XC_MethodHook {
        AnonymousClass7() {
        }

        protected void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
            if (param.args.length == 0 || !(param.args[0] instanceof View)) {
                return;
            }
            final View rootView = (View) param.args[0];
            final Object fragment = param.thisObject;
            rootView.post(new Runnable() { // from class: com.vivo.aboutphonevideo.HookEntry$7$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$afterHookedMethod$0(fragment, rootView);
                }
            });
            rootView.postDelayed(new Runnable() { // from class: com.vivo.aboutphonevideo.HookEntry$7$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$afterHookedMethod$1(fragment, rootView);
                }
            }, 250L);
            rootView.postDelayed(new Runnable() { // from class: com.vivo.aboutphonevideo.HookEntry$7$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$afterHookedMethod$2(fragment, rootView);
                }
            }, 700L);
            rootView.postDelayed(new Runnable() { // from class: com.vivo.aboutphonevideo.HookEntry$7$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$afterHookedMethod$3(fragment, rootView);
                }
            }, 1400L);
            rootView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() { // from class: com.vivo.aboutphonevideo.HookEntry.7.1
                @Override // android.view.ViewTreeObserver.OnGlobalLayoutListener
                public void onGlobalLayout() {
                    View searchRoot = HookEntry.this.getSearchRoot(fragment, rootView);
                    if (searchRoot.findViewWithTag(HookEntry.TAG_CARD_OVERLAY) != null) {
                        rootView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    } else {
                        HookEntry.this.applyAllHooks(fragment, rootView);
                    }
                }
            });
        }

        public /* synthetic */ void lambda$afterHookedMethod$0(Object fragment, View rootView) {
            HookEntry.this.applyAllHooks(fragment, rootView);
        }

        public /* synthetic */ void lambda$afterHookedMethod$1(Object fragment, View rootView) {
            HookEntry.this.applyAllHooks(fragment, rootView);
        }

        public /* synthetic */ void lambda$afterHookedMethod$2(Object fragment, View rootView) {
            HookEntry.this.applyAllHooks(fragment, rootView);
        }

        public /* synthetic */ void lambda$afterHookedMethod$3(Object fragment, View rootView) {
            HookEntry.this.applyAllHooks(fragment, rootView);
        }
    }

    public View getSearchRoot(Object fragment, View fragmentRoot) {
        View content;
        try {
            Activity activity = (Activity) XposedHelpers.callMethod(fragment, "getActivity", new Object[0]);
            return (activity == null || (content = activity.findViewById(android.R.id.content)) == null) ? fragmentRoot : content;
        } catch (Throwable th) {
        }
    }

    private Bundle loadConfig(Context context) {
        try {
            return context.getContentResolver().call(MediaBridgeProvider.URI_CONFIG, MediaBridgeProvider.METHOD_GET_CONFIG, (String) null, (Bundle) null);
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] Failed to read config via provider: " + t.getMessage());
            return null;
        }
    }

    public void applyAllHooks(Object fragment, View fragmentRoot) {
        View searchRoot;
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
            activity = (Activity) XposedHelpers.callMethod(fragment, "getActivity", new Object[0]);
        } catch (Throwable th) {
        }
        if (cfg.getBoolean(ConfigStore.KEY_BG_ENABLED, false) && cfg.getBoolean("bg_has_video", false)) {
            attachBackgroundVideo(activity, fragmentRoot, cfg);
        }
        if (cfg.getBoolean(ConfigStore.KEY_CARD_ENABLED, false) && cfg.getBoolean("card_has_video", false)) {
            if (activity != null && activity.findViewById(android.R.id.content) != null) {
                searchRoot = activity.findViewById(android.R.id.content);
            } else {
                searchRoot = fragmentRoot;
            }
            attachCardVideo(searchRoot, cfg);
        }
    }

    private void attachCardVideo(View searchRoot, Bundle cfg) {
        View target;
        if (searchRoot.findViewWithTag(TAG_CARD_OVERLAY) != null || (target = findRomCardView(searchRoot)) == null || !(target.getParent() instanceof ViewGroup)) {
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
        wrapper.setOutlineProvider(new ViewOutlineProvider() { // from class: com.vivo.aboutphonevideo.HookEntry.11
            @Override // android.view.ViewOutlineProvider
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerPx);
            }
        });
        VideoSurfaceView videoView = new VideoSurfaceView(ctx, MediaBridgeProvider.URI_CARD_VIDEO, cfg.getBoolean(ConfigStore.KEY_CARD_MUTED, true), cfg.getInt(ConfigStore.KEY_CARD_VOLUME, 60));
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
                int i = mlp.leftMargin;
                int i2 = mlp.topMargin;
                int i3 = mlp.rightMargin;
                int cornerPx2 = mlp.bottomMargin;
                wrapperLp.setMargins(i, i2, i3, cornerPx2);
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
        target.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { // from class: com.vivo.aboutphonevideo.HookEntry$$ExternalSyntheticLambda0
            @Override // android.view.View.OnLayoutChangeListener
            public final void onLayoutChange(View view, int i4, int i5, int i6, int i7, int i8, int i9, int i10, int i11) {
                HookEntry.lambda$attachCardVideo$0(wrapper, view, i4, i5, i6, i7, i8, i9, i10, i11);
            }
        });
        this.activeCardVideo = new WeakReference<>(videoView);
        XposedBridge.log("[AboutPhoneVideo] Attached card video overlay on " + target.getClass().getSimpleName() + " (" + targetW + "x" + targetH + ")");
    }

    static /* synthetic */ void lambda$attachCardVideo$0(FrameLayout wrapper, View v, int left, int top, int right, int bottom, int oldL, int oldT, int oldR, int oldB) {
        ViewGroup.LayoutParams wlp;
        int nw = right - left;
        int nh = bottom - top;
        if (nw > 0 && nh > 0) {
            if ((wrapper.getWidth() != nw || wrapper.getHeight() != nh) && (wlp = wrapper.getLayoutParams()) != null) {
                wlp.width = nw;
                wlp.height = nh;
                wrapper.setLayoutParams(wlp);
            }
        }
    }

    private View findRomCardView(View root) {
        int area;
        List<View> allViews = new ArrayList<>();
        collectAllViews(root, allViews);
        for (View v : allViews) {
            if (TAG_ROM_IMAGE_MARK.equals(v.getTag())) {
                return v;
            }
        }
        for (View v2 : allViews) {
            if (v2.getId() != -1) {
                String name = v2.getResources().getResourceEntryName(v2.getId()).toLowerCase();
                if (name.contains("rom") || name.contains("origin") || name.contains("banner") || name.contains("os_img") || name.contains("os_logo") || name.contains("about_phone_img")) {
                    if (v2.getWidth() > 200 && v2.getHeight() > 100) {
                        return v2;
                    }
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
                if (v3.getVisibility() == 0) {
                    int w = v3.getWidth();
                    int h = v3.getHeight();
                    if (w >= screenW * 0.5f && h >= dpToPx(root.getContext(), 100) && h <= dpToPx(root.getContext(), 360) && w > h) {
                        v3.getLocationOnScreen(loc);
                        if (loc[1] >= 0 && loc[1] < screenH * 0.55f && (area = w * h) > bestArea) {
                            bestArea = area;
                            best = v3;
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
        if (decor instanceof ViewGroup) {
            ViewGroup decorGroup = (ViewGroup) decor;
            if (decorGroup.findViewWithTag(TAG_BG_LAYER) != null) {
                int cardAlphaPercent = Math.max(20, Math.min(100, cfg.getInt(ConfigStore.KEY_BG_CARD_ALPHA, 75)));
                makeContainersTransparent(decorGroup, cardAlphaPercent / 100.0f);
                return;
            }
            window.addFlags(Integer.MIN_VALUE);
            window.setStatusBarColor(0);
            window.setNavigationBarColor(0);
            window.setBackgroundDrawable(new ColorDrawable(0));
            FrameLayout bgLayer = new FrameLayout(activity);
            bgLayer.setTag(TAG_BG_LAYER);
            VideoSurfaceView bgVideo = new VideoSurfaceView(activity, MediaBridgeProvider.URI_BG_VIDEO, cfg.getBoolean(ConfigStore.KEY_BG_MUTED, true), cfg.getInt(ConfigStore.KEY_BG_VOLUME, 40));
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
                bg.mutate().setAlpha((int) (255.0f * cardAlpha));
                return;
            }
            return;
        }
        if (view.getId() != -1) {
            try {
                String idName = view.getResources().getResourceEntryName(view.getId()).toLowerCase();
                if (idName.contains("statusbar") || idName.contains("navigationbar") || idName.contains("action_bar") || idName.contains("toolbar") || idName.contains("app_bar") || idName.contains("appbar") || idName.contains("collapsing") || idName.contains("title_bar") || idName.contains("header")) {
                    view.setBackgroundColor(0);
                }
            } catch (Throwable th) {
            }
        }
        if (view instanceof ViewGroup) {
            if ((lower.contains("recyclerview") || lower.contains("scrollview") || lower.contains("coordinator") || lower.contains("appbar") || lower.contains("collapsing") || lower.contains("framelayout") || lower.contains("linearlayout") || lower.contains("toolbar") || lower.contains("actionbar") || lower.contains("fitwindows")) && (view.getBackground() instanceof ColorDrawable)) {
                view.setBackgroundColor(0);
            }
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                makeContainersTransparent(vg.getChildAt(i), cardAlpha);
            }
        }
    }

    public void cleanupBackgroundLayer() {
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
    }

    private int dpToPx(Context ctx, int dp) {
        return (int) TypedValue.applyDimension(1, dp, ctx.getResources().getDisplayMetrics());
    }
}
