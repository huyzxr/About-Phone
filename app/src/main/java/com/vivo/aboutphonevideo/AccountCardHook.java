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
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Zero-stutter, flicker-free, scroll-persistent & resume-persistent RGB engine
 * for the Vivo Account header card on Settings homepage (OriginOS 5 & OriginOS 6).
 *
 * Supports 3 completely independent LED layers:
 *   1. Card Background LED (enable, style, speed, intensity)
 *   2. Card Border LED (enable, style, speed, glow)
 *   3. Account Name LED (enable, style, speed, glow)
 */
public final class AccountCardHook {
    private static final int TAG_ORIG_BG = 0x5A705320;
    private static final int TAG_ACC_VIEW_ATTACH = 0x5A705321;
    private static final int TAG_PARENT_WATCHED = 0x5A705322;
    private static final int TAG_ACC_DRAWABLE = 0x5A705323;
    private static final int TAG_LOCKED_RGB_BG = 0x5A705324;

    private static final String BASE_PREF_CLASS = "androidx.preference.Preference";
    private static final String VCARD_UTILS_CLASS = "com.vivo.settings.utils.VCardUtils";

    private AccountCardHook() {}

    public static void init(ClassLoader classLoader) {
        hookBackgroundLock();
        hookAccountSummaryText();
        hookPreferenceBind(classLoader);
        hookVCardUtils(classLoader);
        hookSettingsActivityLifecycle();
    }

    /**
     * Catches async account refreshes (e.g. when pressing Back from Vivo Account / com.bbk.account,
     * BBKAccountPreferenceController asynchronously reloads the account header and calls setText!).
     */
    private static void hookAccountSummaryText() {
        try {
            XposedHelpers.findAndHookMethod(
                    TextView.class,
                    "setText",
                    CharSequence.class,
                    TextView.BufferType.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object arg0 = param.args[0];
                            if (!(arg0 instanceof CharSequence)) return;
                            CharSequence cs = (CharSequence) arg0;
                            int len = cs.length();
                            if (len < 8 || len > 90) return;
                            String s = cs.toString();
                            // Ultra-fast pre-filter: 99.9% of TextViews skip immediately
                            if (s.indexOf('v') < 0 && s.indexOf('V') < 0) return;
                            if (!isAccountSummaryString(s)) return;

                            final TextView tv = (TextView) param.thisObject;
                            View card = findCardContainer(tv);
                            if (card != null) {
                                applyWithInstantCache(card, tv);
                            } else {
                                tv.post(() -> {
                                    View c = findCardContainer(tv);
                                    if (c != null) {
                                        applyWithInstantCache(c, tv);
                                    }
                                });
                            }
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] Account summary setText hook warning: " + t.getMessage());
        }
    }

    /**
     * Prevents OriginOS 6 / Settings from wiping out our RgbCardDrawable when entering
     * Recents / Multitasking, returning from background, or refreshing theme/selectors.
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
                            View v = (View) param.thisObject;
                            Object locked = v.getTag(TAG_LOCKED_RGB_BG);
                            if (locked instanceof RgbCardDrawable && param.args[0] != locked) {
                                // Keep lock if still account card OR summary hasn't been populated yet during async reload;
                                // only release if clearly recycled to a different non-account row (e.g. Wi-Fi, Bluetooth).
                                if (findAccountSummaryText(v) != null || !hasDifferentNonEmptyText(v)) {
                                    param.args[0] = locked;
                                } else {
                                    v.setTag(TAG_LOCKED_RGB_BG, null);
                                }
                            }
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] Background lock hook warning: " + t.getMessage());
        }
    }

    /**
     * Hooks androidx.preference.Preference.onBindViewHolder AFTER binding completes:
     *  - If the bound row IS the Vivo Account card -> applies/restores RGB synchronously (0ms)!
     *  - If the bound row is NOT the Vivo Account card AND was recycled from one -> cleanly detaches!
     * Works regardless of what Vivo named the Account Preference subclass on OriginOS 5 or 6.
     */
    private static void hookPreferenceBind(ClassLoader classLoader) {
        Class<?> basePrefCls = XposedHelpers.findClassIfExists(BASE_PREF_CLASS, classLoader);
        if (basePrefCls == null) return;
        try {
            XposedBridge.hookAllMethods(basePrefCls, "onBindViewHolder", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args.length == 0 || param.args[0] == null) return;
                    View itemView = extractItemView(param.args[0]);
                    if (itemView == null) return;

                    TextView sum = findAccountSummaryText(itemView);
                    if (sum != null) {
                        View card = findCardContainer(sum);
                        applyWithInstantCache(card != null ? card : itemView, sum);
                    } else if (itemView.getBackground() instanceof RgbCardDrawable && hasDifferentNonEmptyText(itemView)) {
                        detachFromCard(itemView);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] Preference bind hook warning: " + t.getMessage());
        }
    }

    private static void hookVCardUtils(ClassLoader classLoader) {
        Class<?> vcardCls = XposedHelpers.findClassIfExists(VCARD_UTILS_CLASS, classLoader);
        if (vcardCls == null) return;
        try {
            XposedBridge.hookAllMethods(vcardCls, "setVListItemSelectorDrawable", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args.length == 0 || !(param.args[0] instanceof View)) return;
                    View v = (View) param.args[0];
                    TextView summary = findAccountSummaryText(v);
                    if (summary != null) {
                        View card = findCardContainer(summary);
                        if (card != null) {
                            applyWithInstantCache(card, summary);
                        } else if (hasRealAvatar(v)) {
                            applyWithInstantCache(v, summary);
                        }
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void hookSettingsActivityLifecycle() {
        try {
            XposedBridge.hookAllMethods(Activity.class, "onCreate", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.thisObject instanceof Activity) {
                        ConfigCache.prewarmAsync((Activity) param.thisObject, "acc");
                    }
                }
            });

            XposedBridge.hookAllMethods(Activity.class, "onResume", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof Activity)) return;
                    Activity act = (Activity) param.thisObject;
                    String cls = act.getClass().getName().toLowerCase(Locale.ROOT);
                    if (cls.contains("aboutphone") || cls.contains("origindevicesettings")) {
                        return;
                    }
                    final View content = act.findViewById(android.R.id.content);
                    if (content == null) return;

                    // 1. Apply IMMEDIATELY (0ms, zero UI-thread IPC!) from RAM cache
                    scanAndApplyAccountCard(content, false);

                    // 2. Refresh config asynchronously off the UI thread so edits apply without stutter
                    ConfigCache.getInstantAndRefreshAsync(act, "acc", () ->
                            content.post(() -> scanAndApplyAccountCard(content, true)));

                    // 3. Deduplicated zero-blink passes in case Settings re-lays out after returning from Recents
                    content.post(() -> scanAndApplyAccountCard(content, true));
                    content.postDelayed(() -> scanAndApplyAccountCard(content, true), 150L);
                    content.postDelayed(() -> scanAndApplyAccountCard(content, true), 450L);
                }
            });

            XposedBridge.hookAllMethods(Activity.class, "onWindowFocusChanged", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof Activity)) return;
                    if (param.args.length == 0 || !Boolean.TRUE.equals(param.args[0])) return;
                    Activity act = (Activity) param.thisObject;
                    String cls = act.getClass().getName().toLowerCase(Locale.ROOT);
                    if (cls.contains("aboutphone") || cls.contains("origindevicesettings")) {
                        return;
                    }
                    final View content = act.findViewById(android.R.id.content);
                    if (content != null) {
                        scanAndApplyAccountCard(content, true);
                        content.postDelayed(() -> scanAndApplyAccountCard(content, true), 120L);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] AccountCard Activity hook warning: " + t.getMessage());
        }
    }

    private static void applyWithInstantCache(View card, TextView knownSummary) {
        Context ctx = card.getContext();
        if (ctx == null) return;
        Bundle cfg = ConfigCache.getInstantAndRefreshAsync(ctx, "acc", () ->
                card.post(() -> {
                    Bundle fresh = ConfigCache.getFast(ctx, "acc");
                    if (fresh != null) {
                        TextView sum = (knownSummary != null && knownSummary.isAttachedToWindow())
                                ? knownSummary
                                : findAccountSummaryText(card);
                        if (sum != null) {
                            applyToAccountCard(card, sum, fresh);
                        }
                    }
                }));
        if (cfg != null) {
            applyToAccountCard(card, knownSummary, cfg);
        }
    }

    private static View extractItemView(Object viewHolder) {
        try {
            Class<?> c = viewHolder.getClass();
            while (c != null && c != Object.class) {
                try {
                    Field f = c.getDeclaredField("itemView");
                    f.setAccessible(true);
                    Object val = f.get(viewHolder);
                    if (val instanceof View) {
                        return (View) val;
                    }
                } catch (NoSuchFieldException ignored) {
                }
                c = c.getSuperclass();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean isAccountSummaryString(String raw) {
        if (raw == null || raw.isEmpty()) return false;
        String lower = raw.toLowerCase(Locale.ROOT);
        return lower.contains("tài khoản vivo")
                || lower.contains("vivo cloud")
                || lower.contains("vivo account")
                || lower.contains("vivo 账号")
                || lower.contains("vivo账号")
                || lower.contains("vivo 帳號")
                || (lower.contains("vivo") && (lower.contains("cloud") || lower.contains("tìm thiết bị") || lower.contains("find")));
    }

    private static boolean hasDifferentNonEmptyText(View root) {
        // If android.R.id.summary or summary_ex exists and is currently empty, account may be reloading async -> don't detach!
        View sumById = root.findViewById(android.R.id.summary);
        if (sumById == null && root.getContext() != null) {
            try {
                int exId = root.getResources().getIdentifier("summary_ex", "id", "com.android.settings");
                if (exId != 0) {
                    sumById = root.findViewById(exId);
                }
            } catch (Throwable ignored) {
            }
        }
        if (sumById instanceof TextView) {
            CharSequence sc = ((TextView) sumById).getText();
            if (sc == null || sc.toString().trim().isEmpty()) {
                return false;
            }
            return !isAccountSummaryString(sc.toString());
        }
        List<TextView> texts = new ArrayList<>();
        collectTextViews(root, texts);
        int nonEmptyCount = 0;
        for (TextView tv : texts) {
            CharSequence cs = tv.getText();
            if (cs == null) continue;
            String s = cs.toString().trim();
            if (s.isEmpty()) continue;
            if (isAccountSummaryString(s)) {
                return false;
            }
            nonEmptyCount++;
        }
        // Only treat as a recycled non-account row if >=2 distinct non-account texts exist
        return nonEmptyCount >= 2;
    }

    private static TextView findAccountSummaryText(View root) {
        List<TextView> texts = new ArrayList<>();
        collectTextViews(root, texts);
        for (TextView tv : texts) {
            CharSequence cs = tv.getText();
            if (cs != null && isAccountSummaryString(cs.toString())) {
                return tv;
            }
        }
        return null;
    }

    private static boolean scanAndApplyAccountCard(View root, boolean cachedOnly) {
        if (root == null || root.getContext() == null) return false;
        Bundle cfg = cachedOnly
                ? ConfigCache.getCachedOnly()
                : ConfigCache.getInstantAndRefreshAsync(root.getContext(), "acc", null);
        if (cfg == null) {
            if (cachedOnly) {
                ConfigCache.prewarmAsync(root.getContext(), "acc");
            }
            return false;
        }

        TextView summaryTv = findAccountSummaryText(root);
        if (summaryTv == null) return false;

        View card = findCardContainer(summaryTv);
        if (card == null) return false;

        applyToAccountCard(card, summaryTv, cfg);
        watchListParent(card);
        return true;
    }

    /**
     * Watches the parent RecyclerView / ScrollView so scrolling down and swiping back up
     * ALWAYS restores the RGB card immediately (even when RecyclerView re-attaches a cached view
     * without re-invoking onBindViewHolder).
     */
    private static void watchListParent(View card) {
        View cur = card;
        for (int depth = 0; depth < 3 && cur != null && cur.getParent() instanceof ViewGroup; depth++) {
            ViewGroup parent = (ViewGroup) cur.getParent();
            String cls = parent.getClass().getName().toLowerCase(Locale.ROOT);
            boolean isListOrScroll = cls.contains("recyclerview") || cls.contains("scrollview") || cls.contains("listview");
            if (depth == 0 || isListOrScroll) {
                if (parent.getTag(TAG_PARENT_WATCHED) == null) {
                    parent.setTag(TAG_PARENT_WATCHED, Boolean.TRUE);
                    parent.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                        @Override
                        public void onChildViewAdded(View p, View child) {
                            if (child == null) return;
                            // Wait for bind to populate text before checking (never strip prematurely!)
                            TextView sumNow = findAccountSummaryText(child);
                            if (sumNow != null) {
                                View c = findCardContainer(sumNow);
                                applyWithInstantCache(c != null ? c : child, sumNow);
                                return;
                            }
                            child.post(() -> {
                                TextView sumLater = findAccountSummaryText(child);
                                if (sumLater != null) {
                                    View c = findCardContainer(sumLater);
                                    applyWithInstantCache(c != null ? c : child, sumLater);
                                } else if (child.getBackground() instanceof RgbCardDrawable) {
                                    detachFromCard(child);
                                }
                            });
                        }

                        @Override
                        public void onChildViewRemoved(View p, View child) {
                        }
                    });
                }
            }
            if (isListOrScroll) {
                break;
            }
            cur = parent;
        }
    }

    private static View findCardContainer(View summaryTv) {
        if (summaryTv == null || summaryTv.getContext() == null) return null;
        int screenW = summaryTv.getResources().getDisplayMetrics().widthPixels;
        int minH = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 48f, summaryTv.getResources().getDisplayMetrics());
        int maxH = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 175f, summaryTv.getResources().getDisplayMetrics());

        View cur = summaryTv;
        View bestWithBg = null;
        View bestDirectListItem = null;
        View bestFallback = null;
        int depth = 0;

        while (cur != null && depth < 8) {
            if (cur instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) cur;
                String cls = vg.getClass().getName().toLowerCase(Locale.ROOT);
                if (cls.contains("recyclerview") || cls.contains("scrollview")
                        || cls.contains("listview") || vg.getId() == android.R.id.content) {
                    break;
                }

                int w = vg.getWidth();
                int h = vg.getHeight();
                boolean goodSize = (w == 0 || w >= screenW * 0.72f) && (h == 0 || (h >= minH && h <= maxH));

                // Require the ACTUAL account avatar (android.R.id.icon or >=32dp ImageView),
                // never the tiny 8dp badge dot inside the inner text container!
                if (goodSize && hasRealAvatar(vg)) {
                    // Always prefer the OUTERMOST qualifying container
                    bestFallback = vg;
                    if (vg.getBackground() != null || cls.contains("cardview")) {
                        bestWithBg = vg;
                    }
                    if (vg.getParent() != null) {
                        String pCls = vg.getParent().getClass().getName().toLowerCase(Locale.ROOT);
                        if (pCls.contains("recyclerview") || pCls.contains("listview")) {
                            bestDirectListItem = vg;
                            break;
                        }
                    }
                }
            }
            if (!(cur.getParent() instanceof View)) break;
            cur = (View) cur.getParent();
            depth++;
        }

        if (bestWithBg != null) return bestWithBg;
        if (bestDirectListItem != null) return bestDirectListItem;
        // If not laid out yet (w == 0) and not attached to list or styled yet, let caller defer via post()
        if (bestFallback != null && bestFallback.getWidth() == 0 && !bestFallback.isAttachedToWindow()) {
            return null;
        }
        return bestFallback;
    }

    private static boolean hasRealAvatar(View view) {
        if (!(view instanceof ViewGroup)) return false;
        ViewGroup vg = (ViewGroup) view;
        View iconById = vg.findViewById(android.R.id.icon);
        if (iconById instanceof ImageView) {
            return true;
        }
        float minAvatarPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 32f, vg.getResources().getDisplayMetrics());
        return hasLargeImageView(vg, minAvatarPx);
    }

    private static boolean hasLargeImageView(ViewGroup vg, float minPx) {
        for (int i = 0; i < vg.getChildCount(); i++) {
            View c = vg.getChildAt(i);
            if (c instanceof ImageView) {
                int w = c.getWidth();
                int h = c.getHeight();
                if (w >= minPx && h >= minPx) return true;
                ViewGroup.LayoutParams lp = c.getLayoutParams();
                if (lp != null && lp.width >= minPx && lp.height >= minPx) return true;
            } else if (c instanceof ViewGroup && hasLargeImageView((ViewGroup) c, minPx)) {
                return true;
            }
        }
        return false;
    }

    private static View findOutermostRgbAncestor(View view) {
        View outermost = null;
        View cur = (view != null && view.getParent() instanceof View) ? (View) view.getParent() : null;
        int depth = 0;
        while (cur != null && depth < 6) {
            String cls = cur.getClass().getName().toLowerCase(Locale.ROOT);
            if (cls.contains("recyclerview") || cls.contains("scrollview")
                    || cls.contains("listview") || cur.getId() == android.R.id.content) {
                break;
            }
            if (cur.getBackground() instanceof RgbCardDrawable
                    || cur.getTag(TAG_LOCKED_RGB_BG) instanceof RgbCardDrawable) {
                outermost = cur;
            }
            if (!(cur.getParent() instanceof View)) break;
            cur = (View) cur.getParent();
            depth++;
        }
        return outermost;
    }

    private static void stripDuplicateRgbFromDescendants(View root) {
        if (!(root instanceof ViewGroup)) return;
        ViewGroup vg = (ViewGroup) root;
        for (int i = 0; i < vg.getChildCount(); i++) {
            View child = vg.getChildAt(i);
            if (child == null) continue;
            if (child.getBackground() instanceof RgbCardDrawable
                    || child.getTag(TAG_LOCKED_RGB_BG) != null) {
                restoreOrigBackgroundOnly(child);
            }
            if (child instanceof ViewGroup) {
                stripDuplicateRgbFromDescendants(child);
            }
        }
    }

    private static void collectTextViews(View v, List<TextView> out) {
        if (v == null) return;
        if (v instanceof TextView) {
            out.add((TextView) v);
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                collectTextViews(vg.getChildAt(i), out);
            }
        }
    }

    private static TextView findAccountTitleText(View card, TextView summaryTv) {
        View byId = card.findViewById(android.R.id.title);
        if (byId instanceof TextView && byId != summaryTv) {
            return (TextView) byId;
        }
        if (card.getContext() != null) {
            try {
                int accTitleId = card.getResources().getIdentifier("account_title", "id", "com.android.settings");
                if (accTitleId != 0) {
                    View accTitle = card.findViewById(accTitleId);
                    if (accTitle instanceof TextView && accTitle != summaryTv) {
                        return (TextView) accTitle;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        List<TextView> texts = new ArrayList<>();
        collectTextViews(card, texts);
        TextView best = null;
        float bestSize = -1f;
        for (TextView tv : texts) {
            if (tv == summaryTv || tv.getVisibility() != View.VISIBLE) continue;
            CharSequence cs = tv.getText();
            if (cs == null || cs.toString().trim().isEmpty()) continue;
            if (isAccountSummaryString(cs.toString())) continue;
            if (tv.getTextSize() > bestSize) {
                bestSize = tv.getTextSize();
                best = tv;
            }
        }
        return best;
    }

    private static void applyToAccountCard(View itemView, TextView knownSummary, Bundle cfg) {
        if (itemView == null || itemView.getContext() == null || cfg == null) return;
        // Single-card invariant: if an ancestor already owns the RGB card background, target it instead
        View existingAncestor = findOutermostRgbAncestor(itemView);
        if (existingAncestor != null) {
            if (itemView.getBackground() instanceof RgbCardDrawable
                    || itemView.getTag(TAG_LOCKED_RGB_BG) != null) {
                restoreOrigBackgroundOnly(itemView);
            }
            itemView = existingAncestor;
        }
        // Guarantee no child/descendant inside this card ever holds a duplicate RGB background
        stripDuplicateRgbFromDescendants(itemView);

        Context ctx = itemView.getContext();

        boolean masterOn = cfg.getBoolean(ConfigStore.KEY_ACC_RGB_ENABLED, false);
        boolean bgOn = masterOn && cfg.getBoolean(ConfigStore.KEY_ACC_BG_ENABLED, false);
        boolean borderOn = masterOn && cfg.getBoolean(ConfigStore.KEY_ACC_BORDER_ENABLED, true);
        boolean nameOn = masterOn && cfg.getBoolean(ConfigStore.KEY_ACC_NAME_ENABLED, false);

        if (!masterOn || (!bgOn && !borderOn && !nameOn)) {
            if (itemView.getBackground() instanceof RgbCardDrawable) {
                detachFromCard(itemView);
            } else {
                TextView sum = (knownSummary != null) ? knownSummary : findAccountSummaryText(itemView);
                TextView title = findAccountTitleText(itemView, sum);
                if (title != null) RgbLogoEffect.detachFromText(title);
            }
            return;
        }

        int bgStyle = cfg.getInt(ConfigStore.KEY_ACC_BG_STYLE, 0);
        int bgSpeed = cfg.getInt(ConfigStore.KEY_ACC_BG_SPEED, 5);
        int bgAlpha = cfg.getInt(ConfigStore.KEY_ACC_BG_ALPHA, 55);

        int borderStyle = cfg.getInt(ConfigStore.KEY_ACC_BORDER_STYLE, 0);
        int borderSpeed = cfg.getInt(ConfigStore.KEY_ACC_BORDER_SPEED, 5);
        int borderGlow = cfg.getInt(ConfigStore.KEY_ACC_BORDER_GLOW, 80);

        int nameStyle = cfg.getInt(ConfigStore.KEY_ACC_NAME_STYLE, 0);
        int nameSpeed = cfg.getInt(ConfigStore.KEY_ACC_NAME_SPEED, 5);
        int nameGlow = cfg.getInt(ConfigStore.KEY_ACC_NAME_GLOW, 65);

        watchListParent(itemView);

        if (bgOn || borderOn) {
            if (itemView.getClass().getName().toLowerCase(Locale.ROOT).contains("cardview")) {
                try {
                    XposedHelpers.callMethod(itemView, "setCardBackgroundColor", Color.TRANSPARENT);
                } catch (Throwable ignored) {
                }
            }

            Drawable curBg = itemView.getBackground();
            RgbCardDrawable rgbDrawable;
            if (curBg instanceof RgbCardDrawable) {
                rgbDrawable = (RgbCardDrawable) curBg;
                rgbDrawable.updateConfig(bgOn, bgStyle, bgSpeed, bgAlpha, borderOn, borderStyle, borderSpeed, borderGlow);
            } else {
                int pl = itemView.getPaddingLeft();
                int pt = itemView.getPaddingTop();
                int pr = itemView.getPaddingRight();
                int pb = itemView.getPaddingBottom();
                if (curBg != null && itemView.getTag(TAG_ORIG_BG) == null) {
                    itemView.setTag(TAG_ORIG_BG, curBg);
                }
                Object prevTag = itemView.getTag(TAG_ACC_DRAWABLE);
                if (prevTag instanceof RgbCardDrawable) {
                    rgbDrawable = (RgbCardDrawable) prevTag;
                    rgbDrawable.updateConfig(bgOn, bgStyle, bgSpeed, bgAlpha, borderOn, borderStyle, borderSpeed, borderGlow);
                } else {
                    rgbDrawable = new RgbCardDrawable(ctx, bgOn, bgStyle, bgSpeed, bgAlpha,
                            borderOn, borderStyle, borderSpeed, borderGlow);
                    itemView.setTag(TAG_ACC_DRAWABLE, rgbDrawable);
                }
                itemView.setTag(TAG_LOCKED_RGB_BG, rgbDrawable);
                itemView.setBackground(rgbDrawable);
                itemView.setPadding(pl, pt, pr, pb);
            }
            if (itemView.getTag(TAG_LOCKED_RGB_BG) != rgbDrawable) {
                itemView.setTag(TAG_LOCKED_RGB_BG, rgbDrawable);
            }

            RgbLogoEffect.disableVivoNightMode(itemView);
            View icon = itemView.findViewById(android.R.id.icon);
            if (icon != null) {
                RgbLogoEffect.disableVivoNightMode(icon);
            }

            if (itemView.getTag(TAG_ACC_VIEW_ATTACH) == null) {
                View.OnAttachStateChangeListener listener = new View.OnAttachStateChangeListener() {
                    @Override
                    public void onViewAttachedToWindow(View v) {
                        // Re-verify & immediately restore/resume when RecyclerView re-attaches cached card!
                        TextView s = findAccountSummaryText(v);
                        if (s != null) {
                            applyWithInstantCache(v, s);
                        } else if (v.getBackground() instanceof RgbCardDrawable) {
                            detachFromCard(v);
                        }
                    }

                    @Override
                    public void onViewDetachedFromWindow(View v) {
                        if (v.getBackground() instanceof RgbCardDrawable) {
                            ((RgbCardDrawable) v.getBackground()).pause();
                        }
                    }
                };
                itemView.addOnAttachStateChangeListener(listener);
                itemView.setTag(TAG_ACC_VIEW_ATTACH, listener);
            }
            rgbDrawable.resumeOrStart();
        } else if (itemView.getBackground() instanceof RgbCardDrawable) {
            restoreOrigBackgroundOnly(itemView);
        }

        // Independent Account Name LED ("huyzxr")
        TextView summaryTv = (knownSummary != null) ? knownSummary : findAccountSummaryText(itemView);
        TextView titleTv = findAccountTitleText(itemView, summaryTv);
        if (titleTv != null) {
            RgbLogoEffect.disableVivoNightMode(titleTv);
            if (nameOn) {
                RgbLogoEffect.attachToText(titleTv, null, nameStyle, nameSpeed, nameGlow);
            } else {
                RgbLogoEffect.detachFromText(titleTv);
                if (bgOn) {
                    titleTv.setTextColor(Color.WHITE);
                }
            }
        }
        if (summaryTv != null && bgOn) {
            RgbLogoEffect.disableVivoNightMode(summaryTv);
            summaryTv.setTextColor(Color.parseColor("#E6EFFD"));
        }
    }

    private static void restoreOrigBackgroundOnly(View itemView) {
        itemView.setTag(TAG_LOCKED_RGB_BG, null);
        Drawable bg = itemView.getBackground();
        if (bg instanceof RgbCardDrawable) {
            ((RgbCardDrawable) bg).pause();
        }
        Object orig = itemView.getTag(TAG_ORIG_BG);
        if (orig instanceof Drawable) {
            int pl = itemView.getPaddingLeft();
            int pt = itemView.getPaddingTop();
            int pr = itemView.getPaddingRight();
            int pb = itemView.getPaddingBottom();
            itemView.setBackground((Drawable) orig);
            itemView.setPadding(pl, pt, pr, pb);
        } else if (bg instanceof RgbCardDrawable) {
            int pl = itemView.getPaddingLeft();
            int pt = itemView.getPaddingTop();
            int pr = itemView.getPaddingRight();
            int pb = itemView.getPaddingBottom();
            itemView.setBackground(null);
            itemView.setPadding(pl, pt, pr, pb);
        }
    }

    private static void detachFromCard(View itemView) {
        restoreOrigBackgroundOnly(itemView);
        List<TextView> texts = new ArrayList<>();
        collectTextViews(itemView, texts);
        for (TextView tv : texts) {
            RgbLogoEffect.detachFromText(tv);
        }
    }

    /**
     * Flicker-free animated RGB card background Drawable with independent
     * Background LED (linear wave) and Border LED (360° rotating neon ring) animators!
     */
    public static final class RgbCardDrawable extends Drawable {
        private final float cornerRadiusPx;
        private final float borderStrokePx;
        private final float glowStrokePx;

        private boolean bgEnabled;
        private int bgStyle;
        private int bgSpeed;
        private int bgAlpha;

        private boolean borderEnabled;
        private int borderStyle;
        private int borderSpeed;
        private int borderGlow;

        private final Paint darkBasePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillGradPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF cardRect = new RectF();
        private final RectF borderRect = new RectF();
        private final Matrix linearMatrix = new Matrix();
        private final Matrix sweepMatrix = new Matrix();

        private LinearGradient bgShader;
        private SweepGradient borderShader;
        private float lastW = -1f;
        private float lastH = -1f;
        private float bgAnimFrac = 0f;
        private float borderAnimFrac = 0f;
        private ValueAnimator bgAnimator;
        private ValueAnimator borderAnimator;

        public RgbCardDrawable(Context ctx,
                               boolean bgEnabled, int bgStyle, int bgSpeed, int bgAlpha,
                               boolean borderEnabled, int borderStyle, int borderSpeed, int borderGlow) {
            this.bgEnabled = bgEnabled;
            this.bgStyle = bgStyle;
            this.bgSpeed = bgSpeed;
            this.bgAlpha = bgAlpha;
            this.borderEnabled = borderEnabled;
            this.borderStyle = borderStyle;
            this.borderSpeed = borderSpeed;
            this.borderGlow = borderGlow;

            this.cornerRadiusPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 18f, ctx.getResources().getDisplayMetrics());
            this.borderStrokePx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 2.0f, ctx.getResources().getDisplayMetrics());
            this.glowStrokePx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 5.5f, ctx.getResources().getDisplayMetrics());

            darkBasePaint.setStyle(Paint.Style.FILL);
            darkBasePaint.setColor(Color.parseColor("#F0171922"));

            fillGradPaint.setStyle(Paint.Style.FILL);

            borderGlowPaint.setStyle(Paint.Style.STROKE);
            borderGlowPaint.setStrokeWidth(glowStrokePx);

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(borderStrokePx);
        }

        public void updateConfig(boolean bgEnabled, int bgStyle, int bgSpeed, int bgAlpha,
                                 boolean borderEnabled, int borderStyle, int borderSpeed, int borderGlow) {
            if (this.bgEnabled == bgEnabled && this.bgStyle == bgStyle
                    && this.bgSpeed == bgSpeed && this.bgAlpha == bgAlpha
                    && this.borderEnabled == borderEnabled && this.borderStyle == borderStyle
                    && this.borderSpeed == borderSpeed && this.borderGlow == borderGlow) {
                return;
            }
            boolean bgStyleChanged = (this.bgStyle != bgStyle);
            boolean bgSpeedChanged = (this.bgSpeed != bgSpeed || this.bgEnabled != bgEnabled);
            boolean borderStyleChanged = (this.borderStyle != borderStyle);
            boolean borderSpeedChanged = (this.borderSpeed != borderSpeed || this.borderEnabled != borderEnabled);

            this.bgEnabled = bgEnabled;
            this.bgStyle = bgStyle;
            this.bgSpeed = bgSpeed;
            this.bgAlpha = bgAlpha;
            this.borderEnabled = borderEnabled;
            this.borderStyle = borderStyle;
            this.borderSpeed = borderSpeed;
            this.borderGlow = borderGlow;

            if (bgStyleChanged) bgShader = null;
            if (borderStyleChanged) borderShader = null;
            if (bgSpeedChanged) restartBgAnimator();
            if (borderSpeedChanged) restartBorderAnimator();
            invalidateSelf();
        }

        public void resumeOrStart() {
            if (bgEnabled) {
                if (bgAnimator == null) {
                    restartBgAnimator();
                } else if (bgAnimator.isPaused()) {
                    bgAnimator.resume();
                } else if (!bgAnimator.isRunning()) {
                    bgAnimator.start();
                }
            }
            if (borderEnabled) {
                if (borderAnimator == null) {
                    restartBorderAnimator();
                } else if (borderAnimator.isPaused()) {
                    borderAnimator.resume();
                } else if (!borderAnimator.isRunning()) {
                    borderAnimator.start();
                }
            }
            invalidateSelf();
        }

        public void pause() {
            if (bgAnimator != null && bgAnimator.isRunning()) {
                bgAnimator.pause();
            }
            if (borderAnimator != null && borderAnimator.isRunning()) {
                borderAnimator.pause();
            }
        }

        public void stop() {
            if (bgAnimator != null) {
                bgAnimator.cancel();
                bgAnimator = null;
            }
            if (borderAnimator != null) {
                borderAnimator.cancel();
                borderAnimator = null;
            }
        }

        private void restartBgAnimator() {
            if (bgAnimator != null) {
                bgAnimator.cancel();
                bgAnimator = null;
            }
            if (!bgEnabled) return;
            bgAnimator = ValueAnimator.ofFloat(0f, 1f);
            bgAnimator.setDuration(RgbLogoEffect.durationForSpeed(bgSpeed));
            bgAnimator.setRepeatCount(ValueAnimator.INFINITE);
            bgAnimator.setRepeatMode(ValueAnimator.RESTART);
            bgAnimator.setInterpolator(new LinearInterpolator());
            bgAnimator.addUpdateListener(va -> {
                bgAnimFrac = (Float) va.getAnimatedValue();
                invalidateSelf();
            });
            bgAnimator.start();
        }

        private void restartBorderAnimator() {
            if (borderAnimator != null) {
                borderAnimator.cancel();
                borderAnimator = null;
            }
            if (!borderEnabled) return;
            borderAnimator = ValueAnimator.ofFloat(0f, 1f);
            borderAnimator.setDuration(RgbLogoEffect.durationForSpeed(borderSpeed));
            borderAnimator.setRepeatCount(ValueAnimator.INFINITE);
            borderAnimator.setRepeatMode(ValueAnimator.RESTART);
            borderAnimator.setInterpolator(new LinearInterpolator());
            borderAnimator.addUpdateListener(va -> {
                borderAnimFrac = (Float) va.getAnimatedValue();
                invalidateSelf();
            });
            borderAnimator.start();
        }

        private void ensureShaders(Rect b) {
            float w = b.width();
            float h = b.height();
            if (w <= 0f || h <= 0f) return;
            boolean sizeChanged = Math.abs(w - lastW) >= 2f || Math.abs(h - lastH) >= 2f;
            if (sizeChanged) {
                lastW = w;
                lastH = h;
                bgShader = null;
                borderShader = null;
            }
            if (bgEnabled && bgShader == null) {
                int[] pal = RgbLogoEffect.paletteFor(bgStyle);
                float span = Math.max(300f, w * 1.4f);
                bgShader = new LinearGradient(b.left, b.top, b.left + span, b.bottom,
                        pal, null, Shader.TileMode.REPEAT);
            }
            if (borderEnabled && borderShader == null) {
                int[] pal = RgbLogoEffect.paletteFor(borderStyle);
                borderShader = new SweepGradient(b.exactCenterX(), b.exactCenterY(), pal, null);
            }
        }

        @Override
        public void draw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;

            ensureShaders(b);

            float halfStroke = borderStrokePx * 0.5f + 1f;
            cardRect.set(b.left + 1f, b.top + 1f, b.right - 1f, b.bottom - 1f);
            borderRect.set(b.left + halfStroke, b.top + halfStroke, b.right - halfStroke, b.bottom - halfStroke);

            canvas.drawRoundRect(cardRect, cornerRadiusPx, cornerRadiusPx, darkBasePaint);

            if (bgEnabled && bgShader != null) {
                float span = Math.max(300f, b.width() * 1.4f);
                linearMatrix.setTranslate(bgAnimFrac * span, 0f);
                bgShader.setLocalMatrix(linearMatrix);
                fillGradPaint.setShader(bgShader);
                int alpha = Math.round(215f * Math.max(0.08f, Math.min(1f, bgAlpha / 100f)));
                fillGradPaint.setAlpha(alpha);
                canvas.drawRoundRect(cardRect, cornerRadiusPx, cornerRadiusPx, fillGradPaint);
            }

            if (borderEnabled && borderShader != null) {
                sweepMatrix.setRotate(borderAnimFrac * 360f, b.exactCenterX(), b.exactCenterY());
                borderShader.setLocalMatrix(sweepMatrix);
                float glowFrac = Math.max(0.15f, Math.min(1f, borderGlow / 100f));

                borderGlowPaint.setShader(borderShader);
                borderGlowPaint.setAlpha(Math.round(100f * glowFrac));
                canvas.drawRoundRect(borderRect, cornerRadiusPx, cornerRadiusPx, borderGlowPaint);

                borderPaint.setShader(borderShader);
                borderPaint.setAlpha(Math.round(255f * glowFrac));
                canvas.drawRoundRect(borderRect, cornerRadiusPx, cornerRadiusPx, borderPaint);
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
}
