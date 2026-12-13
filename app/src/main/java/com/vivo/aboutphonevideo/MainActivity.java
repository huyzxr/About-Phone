package com.vivo.aboutphonevideo;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_PICK_CARD_VIDEO = 1001;
    private static final int REQ_PICK_BG_VIDEO = 1002;
    private static final int REQ_PICK_CARD_IMAGE = 1003;
    private static final int REQ_PICK_BG_IMAGE = 1004;
    private static final int REQ_PICK_LOGO_IMAGE = 1005;
    private static final int REQ_PICK_LOGO_BRAND_IMAGE = 1006;

    private static final String KEY_APP_LANG = "app_lang";
    private static final String GITHUB_URL = "https://github.com/huyzxr";
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String BBK_ACCOUNT_PKG = "com.bbk.account";
    private static final String POWERSAVING_PKG = "com.iqoo.powersaving";

    private TextView cardStatusText;
    private TextView bgStatusText;
    private TextView logoBrandStatusText;
    private TextView logoStatusText;
    private EditText etLogoText;
    private IosWidgets.IosSwitch logoEnableSwitch;
    private RgbLogoEffect.RgbLogoImageView previewPngLogoView;
    private TextView previewPngPlaceholder;
    private Runnable refreshLogoPreviewRunnable;
    private AboutPhoneLivePreview liveAboutPreview;
    private FrameLayout livePreviewBezel;
    private FrameLayout inlinePreviewHost;
    private LinearLayout pinnedPreviewDock;
    private TextView pinToggleBtn;
    private boolean isPreviewPinned = false;
    private int lastTopInsetPx = 0;
    private int lastBottomInsetPx = 0;
    private LinearLayout mainScrollContent;
    private TextView stickyNavTitle;
    private TextView statusDescView;
    private View stickyNavBackdrop;
    private View stickyNavHairline;
    private final SharedPreferences.OnSharedPreferenceChangeListener livePrefListener =
            (prefs, key) -> runOnUiThread(() -> {
                syncLiveAboutPreview();
                refreshDrawerBadges();
            });
    private final List<DrawerEntry> drawerEntries = new ArrayList<>();
    private AccountCardHook.RgbCardDrawable accPreviewDrawable;
    private VivoAccountPageHook.BbkPageBgDrawable bbkPreviewDrawable;
    private final VivoAccountPageHook.SharedBorderClock bbkPreviewBorderClock =
            new VivoAccountPageHook.SharedBorderClock();
    private TextView bbkHookStatusView;
    private TextView pwrHookStatusView;
    private EditText etSpecCpu;
    private EditText etSpecRam;
    private EditText etSpecStorage;
    private EditText etSpecCompress;
    private EditText etSpecChip;
    private EditText etSpecBattery;
    private String appLang = AppStrings.LANG_EN;

    private interface BoolCallback {
        void onChanged(boolean value);
    }

    private interface IntCallback {
        void onChanged(int value);
    }

    private interface BadgeSupplier {
        String getBadgeText();
    }

    private static final class DrawerEntry {
        LinearLayout outerCard;
        LinearLayout bodyWrap;
        TextView chevron;
        TextView badge;
        BadgeSupplier badgeSupplier;
        boolean expanded;
    }

    private void refreshDrawerBadges() {
        for (DrawerEntry entry : drawerEntries) {
            updateDrawerBadge(entry);
        }
    }

    private void updateDrawerBadge(DrawerEntry entry) {
        if (entry == null || entry.badge == null || entry.badgeSupplier == null) return;
        String text = entry.badgeSupplier.getBadgeText();
        if (text == null || text.isEmpty()) {
            entry.badge.setVisibility(View.GONE);
        } else {
            entry.badge.setText(text);
            entry.badge.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Hooked by HookEntry when module is active in LSPosed.
     */
    public boolean isModuleActive() {
        return Boolean.FALSE.equals(Boolean.TRUE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences sp = ConfigStore.prefs(this);
        this.appLang = AppStrings.normalize(sp.getString(KEY_APP_LANG, AppStrings.LANG_EN));
        setupIosWindow();
        setContentView(buildIosSettingsUi());
        refreshMediaStatuses();
        syncLiveAboutPreview();
        ensurePostersForExistingVideos();
    }

    private void ensurePostersForExistingVideos() {
        ConfigCache.executor().execute(() -> {
            File cardVid = ConfigStore.getCardVideoFile(this);
            File cardPoster = ConfigStore.getCardPosterFile(this);
            if (cardVid.exists() && cardVid.length() > 0 && (!cardPoster.exists() || cardPoster.length() == 0)) {
                generateVideoPoster(cardVid, cardPoster);
            }
            File bgVid = ConfigStore.getBgVideoFile(this);
            File bgPoster = ConfigStore.getBgPosterFile(this);
            if (bgVid.exists() && bgVid.length() > 0 && (!bgPoster.exists() || bgPoster.length() == 0)) {
                generateVideoPoster(bgVid, bgPoster);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        ConfigStore.prefs(this).registerOnSharedPreferenceChangeListener(livePrefListener);
        RgbLogoEffect.resumeAll();
        if (accPreviewDrawable != null && ConfigStore.prefs(this).getBoolean(ConfigStore.KEY_ACC_RGB_ENABLED, false)) {
            accPreviewDrawable.resumeOrStart();
        }
        if (bbkPreviewDrawable != null && ConfigStore.prefs(this).getBoolean(ConfigStore.KEY_BBK_BG_ENABLED, false)) {
            bbkPreviewDrawable.resumeOrStart();
            if (ConfigStore.prefs(this).getBoolean(ConfigStore.KEY_BBK_CARD_BORDER_ENABLED, false)) {
                bbkPreviewBorderClock.resumeOrStart();
            }
        }
        refreshModuleStatusDesc();
        refreshBbkHookStatus();
        refreshPwrHookStatus();
        refreshDrawerBadges();
        syncLiveAboutPreview();
    }

    @Override
    protected void onPause() {
        ConfigStore.prefs(this).unregisterOnSharedPreferenceChangeListener(livePrefListener);
        RgbLogoEffect.pauseAll();
        if (accPreviewDrawable != null) {
            accPreviewDrawable.pause();
        }
        if (bbkPreviewDrawable != null) {
            bbkPreviewDrawable.pause();
        }
        bbkPreviewBorderClock.pause();
        if (liveAboutPreview != null) {
            liveAboutPreview.releaseAllMedia();
        }
        saveSpecsToPrefs(false);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (liveAboutPreview != null) {
            liveAboutPreview.releaseAllMedia();
        }
        super.onDestroy();
    }

    private void syncLiveAboutPreview() {
        if (liveAboutPreview == null) return;
        liveAboutPreview.syncFromConfig(
                getTrimmed(etLogoText),
                getTrimmed(etSpecCpu),
                getTrimmed(etSpecRam),
                getTrimmed(etSpecStorage),
                getTrimmed(etSpecCompress),
                getTrimmed(etSpecChip),
                getTrimmed(etSpecBattery));
    }

    private String t(String en, String vi) {
        return AppStrings.tr(appLang, en, vi);
    }

    private void setLanguage(String lang) {
        String normalized = AppStrings.normalize(lang);
        SharedPreferences sp = ConfigStore.prefs(this);
        String current = AppStrings.normalize(sp.getString(KEY_APP_LANG, AppStrings.LANG_EN));
        if (current.equals(normalized)) {
            return;
        }
        saveSpecsToPrefs(false);
        sp.edit().putString(KEY_APP_LANG, normalized).apply();
        recreate();
    }

    private void setupIosWindow() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
        } else {
            w.setStatusBarColor(IosWidgets.COLOR_BG_GROUPED);
            w.setNavigationBarColor(IosWidgets.COLOR_BG_GROUPED);
        }
    }

    private View buildIosSettingsUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(IosWidgets.COLOR_BG_GROUPED);
        RgbLogoEffect.disableVivoNightMode(root);

        LinearLayout mainCol = new LinearLayout(this);
        mainCol.setOrientation(LinearLayout.VERTICAL);

        final int sidePad = dp(16);
        final int initTopInset = getStatusBarHeight();
        final int initBottomInset = dp(24);
        lastTopInsetPx = initTopInset;
        lastBottomInsetPx = initBottomInset;

        // Optional Sticky Pinned Dock (shown above ScrollView when user pins the Live Preview!)
        pinnedPreviewDock = new LinearLayout(this);
        pinnedPreviewDock.setOrientation(LinearLayout.VERTICAL);
        pinnedPreviewDock.setBackgroundColor(0xFF0A0A0C);
        pinnedPreviewDock.setPadding(sidePad, initTopInset + dp(52), sidePad, dp(10));
        pinnedPreviewDock.setVisibility(View.GONE);
        mainCol.addView(pinnedPreviewDock, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_ALWAYS);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        mainScrollContent = content;
        // Leave clean space at top for status bar + sticky iOS Navigation Bar
        content.setPadding(sidePad, initTopInset + dp(56), sidePad, initBottomInset + dp(32));

        SharedPreferences sp = ConfigStore.prefs(this);

        // ===== iOS Large Title Header =====
        LinearLayout largeHeader = new LinearLayout(this);
        largeHeader.setOrientation(LinearLayout.VERTICAL);
        largeHeader.setPadding(dp(4), dp(6), dp(4), dp(14));

        TextView largeTitle = new TextView(this);
        largeTitle.setText("About Phone");
        largeTitle.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        largeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f);
        largeTitle.setLetterSpacing(-0.02f);
        largeTitle.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        largeHeader.addView(largeTitle);

        TextView subtitle = new TextView(this);
        subtitle.setText(t(
                "OriginOS 5, 6 & 7 \u2022 Media, Specs & RGB Studio",
                "OriginOS 5, 6 & 7 \u2022 T\u00f9y bi\u1ebfn Media, Th\u00f4ng s\u1ed1 & RGB"));
        subtitle.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        subtitle.setPadding(0, dp(3), 0, 0);
        largeHeader.addView(subtitle);
        content.addView(largeHeader);

        // ===== Top Hero Card: Module Status + Quick Actions =====
        content.addView(createModuleStatusCard(sp));

        // ===== Language Inset Row (iOS Segmented Control) =====
        content.addView(createLanguageCard());

        // ===== ORGANIZED iOS ACCORDION DRAWERS (Tap any section to expand, zero long scrolling!) =====
        drawerEntries.clear();
        content.addView(IosWidgets.createSectionHeader(this, t(
                "Customization Sections (Tap to Open)",
                "Các ngăn tùy chỉnh (Chạm để mở)")));

        // Drawer 1: Real-Time Live About Phone Preview
        addAccordionDrawer(
                content, scroll,
                IosWidgets.ICON_CHECK, IosWidgets.COLOR_IOS_GREEN,
                t("Live About Phone Preview", "Xem tr\u01b0\u1edbc tr\u1ef1c ti\u1ebfp"),
                t("Real-time simulator • Pin Top & Fullscreen",
                        "Mô phỏng thời gian thực • Ghim đầu trang & Phóng to"),
                createLivePreviewCard(),
                t("Updates live on every slider, switch, or keystroke. Tap \"Pin Top\" to keep it visible while editing other sections!",
                        "C\u1eadp nh\u1eadt t\u1ee9c th\u00ec khi ch\u1ec9nh b\u1ea5t k\u1ef3 m\u1ee5c n\u00e0o. B\u1ea5m \"Ghim \u0111\u1ea7u trang\" \u0111\u1ec3 v\u1eeba m\u1edf ng\u0103n kh\u00e1c v\u1eeba xem tr\u1ef1c ti\u1ebfp!"),
                () -> t("LIVE", "TR\u1ef0C TI\u1ebeP"));

        // Drawer 2: About Phone Media (Banner + Full-Screen Background)
        LinearLayout mediaDrawerBody = new LinearLayout(this);
        mediaDrawerBody.setOrientation(LinearLayout.VERTICAL);
        mediaDrawerBody.addView(createBannerMediaCard(sp));
        mediaDrawerBody.addView(vSpacer(12));
        mediaDrawerBody.addView(createBackgroundMediaCard(sp));
        addAccordionDrawer(
                content, scroll,
                IosWidgets.ICON_MEDIA, IosWidgets.COLOR_IOS_BLUE,
                t("About Phone Media", "\u1ea2nh / Video Gi\u1edbi thi\u1ec7u"),
                t("Banner & Background videos/photos • Crop & Rotate",
                        "Video/Ảnh thẻ & nền toàn màn hình • Cắt & Xoay"),
                mediaDrawerBody,
                t("Supports looping videos or custom images with lossless Crop & Rotate and 0ms poster pre-warming.",
                        "H\u1ed7 tr\u1ee3 video l\u1eb7p l\u1ea1i ho\u1eb7c \u1ea3nh t\u00f9y ch\u1ec9nh k\u00e8m tr\u00ecnh C\u1eaft & Xoay v\u00e0 n\u1ea1p poster 0ms kh\u00f4ng nh\u1ea5p nh\u00e1y."),
                () -> (sp.getBoolean(ConfigStore.KEY_CARD_ENABLED, false) || sp.getBoolean(ConfigStore.KEY_BG_ENABLED, false))
                        ? t("ON", "B\u1eacT") : "");

        // Drawer 3: Device Logo & Evolution X RGB LED
        addAccordionDrawer(
                content, scroll,
                IosWidgets.ICON_SPARKLES, IosWidgets.COLOR_IOS_PINK,
                t("Device Logo & LED Effects", "Logo m\u00e1y & Hi\u1ec7u \u1ee9ng LED"),
                t("Text / Dual-PNG • Dual RGB & White Outline Wave",
                        "Chữ / 2 ảnh PNG • Tách riêng RGB & Sóng viền trắng"),
                createDeviceLogoCard(sp),
                t("Keep \"Hide stock brand icon\" off to preserve the original iQOO/vivo badge and edit only the model name.",
                        "T\u1eaft \"\u1ea8n logo h\u00e3ng g\u1ed1c\" \u0111\u1ec3 gi\u1eef nguy\u00ean ch\u1eef iQOO/vivo v\u00e0 ch\u1ec9 \u0111\u1ed5i ph\u1ea7n t\u00ean m\u00e1y (VD: iQOO 15 Ultra)."),
                () -> sp.getBoolean(ConfigStore.KEY_LOGO_ENABLED, false) ? t("ON", "B\u1eacT") : "");

        // Drawer 4: Hardware Specifications (6/6)
        addAccordionDrawer(
                content, scroll,
                IosWidgets.ICON_CPU, IosWidgets.COLOR_IOS_ORANGE,
                t("Hardware Specifications", "Th\u00f4ng s\u1ed1 ph\u1ea7n c\u1ee9ng (6/6)"),
                t("Processor, RAM, Storage, Compression, Chip & Battery",
                        "Bộ xử lý, RAM, Bộ nhớ, Nén lưu trữ, Chip & Pin"),
                createPhoneSpecsCard(sp),
                t("Leave any field empty to keep your phone's original specification value.",
                        "\u0110\u1ec3 tr\u1ed1ng \u00f4 n\u00e0o s\u1ebd gi\u1eef nguy\u00ean th\u00f4ng s\u1ed1 g\u1ed1c c\u1ee7a m\u00e1y."),
                () -> sp.getBoolean(ConfigStore.KEY_SPECS_ENABLED, false) ? t("ON", "B\u1eacT") : "");

        // Drawer 5: Settings Homepage (3-Layer Vivo Account Card RGB)
        addAccordionDrawer(
                content, scroll,
                IosWidgets.ICON_PERSON, IosWidgets.COLOR_IOS_INDIGO,
                t("Settings Account Card RGB", "Th\u1ebb T\u00e0i kho\u1ea3n C\u00e0i \u0111\u1eb7t RGB"),
                t("3-Layer LED: Background, 360° Border & Name",
                        "3 lớp LED độc lập: Nền, Viền xoay 360° & Tên"),
                createAccountCardRgbCard(sp),
                t("Each LED layer (Background, Border, Name) runs independently with zero flicker during scroll or multitasking.",
                        "M\u1ed7i l\u1edbp LED (N\u1ec1n, Vi\u1ec1n, T\u00ean) ch\u1ea1y \u0111\u1ed9c l\u1eadp, gi\u1eef nguy\u00ean khi l\u01b0\u1edbt, ra \u0111a nhi\u1ec7m ho\u1eb7c quay l\u1ea1i t\u1eeb T\u00e0i kho\u1ea3n vivo."),
                () -> sp.getBoolean(ConfigStore.KEY_ACC_RGB_ENABLED, false) ? t("ON", "B\u1eacT") : "");

        // Drawer 6: Vivo Account Page (com.bbk.account)
        addAccordionDrawer(
                content, scroll,
                IosWidgets.ICON_WALLPAPER, IosWidgets.COLOR_IOS_TEAL,
                t("Vivo Account Page", "Trang T\u00e0i kho\u1ea3n vivo"),
                t("Solid/RGB BG • Glass Blur • Name & Card Borders RGB",
                        "Màu nền/RGB • Kính mờ Blur • Tên & Viền bảng RGB"),
                createVivoAccountPageBgCard(sp),
                t("Requires checking \"vivo Account\" (com.bbk.account) in LSPosed Module Scope alongside System Settings.",
                        "L\u01b0u \u00fd: H\u00e3y t\u00edch ch\u1ecdn th\u00eam \"T\u00e0i kho\u1ea3n vivo\" (com.bbk.account) trong ph\u1ea1m vi LSPosed c\u00f9ng v\u1edbi C\u00e0i \u0111\u1eb7t h\u1ec7 th\u1ed1ng."),
                () -> sp.getBoolean(ConfigStore.KEY_BBK_BG_ENABLED, false) ? t("ON", "B\u1eacT") : "");

        // Drawer 7: Battery Health & Charging (com.iqoo.powersaving)
        addAccordionDrawer(
                content, scroll,
                IosWidgets.ICON_BATTERY, IosWidgets.COLOR_IOS_GREEN,
                t("Battery Health & Charging", "S\u1ee9c kh\u1ecfe pin v\u00e0 s\u1ea1c"),
                t("Fake Maximum Battery Capacity (50%–100%)",
                        "Giả lập dung lượng pin tối đa (50%–100%)"),
                createBatteryHealthCard(sp),
                t("Requires checking \"Battery / Power Saving\" (com.iqoo.powersaving) in LSPosed Module Scope. Values >= 80% automatically clear the low-battery service warning.",
                        "L\u01b0u \u00fd: H\u00e3y t\u00edch ch\u1ecdn th\u00eam \"Pin / Ti\u1ebft ki\u1ec7m pin\" (com.iqoo.powersaving) trong LSPosed. M\u1ee9c >= 80% s\u1ebd t\u1ef1 x\u00f3a c\u1ea3nh b\u00e1o thay pin v\u00e0 hi\u1ec7n tr\u1ea1ng th\u00e1i pin t\u1ed1t."),
                () -> sp.getBoolean(ConfigStore.KEY_BAT_HEALTH_ENABLED, false)
                        ? (sp.getInt(ConfigStore.KEY_BAT_HEALTH_PERCENT, 100) + "%") : "");

        // Drawer 8: Guide & About
        addAccordionDrawer(
                content, scroll,
                IosWidgets.ICON_BOOK, 0xFF636366,
                t("Guide & About", "H\u01b0\u1edbng d\u1eabn & Gi\u1edbi thi\u1ec7u"),
                t("Setup steps • v3.7.0 • @huyzxr",
                        "Hướng dẫn cài đặt • v3.7.0 • @huyzxr"),
                createGuideAndAboutCard(),
                null,
                null);

        scroll.addView(content);
        mainCol.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(mainCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // ===== Sticky Translucent iOS Top Navigation Bar (Collapsing Large Title) =====
        final LinearLayout stickyNav = new LinearLayout(this);
        stickyNav.setOrientation(LinearLayout.VERTICAL);
        stickyNav.setPadding(0, initTopInset, 0, 0);

        FrameLayout navInner = new FrameLayout(this);
        navInner.setPadding(dp(16), dp(8), dp(16), dp(8));

        final TextView navTitle = new TextView(this);
        stickyNavTitle = navTitle;
        navTitle.setText("About Phone");
        navTitle.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        navTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        navTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        navTitle.setGravity(Gravity.CENTER);
        navTitle.setAlpha(0f);
        navInner.addView(navTitle, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        TextView quickRestart = new TextView(this);
        quickRestart.setText(t("Apply", "\u00c1p d\u1ee5ng"));
        quickRestart.setTextColor(IosWidgets.COLOR_IOS_BLUE);
        quickRestart.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        quickRestart.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        quickRestart.setPadding(dp(8), dp(4), dp(4), dp(4));
        IosWidgets.attachTouchDim(quickRestart);
        quickRestart.setOnClickListener(v -> forceStopSettings());
        navInner.addView(quickRestart, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL));

        stickyNav.addView(navInner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        final View navHairline = IosWidgets.createHairline(this, 0);
        stickyNavHairline = navHairline;
        navHairline.setAlpha(0f);
        stickyNav.addView(navHairline);

        final View navBackdrop = new View(this);
        stickyNavBackdrop = navBackdrop;
        navBackdrop.setBackgroundColor(IosWidgets.COLOR_NAV_BAR);
        navBackdrop.setAlpha(0f);

        final FrameLayout.LayoutParams backdropLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, initTopInset + dp(49));
        FrameLayout navOverlay = new FrameLayout(this);
        navOverlay.addView(navBackdrop, backdropLp);
        navOverlay.addView(stickyNav, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(navOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // Respect Android 15/16 edge-to-edge system bar & display cutout insets dynamically
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sysTop = insets.getInsets(
                        WindowInsets.Type.statusBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets sysBot = insets.getInsets(
                        WindowInsets.Type.navigationBars() | WindowInsets.Type.ime());
                top = sysTop.top > 0 ? sysTop.top : initTopInset;
                bottom = Math.max(dp(16), sysBot.bottom);
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = Math.max(dp(16), insets.getSystemWindowInsetBottom());
            }
            lastTopInsetPx = top;
            lastBottomInsetPx = bottom;
            stickyNav.setPadding(0, top, 0, 0);
            backdropLp.height = top + dp(49);
            navBackdrop.setLayoutParams(backdropLp);
            pinnedPreviewDock.setPadding(sidePad, top + dp(52), sidePad, dp(10));
            content.setPadding(sidePad, isPreviewPinned ? dp(10) : (top + dp(56)), sidePad, bottom + dp(32));
            return insets;
        });
        root.requestApplyInsets();

        final int collapseStart = dp(18);
        final int collapseEnd = dp(58);
        scroll.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            if (isPreviewPinned) {
                navTitle.setAlpha(1f);
                navBackdrop.setAlpha(1f);
                navHairline.setAlpha(1f);
                return;
            }
            float frac = Math.max(0f, Math.min(1f,
                    (float) (scrollY - collapseStart) / (float) Math.max(1, collapseEnd - collapseStart)));
            navTitle.setAlpha(frac);
            navBackdrop.setAlpha(frac);
            navHairline.setAlpha(frac);
            largeTitle.setAlpha(1f - frac * 0.65f);
        });

        return root;
    }

    // ==================== HERO MODULE STATUS CARD ====================

    private void refreshModuleStatusDesc() {
        if (this.statusDescView == null) {
            return;
        }
        boolean active = isModuleActive();
        String os = detectInstalledOriginOs();
        if (os.isEmpty()) {
            os = ConfigStore.prefs(this).getString(MediaBridgeProvider.KEY_LAST_HOOK_OS, "");
        }
        String subMsg;
        if (active) {
            if ("os7".equals(os)) {
                subMsg = t("LSPosed hooked \u2022 OriginOS 7", "LSPosed ho\u1ea1t \u0111\u1ed9ng \u2022 OriginOS 7");
            } else if ("os6".equals(os)) {
                subMsg = t("LSPosed hooked \u2022 OriginOS 6", "LSPosed ho\u1ea1t \u0111\u1ed9ng \u2022 OriginOS 6");
            } else if ("os5".equals(os)) {
                subMsg = t("LSPosed hooked \u2022 OriginOS 5", "LSPosed ho\u1ea1t \u0111\u1ed9ng \u2022 OriginOS 5");
            } else {
                subMsg = t("LSPosed hooked \u2022 Scope: Settings", "LSPosed ho\u1ea1t \u0111\u1ed9ng \u2022 C\u00e0i \u0111\u1eb7t h\u1ec7 th\u1ed1ng");
            }
        } else {
            subMsg = t("Enable in LSPosed for System Settings", "B\u1eadt trong LSPosed cho C\u00e0i \u0111\u1eb7t h\u1ec7 th\u1ed1ng");
        }
        this.statusDescView.setText(subMsg);
        this.statusDescView.setTextColor(active ? IosWidgets.COLOR_IOS_GREEN : IosWidgets.COLOR_IOS_RED);
    }

    private String detectInstalledOriginOs() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo("com.android.settings", 0);
            if (pi != null) {
                if (pi.versionName != null) {
                    String vn = pi.versionName.trim();
                    if (vn.startsWith("17.") || vn.equals("17")) return "os7";
                    if (vn.startsWith("16.") || vn.equals("16")) return "os6";
                    if (vn.startsWith("15.") || vn.equals("15")) return "os5";
                }
                if (pi.applicationInfo != null) {
                    int tSdk = pi.applicationInfo.targetSdkVersion;
                    if (tSdk >= 37) return "os7";
                    if (tSdk == 36) return "os6";
                    if (tSdk == 35) return "os5";
                }
            }
        } catch (Throwable ignored) {
        }
        if (Build.VERSION.SDK_INT >= 37) return "os7";
        if (Build.VERSION.SDK_INT == 36) return "os6";
        if (Build.VERSION.SDK_INT == 35) return "os5";
        return "";
    }

    private LinearLayout createModuleStatusCard(SharedPreferences sp) {
        boolean active = isModuleActive();
        String lastOs = sp.getString(MediaBridgeProvider.KEY_LAST_HOOK_OS, "");

        LinearLayout card = IosWidgets.createGroupedCard(this);

        // Header row with squircle status icon + OS badge
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setPadding(dp(16), dp(14), dp(16), dp(14));

        IosWidgets.IosIconBadge icon = new IosWidgets.IosIconBadge(
                this,
                active ? IosWidgets.ICON_CHECK : IosWidgets.ICON_ALERT,
                active ? IosWidgets.COLOR_IOS_GREEN : IosWidgets.COLOR_IOS_RED);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        iconLp.rightMargin = dp(13);
        topRow.addView(icon, iconLp);

        LinearLayout txtCol = new LinearLayout(this);
        txtCol.setOrientation(LinearLayout.VERTICAL);

        TextView statusTitle = new TextView(this);
        statusTitle.setText(active
                ? t("Module Active", "M\u00f4-\u0111un \u0111\u00e3 k\u00edch ho\u1ea1t")
                : t("Module Not Active", "M\u00f4-\u0111un ch\u01b0a k\u00edch ho\u1ea1t"));
        statusTitle.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        statusTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        statusTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        txtCol.addView(statusTitle);

        TextView desc = new TextView(this);
        desc.setTextColor(active ? IosWidgets.COLOR_IOS_GREEN : IosWidgets.COLOR_IOS_RED);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        desc.setPadding(0, dp(2), 0, 0);
        this.statusDescView = desc;
        refreshModuleStatusDesc();
        txtCol.addView(desc);

        topRow.addView(txtCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Version pill on right
        TextView verPill = new TextView(this);
        verPill.setText("v3.7.0");
        verPill.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        verPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        verPill.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        verPill.setPadding(dp(9), dp(4), dp(9), dp(4));
        GradientDrawable vpBg = new GradientDrawable();
        vpBg.setCornerRadius(dp(10));
        vpBg.setColor(IosWidgets.COLOR_CARD_ELEVATED);
        verPill.setBackground(vpBg);
        topRow.addView(verPill);

        card.addView(topRow);
        card.addView(IosWidgets.createHairline(this, 16));

        // Balanced Dual Action Buttons inside card
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView forceBtn = IosWidgets.createIosButton(
                this,
                t("Force Stop Settings", "Bu\u1ed9c d\u1eebng C\u00e0i \u0111\u1eb7t"),
                0x2AFF453A,
                IosWidgets.COLOR_IOS_RED,
                v -> forceStopSettings());
        TextView infoBtn = IosWidgets.createIosButton(
                this,
                t("Settings Info", "Th\u00f4ng tin C\u00e0i \u0111\u1eb7t"),
                IosWidgets.COLOR_CARD_ELEVATED,
                IosWidgets.COLOR_LABEL_PRIMARY,
                v -> openSettingsAppInfo());

        actionRow.addView(forceBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actionRow.addView(hSpacer(10));
        actionRow.addView(infoBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(actionRow);

        return card;
    }

    // ==================== LANGUAGE CARD ====================

    private LinearLayout createLanguageCard() {
        LinearLayout card = IosWidgets.createGroupedCard(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        card.setLayoutParams(lp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(11), dp(16), dp(8));

        IosWidgets.IosIconBadge globe = new IosWidgets.IosIconBadge(this, IosWidgets.ICON_GLOBE, IosWidgets.COLOR_IOS_BLUE);
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(dp(28), dp(28));
        gLp.rightMargin = dp(12);
        row.addView(globe, gLp);

        TextView lbl = new TextView(this);
        lbl.setText(t("Language", "Ng\u00f4n ng\u1eef"));
        lbl.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        row.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);

        LinearLayout segWrap = new LinearLayout(this);
        segWrap.setPadding(dp(16), dp(2), dp(16), dp(12));
        IosWidgets.IosSegmentedControl seg = new IosWidgets.IosSegmentedControl(
                this,
                new String[]{"English", "Ti\u1ebfng Vi\u1ec7t", "\u4e2d\u6587", "\u0420\u0443\u0441\u0441\u043a\u0438\u0439"},
                AppStrings.langToIndex(appLang),
                idx -> setLanguage(AppStrings.indexToLang(idx)));
        segWrap.addView(seg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(segWrap);
        return card;
    }

    // ==================== REAL-TIME LIVE ABOUT PHONE PREVIEW CARD ====================

    private LinearLayout createLivePreviewCard() {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        // Header toolbar with LIVE badge + Pin Top + Fullscreen buttons
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(14), dp(10), dp(12), dp(10));

        View liveDot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(IosWidgets.COLOR_IOS_GREEN);
        liveDot.setBackground(dotBg);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(8), dp(8));
        dLp.rightMargin = dp(7);
        bar.addView(liveDot, dLp);

        TextView lbl = new TextView(this);
        lbl.setText(t("Live Preview", "Xem tr\u01b0\u1edbc tr\u1ef1c ti\u1ebfp"));
        lbl.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        lbl.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        bar.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        pinToggleBtn = createMiniChipButton(
                t("Pin Top", "Ghim \u0111\u1ea7u trang"),
                0x280A84FF, IosWidgets.COLOR_IOS_BLUE,
                v -> togglePinLivePreview());
        bar.addView(pinToggleBtn);
        bar.addView(hSpacer(6));

        TextView fullBtn = createMiniChipButton(
                t("Fullscreen", "Ph\u00f3ng to"),
                IosWidgets.COLOR_CARD_ELEVATED, IosWidgets.COLOR_LABEL_PRIMARY,
                v -> showFullscreenLivePreview());
        bar.addView(fullBtn);
        card.addView(bar);
        card.addView(IosWidgets.createHairline(this, 0));

        // Phone bezel container holding the live AboutPhoneLivePreview
        livePreviewBezel = new FrameLayout(this);
        livePreviewBezel.setClipToOutline(true);
        final int bezelRadius = dp(20);
        livePreviewBezel.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), bezelRadius);
            }
        });
        GradientDrawable bezelFrame = new GradientDrawable();
        bezelFrame.setCornerRadius(bezelRadius);
        bezelFrame.setColor(0xFF0A0F1A);
        bezelFrame.setStroke(dp(1), 0x33FFFFFF);
        livePreviewBezel.setBackground(bezelFrame);

        liveAboutPreview = new AboutPhoneLivePreview(this, appLang, 0.72f);
        liveAboutPreview.setOnClickListener(v -> showFullscreenLivePreview());
        livePreviewBezel.addView(liveAboutPreview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        inlinePreviewHost = new FrameLayout(this);
        inlinePreviewHost.setPadding(dp(12), dp(12), dp(12), dp(12));
        inlinePreviewHost.addView(livePreviewBezel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(inlinePreviewHost);

        return card;
    }

    private TextView createMiniChipButton(String label, int bgColor, int textColor, View.OnClickListener l) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setPadding(dp(10), dp(5), dp(10), dp(5));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(10));
        gd.setColor(bgColor);
        tv.setBackground(gd);
        IosWidgets.attachTouchDim(tv);
        tv.setOnClickListener(l);
        return tv;
    }

    private void togglePinLivePreview() {
        if (livePreviewBezel == null || inlinePreviewHost == null || pinnedPreviewDock == null) return;
        isPreviewPinned = !isPreviewPinned;

        ViewGroup curParent = (ViewGroup) livePreviewBezel.getParent();
        if (curParent != null) {
            curParent.removeView(livePreviewBezel);
        }

        if (isPreviewPinned) {
            pinnedPreviewDock.removeAllViews();

            // Compact pinned header with Unpin + Fullscreen controls
            LinearLayout dockBar = new LinearLayout(this);
            dockBar.setOrientation(LinearLayout.HORIZONTAL);
            dockBar.setGravity(Gravity.CENTER_VERTICAL);
            dockBar.setPadding(dp(2), 0, dp(2), dp(6));

            TextView dLbl = new TextView(this);
            dLbl.setText(t("Live Preview (Pinned)", "Xem tr\u01b0\u1edbc tr\u1ef1c ti\u1ebfp (\u0110ang ghim)"));
            dLbl.setTextColor(IosWidgets.COLOR_IOS_GREEN);
            dLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            dLbl.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            dockBar.addView(dLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            dockBar.addView(createMiniChipButton(
                    t("Fullscreen", "Ph\u00f3ng to"),
                    IosWidgets.COLOR_CARD_ELEVATED, IosWidgets.COLOR_LABEL_PRIMARY,
                    v -> showFullscreenLivePreview()));
            dockBar.addView(hSpacer(6));
            dockBar.addView(createMiniChipButton(
                    t("Unpin", "B\u1ecf ghim"),
                    0x28FF453A, IosWidgets.COLOR_IOS_RED,
                    v -> togglePinLivePreview()));
            pinnedPreviewDock.addView(dockBar);

            ScrollView miniScroll = new ScrollView(this);
            miniScroll.setVerticalScrollBarEnabled(false);
            miniScroll.addView(livePreviewBezel, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            int dockH = Math.min(dp(310), (int) (getResources().getDisplayMetrics().heightPixels * 0.37f));
            pinnedPreviewDock.addView(miniScroll, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dockH));
            pinnedPreviewDock.addView(vSpacer(8));
            pinnedPreviewDock.addView(IosWidgets.createHairline(this, 0));
            pinnedPreviewDock.setVisibility(View.VISIBLE);

            inlinePreviewHost.setVisibility(View.GONE);
            if (pinToggleBtn != null) {
                pinToggleBtn.setText(t("Unpin", "B\u1ecf ghim"));
            }
            if (stickyNavTitle != null) stickyNavTitle.setAlpha(1f);
            if (stickyNavBackdrop != null) stickyNavBackdrop.setAlpha(1f);
            if (stickyNavHairline != null) stickyNavHairline.setAlpha(1f);
            if (mainScrollContent != null) {
                mainScrollContent.setPadding(dp(16), dp(10), dp(16), lastBottomInsetPx + dp(32));
            }
        } else {
            pinnedPreviewDock.removeAllViews();
            pinnedPreviewDock.setVisibility(View.GONE);
            inlinePreviewHost.setVisibility(View.VISIBLE);
            inlinePreviewHost.addView(livePreviewBezel, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (pinToggleBtn != null) {
                pinToggleBtn.setText(t("Pin Top", "Ghim \u0111\u1ea7u trang"));
            }
            if (mainScrollContent != null) {
                mainScrollContent.setPadding(dp(16), lastTopInsetPx + dp(56), dp(16), lastBottomInsetPx + dp(32));
            }
        }
        syncLiveAboutPreview();
    }

    private void showFullscreenLivePreview() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackgroundColor(Color.BLACK);
        RgbLogoEffect.disableVivoNightMode(wrap);

        final AboutPhoneLivePreview fullPreview = new AboutPhoneLivePreview(this, appLang, 1.0f);
        fullPreview.setContentInsets(lastTopInsetPx + dp(6), lastBottomInsetPx + dp(12));
        fullPreview.syncFromConfig(
                getTrimmed(etLogoText),
                getTrimmed(etSpecCpu),
                getTrimmed(etSpecRam),
                getTrimmed(etSpecStorage),
                getTrimmed(etSpecCompress),
                getTrimmed(etSpecChip),
                getTrimmed(etSpecBattery));
        wrap.addView(fullPreview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Floating iOS Close pill at top-right
        TextView closePill = createMiniChipButton(
                t("\u2715  Close", "\u2715  \u0110\u00f3ng"),
                0xC81C1C1E, Color.WHITE,
                v -> dlg.dismiss());
        FrameLayout.LayoutParams closeLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END);
        closeLp.topMargin = lastTopInsetPx + dp(10);
        closeLp.rightMargin = dp(14);
        wrap.addView(closePill, closeLp);

        dlg.setOnDismissListener(d -> fullPreview.releaseAllMedia());
        dlg.setContentView(wrap);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
            if (Build.VERSION.SDK_INT >= 30) {
                w.setDecorFitsSystemWindows(false);
                w.setStatusBarColor(Color.TRANSPARENT);
                w.setNavigationBarColor(Color.TRANSPARENT);
            }
        }
        dlg.show();
    }

    // ==================== BANNER MEDIA CARD ====================

    private LinearLayout createBannerMediaCard(SharedPreferences sp) {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        card.addView(IosWidgets.createCardHeaderRow(
                this,
                IosWidgets.ICON_MEDIA,
                IosWidgets.COLOR_IOS_BLUE,
                t("About Phone Banner", "\u1ea2nh / Video th\u1ebb Gi\u1edbi thi\u1ec7u"),
                t("Top header banner (OriginOS 5, 6 & 7)", "Bi\u1ec3u ng\u1eef \u0111\u1ea7u trang (OriginOS 5, 6 & 7)")));

        card.addView(IosWidgets.createHairline(this, 58));

        card.addView(createIosSwitchRow(
                t("Enable card media", "B\u1eadt \u1ea3nh / video th\u1ebb"),
                sp.getBoolean(ConfigStore.KEY_CARD_ENABLED, true),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_CARD_ENABLED, checked).apply()));

        card.addView(IosWidgets.createHairline(this, 16));

        // Status + Action Buttons block
        LinearLayout mediaBlock = new LinearLayout(this);
        mediaBlock.setOrientation(LinearLayout.VERTICAL);
        mediaBlock.setPadding(dp(16), dp(12), dp(16), dp(12));

        cardStatusText = createStatusChip();
        mediaBlock.addView(cardStatusText);

        LinearLayout pickRow = new LinearLayout(this);
        pickRow.setOrientation(LinearLayout.HORIZONTAL);
        pickRow.setPadding(0, dp(10), 0, dp(8));
        pickRow.addView(IosWidgets.createIosButton(
                this, t("Pick Video", "Ch\u1ecdn video"),
                IosWidgets.COLOR_IOS_BLUE, Color.WHITE,
                v -> pickMedia(REQ_PICK_CARD_VIDEO, "video/*")), weightLp());
        pickRow.addView(hSpacer(8));
        pickRow.addView(IosWidgets.createIosButton(
                this, t("Pick Image", "Ch\u1ecdn \u1ea3nh"),
                0x280A84FF, IosWidgets.COLOR_IOS_BLUE,
                v -> pickMedia(REQ_PICK_CARD_IMAGE, "image/*")), weightLp());
        mediaBlock.addView(pickRow);

        LinearLayout editRow = new LinearLayout(this);
        editRow.setOrientation(LinearLayout.HORIZONTAL);
        editRow.addView(IosWidgets.createIosButton(
                this, t("Crop & Rotate", "C\u1eaft & Xoay"),
                IosWidgets.COLOR_CARD_ELEVATED, IosWidgets.COLOR_LABEL_PRIMARY,
                v -> openEditor(true)), weightLp());
        editRow.addView(hSpacer(8));
        editRow.addView(IosWidgets.createIosButton(
                this, t("Clear", "X\u00f3a"),
                0x24FF453A, IosWidgets.COLOR_IOS_RED,
                v -> clearMedia(true)), weightLp());
        mediaBlock.addView(editRow);
        card.addView(mediaBlock);

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createIosSwitchRow(
                t("Mute card video", "T\u1eaft ti\u1ebfng video th\u1ebb"),
                sp.getBoolean(ConfigStore.KEY_CARD_MUTED, true),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_CARD_MUTED, checked).apply()));

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createIosSliderRow(
                t("Card volume", "\u00c2m l\u01b0\u1ee3ng video th\u1ebb"),
                "%", sp.getInt(ConfigStore.KEY_CARD_VOLUME, 60), 0, 100, IosWidgets.COLOR_IOS_BLUE,
                val -> sp.edit().putInt(ConfigStore.KEY_CARD_VOLUME, val).apply()));

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createIosSliderRow(
                t("Corner radius", "Bo g\u00f3c th\u1ebb"),
                "dp", sp.getInt(ConfigStore.KEY_CARD_CORNER_DP, 18), 0, 36, IosWidgets.COLOR_IOS_BLUE,
                val -> sp.edit().putInt(ConfigStore.KEY_CARD_CORNER_DP, val).apply()));

        return card;
    }

    // ==================== BACKGROUND MEDIA CARD ====================

    private LinearLayout createBackgroundMediaCard(SharedPreferences sp) {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        card.addView(IosWidgets.createCardHeaderRow(
                this,
                IosWidgets.ICON_WALLPAPER,
                IosWidgets.COLOR_IOS_PURPLE,
                t("Full-Screen Background", "H\u00ecnh n\u1ec1n to\u00e0n m\u00e0n h\u00ecnh"),
                t("Looping video or wallpaper behind About Phone", "Video l\u1eb7p ho\u1eb7c \u1ea3nh n\u1ec1n sau trang Gi\u1edbi thi\u1ec7u")));

        card.addView(IosWidgets.createHairline(this, 58));

        card.addView(createIosSwitchRow(
                t("Enable background media", "B\u1eadt \u1ea3nh / video n\u1ec1n"),
                sp.getBoolean(ConfigStore.KEY_BG_ENABLED, true),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_BG_ENABLED, checked).apply()));

        card.addView(IosWidgets.createHairline(this, 16));

        LinearLayout mediaBlock = new LinearLayout(this);
        mediaBlock.setOrientation(LinearLayout.VERTICAL);
        mediaBlock.setPadding(dp(16), dp(12), dp(16), dp(12));

        bgStatusText = createStatusChip();
        mediaBlock.addView(bgStatusText);

        LinearLayout pickRow = new LinearLayout(this);
        pickRow.setOrientation(LinearLayout.HORIZONTAL);
        pickRow.setPadding(0, dp(10), 0, dp(8));
        pickRow.addView(IosWidgets.createIosButton(
                this, t("Pick Video", "Ch\u1ecdn video"),
                IosWidgets.COLOR_IOS_PURPLE, Color.WHITE,
                v -> pickMedia(REQ_PICK_BG_VIDEO, "video/*")), weightLp());
        pickRow.addView(hSpacer(8));
        pickRow.addView(IosWidgets.createIosButton(
                this, t("Pick Image", "Ch\u1ecdn \u1ea3nh"),
                0x28BF5AF2, IosWidgets.COLOR_IOS_PURPLE,
                v -> pickMedia(REQ_PICK_BG_IMAGE, "image/*")), weightLp());
        mediaBlock.addView(pickRow);

        LinearLayout editRow = new LinearLayout(this);
        editRow.setOrientation(LinearLayout.HORIZONTAL);
        editRow.addView(IosWidgets.createIosButton(
                this, t("Crop & Rotate", "C\u1eaft & Xoay"),
                IosWidgets.COLOR_CARD_ELEVATED, IosWidgets.COLOR_LABEL_PRIMARY,
                v -> openEditor(false)), weightLp());
        editRow.addView(hSpacer(8));
        editRow.addView(IosWidgets.createIosButton(
                this, t("Clear", "X\u00f3a"),
                0x24FF453A, IosWidgets.COLOR_IOS_RED,
                v -> clearMedia(false)), weightLp());
        mediaBlock.addView(editRow);
        card.addView(mediaBlock);

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createIosSwitchRow(
                t("Mute background video", "T\u1eaft ti\u1ebfng video n\u1ec1n"),
                sp.getBoolean(ConfigStore.KEY_BG_MUTED, true),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_BG_MUTED, checked).apply()));

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createIosSliderRow(
                t("Background volume", "\u00c2m l\u01b0\u1ee3ng video n\u1ec1n"),
                "%", sp.getInt(ConfigStore.KEY_BG_VOLUME, 40), 0, 100, IosWidgets.COLOR_IOS_PURPLE,
                val -> sp.edit().putInt(ConfigStore.KEY_BG_VOLUME, val).apply()));

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createIosSliderRow(
                t("Dark scrim dim", "\u0110\u1ed9 t\u1ed1i l\u1edbp ph\u1ee7 n\u1ec1n"),
                "%", sp.getInt(ConfigStore.KEY_BG_DIM_ALPHA, 35), 0, 85, IosWidgets.COLOR_IOS_PURPLE,
                val -> sp.edit().putInt(ConfigStore.KEY_BG_DIM_ALPHA, val).apply()));

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createIosSliderRow(
                t("Info card opacity", "\u0110\u1ed9 m\u1edd th\u1ebb th\u00f4ng tin"),
                "%", sp.getInt(ConfigStore.KEY_BG_CARD_ALPHA, 75), 0, 100, IosWidgets.COLOR_IOS_PURPLE,
                val -> sp.edit().putInt(ConfigStore.KEY_BG_CARD_ALPHA, val).apply()));

        return card;
    }

    // ==================== DEVICE LOGO & EVOLUTION X LED CARD ====================

    private LinearLayout createDeviceLogoCard(SharedPreferences sp) {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        card.addView(IosWidgets.createCardHeaderRow(
                this,
                IosWidgets.ICON_SPARKLES,
                IosWidgets.COLOR_IOS_PINK,
                t("Device Logo & Evolution X LED", "Logo t\u00ean m\u00e1y & LED Evo X"),
                t("Custom text/PNG logo, RGB fill & white outline wave", "\u0110\u1ed5i ch\u1eef/PNG, m\u00e0u RGB & vi\u1ec1n LED tr\u1eafng ch\u1ea1y")));

        card.addView(IosWidgets.createHairline(this, 58));

        final IosWidgets.IosSwitch[] logoEnableHolder = new IosWidgets.IosSwitch[1];
        LinearLayout enableRow = createIosSwitchRowWithHolder(
                t("Enable custom logo / title", "B\u1eadt t\u00f9y ch\u1ec9nh logo / t\u00ean m\u00e1y"),
                sp.getBoolean(ConfigStore.KEY_LOGO_ENABLED, false),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_LOGO_ENABLED, checked).apply(),
                logoEnableHolder);
        this.logoEnableSwitch = logoEnableHolder[0];
        card.addView(enableRow);
        card.addView(IosWidgets.createHairline(this, 16));

        // Mode Segmented Control
        String curMode = sp.getString(ConfigStore.KEY_LOGO_MODE, ConfigStore.LOGO_MODE_TEXT);
        final boolean[] isImgModeState = new boolean[]{ConfigStore.LOGO_MODE_IMAGE.equals(curMode)};

        final LinearLayout textPanel = new LinearLayout(this);
        textPanel.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout imagePanel = new LinearLayout(this);
        imagePanel.setOrientation(LinearLayout.VERTICAL);

        final Runnable[] refreshPreviewHolder = new Runnable[1];

        LinearLayout segWrap = new LinearLayout(this);
        segWrap.setPadding(dp(16), dp(12), dp(16), dp(8));
        IosWidgets.IosSegmentedControl modeSeg = new IosWidgets.IosSegmentedControl(
                this,
                new String[]{t("Text Logo", "Ch\u1ebf \u0111\u1ed9 ch\u1eef"), t("PNG Image", "\u1ea2nh PNG")},
                isImgModeState[0] ? 1 : 0,
                idx -> {
                    boolean img = (idx == 1);
                    isImgModeState[0] = img;
                    sp.edit().putString(ConfigStore.KEY_LOGO_MODE,
                            img ? ConfigStore.LOGO_MODE_IMAGE : ConfigStore.LOGO_MODE_TEXT).apply();
                    textPanel.setVisibility(img ? View.GONE : View.VISIBLE);
                    imagePanel.setVisibility(img ? View.VISIBLE : View.GONE);
                    if (refreshPreviewHolder[0] != null) refreshPreviewHolder[0].run();
                });
        segWrap.addView(modeSeg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(segWrap);

        // Text Mode Panel
        final String defaultModelSuffix = RgbLogoEffect.detectDefaultModelSuffix();
        final Drawable stockBrandDrawable = RgbLogoEffect.loadStockBrandDrawable(this, dp(22));
        final int brandGapPx = dp(8);

        etLogoText = addIosGroupedInput(textPanel,
                t("Model text (next to logo)", "Ch\u1eef t\u00ean m\u00e1y (k\u1ebf b\u00ean logo)"),
                t("e.g. ", "VD: ") + defaultModelSuffix + t("  or  13 Ultra", "  ho\u1eb7c  13 Ultra"),
                sp.getString(ConfigStore.KEY_LOGO_TEXT, ""));
        textPanel.addView(IosWidgets.createHairline(this, 16));

        final IosWidgets.IosSwitch[] hideBrandHolder = new IosWidgets.IosSwitch[1];
        boolean initHideBrand = sp.getBoolean(ConfigStore.KEY_LOGO_HIDE_BRAND, false);
        textPanel.addView(createIosSwitchRowWithHolder(
                t("Hide stock brand icon (iQOO / vivo)", "\u1ea8n logo h\u00e3ng g\u1ed1c (iQOO / vivo)"),
                initHideBrand,
                checked -> {
                    sp.edit().putBoolean(ConfigStore.KEY_LOGO_HIDE_BRAND, checked).apply();
                    if (refreshPreviewHolder[0] != null) refreshPreviewHolder[0].run();
                },
                hideBrandHolder));

        // Image Mode Panel — Dual PNG Slots (Brand Logo PNG + Model Text PNG)
        LinearLayout brandImgBox = new LinearLayout(this);
        brandImgBox.setOrientation(LinearLayout.VERTICAL);
        brandImgBox.setPadding(dp(16), dp(6), dp(16), dp(12));

        TextView brandSlotLbl = new TextView(this);
        brandSlotLbl.setText(t("1. Brand Logo PNG (iQOO / vivo slot)", "1. \u1ea2nh Logo h\u00e3ng PNG (v\u1ecb tr\u00ed iQOO)"));
        brandSlotLbl.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        brandSlotLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        brandSlotLbl.setPadding(0, 0, 0, dp(6));
        brandImgBox.addView(brandSlotLbl);

        logoBrandStatusText = createStatusChip();
        brandImgBox.addView(logoBrandStatusText);

        LinearLayout brandImgBtnRow = new LinearLayout(this);
        brandImgBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        brandImgBtnRow.setPadding(0, dp(9), 0, 0);
        brandImgBtnRow.addView(IosWidgets.createIosButton(
                this, t("Pick Brand PNG", "Ch\u1ecdn \u1ea3nh Logo h\u00e3ng"),
                IosWidgets.COLOR_IOS_PINK, Color.WHITE,
                v -> pickMedia(REQ_PICK_LOGO_BRAND_IMAGE, "image/*")), weightLp());
        brandImgBtnRow.addView(hSpacer(8));
        brandImgBtnRow.addView(IosWidgets.createIosButton(
                this, t("Clear", "X\u00f3a"),
                0x24FF453A, IosWidgets.COLOR_IOS_RED,
                v -> clearBrandLogoImage()), weightLp());
        brandImgBox.addView(brandImgBtnRow);
        imagePanel.addView(brandImgBox);

        imagePanel.addView(IosWidgets.createHairline(this, 16));

        LinearLayout textImgBox = new LinearLayout(this);
        textImgBox.setOrientation(LinearLayout.VERTICAL);
        textImgBox.setPadding(dp(16), dp(10), dp(16), dp(12));

        TextView textSlotLbl = new TextView(this);
        textSlotLbl.setText(t("2. Model Text PNG", "2. \u1ea2nh Ch\u1eef k\u1ebf b\u00ean PNG") + " (" + defaultModelSuffix + ")");
        textSlotLbl.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        textSlotLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        textSlotLbl.setPadding(0, 0, 0, dp(6));
        textImgBox.addView(textSlotLbl);

        logoStatusText = createStatusChip();
        textImgBox.addView(logoStatusText);

        LinearLayout imgBtnRow = new LinearLayout(this);
        imgBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        imgBtnRow.setPadding(0, dp(9), 0, 0);
        imgBtnRow.addView(IosWidgets.createIosButton(
                this, t("Pick Text PNG", "Ch\u1ecdn \u1ea3nh Ch\u1eef"),
                IosWidgets.COLOR_IOS_BLUE, Color.WHITE,
                v -> pickMedia(REQ_PICK_LOGO_IMAGE, "image/*")), weightLp());
        imgBtnRow.addView(hSpacer(8));
        imgBtnRow.addView(IosWidgets.createIosButton(
                this, t("Clear", "X\u00f3a"),
                0x24FF453A, IosWidgets.COLOR_IOS_RED,
                v -> clearLogoImage()), weightLp());
        textImgBox.addView(imgBtnRow);
        imagePanel.addView(textImgBox);

        imagePanel.addView(IosWidgets.createHairline(this, 16));

        final int[] logoHeightDpState = new int[]{Math.max(24, Math.min(96, sp.getInt(ConfigStore.KEY_LOGO_HEIGHT_DP, 44)))};
        imagePanel.addView(createIosSliderRow(
                t("Logo height", "Chi\u1ec1u cao logo"),
                "dp", logoHeightDpState[0], 24, 96, IosWidgets.COLOR_IOS_PINK,
                val -> {
                    logoHeightDpState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_LOGO_HEIGHT_DP, val).apply();
                    if (previewPngLogoView != null) {
                        ViewGroup.LayoutParams lp = previewPngLogoView.getLayoutParams();
                        if (lp != null) {
                            lp.height = dp(val);
                            previewPngLogoView.setLayoutParams(lp);
                        }
                    }
                }));

        textPanel.setVisibility(isImgModeState[0] ? View.GONE : View.VISIBLE);
        imagePanel.setVisibility(isImgModeState[0] ? View.VISIBLE : View.GONE);
        card.addView(textPanel);
        card.addView(imagePanel);

        // ===== Separated Brand Logo RGB (iQOO) + Model Text RGB (Z9 Turbo) + White Outline =====
        card.addView(IosWidgets.createHairline(this, 16));

        boolean legacyRgbOn = sp.getBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, false);
        int legacyStyle = sp.getInt(ConfigStore.KEY_LOGO_RGB_STYLE, RgbLogoEffect.STYLE_RAINBOW);
        int legacySpeed = sp.getInt(ConfigStore.KEY_LOGO_RGB_SPEED, 5);
        int legacyGlow = sp.getInt(ConfigStore.KEY_LOGO_RGB_GLOW, 65);

        final boolean[] brandRgbOn = new boolean[]{sp.getBoolean(ConfigStore.KEY_BRAND_RGB_ENABLED, legacyRgbOn)};
        final int[] brandStyleState = new int[]{sp.getInt(ConfigStore.KEY_BRAND_RGB_STYLE, legacyStyle)};
        final int[] brandSpeedState = new int[]{sp.getInt(ConfigStore.KEY_BRAND_RGB_SPEED, legacySpeed)};
        final int[] brandGlowState = new int[]{sp.getInt(ConfigStore.KEY_BRAND_RGB_GLOW, legacyGlow)};

        final boolean[] textRgbOn = new boolean[]{sp.getBoolean(ConfigStore.KEY_TEXT_RGB_ENABLED, legacyRgbOn)};
        final int[] textStyleState = new int[]{sp.getInt(ConfigStore.KEY_TEXT_RGB_STYLE, legacyStyle)};
        final int[] textSpeedState = new int[]{sp.getInt(ConfigStore.KEY_TEXT_RGB_SPEED, legacySpeed)};
        final int[] textGlowState = new int[]{sp.getInt(ConfigStore.KEY_TEXT_RGB_GLOW, legacyGlow)};

        final boolean[] outlineOnState = new boolean[]{sp.getBoolean(ConfigStore.KEY_LOGO_WHITE_OUTLINE, false)};
        final int[] outlineSpeedState = new int[]{sp.getInt(ConfigStore.KEY_LOGO_OUTLINE_SPEED, legacySpeed)};
        final int[] outlineGlowState = new int[]{sp.getInt(ConfigStore.KEY_LOGO_OUTLINE_GLOW, sp.getInt(ConfigStore.KEY_LOGO_RGB_GLOW, 70))};

        final IosWidgets.IosSwitch[] brandRgbSwHolder = new IosWidgets.IosSwitch[1];
        final IosWidgets.IosSwitch[] textRgbSwHolder = new IosWidgets.IosSwitch[1];
        final IosWidgets.IosSwitch[] whiteOutlineHolder = new IosWidgets.IosSwitch[1];

        // Live OLED Preview Stage showing REAL stock iQOO/vivo + Text OR Dual PNGs!
        FrameLayout previewBox = new FrameLayout(this);
        previewBox.setPadding(dp(12), dp(14), dp(12), dp(14));
        GradientDrawable prevBg = new GradientDrawable();
        prevBg.setCornerRadius(dp(14));
        prevBg.setColor(0xFF0E0E10);
        prevBg.setStroke(Math.max(1, dp(1) / 2), 0x22FFFFFF);
        previewBox.setBackground(prevBg);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prevLp.setMargins(dp(16), dp(12), dp(16), dp(8));

        String initText = getTrimmed(etLogoText);
        String initModelShown = initText.isEmpty() ? defaultModelSuffix : initText;

        final RgbLogoEffect.HollowTraceTextView previewLogoView = new RgbLogoEffect.HollowTraceTextView(
                this,
                initModelShown,
                TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 24f, getResources().getDisplayMetrics()),
                Typeface.create("sans-serif-medium", Typeface.BOLD),
                initHideBrand ? null : stockBrandDrawable,
                initHideBrand ? 0 : brandGapPx,
                brandRgbOn[0], brandStyleState[0], brandSpeedState[0], brandGlowState[0],
                textRgbOn[0], textStyleState[0], textSpeedState[0], textGlowState[0],
                outlineOnState[0], outlineSpeedState[0], outlineGlowState[0]);
        previewLogoView.setHorizontalGravity(Gravity.CENTER_HORIZONTAL);
        previewBox.addView(previewLogoView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        previewPngLogoView = new RgbLogoEffect.RgbLogoImageView(
                this,
                brandRgbOn[0], brandStyleState[0], brandSpeedState[0], brandGlowState[0],
                textRgbOn[0], textStyleState[0], textSpeedState[0], textGlowState[0],
                outlineOnState[0], outlineSpeedState[0], outlineGlowState[0]);
        previewPngLogoView.setHorizontalGravity(Gravity.CENTER_HORIZONTAL);
        previewBox.addView(previewPngLogoView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(logoHeightDpState[0]), Gravity.CENTER));

        previewPngPlaceholder = new TextView(this);
        previewPngPlaceholder.setText(t(
                "Pick Brand PNG and/or Model Text PNG above",
                "Ch\u1ecdn \u1ea3nh Logo h\u00e3ng v\u00e0/ho\u1eb7c \u1ea3nh Ch\u1eef \u1edf tr\u00ean"));
        previewPngPlaceholder.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        previewPngPlaceholder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        previewPngPlaceholder.setGravity(Gravity.CENTER);
        previewPngPlaceholder.setPadding(0, dp(10), 0, dp(10));
        previewBox.addView(previewPngPlaceholder, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        card.addView(previewBox, prevLp);

        final boolean[] lastBrandHidden = new boolean[]{initHideBrand};
        final Runnable refreshPreview = () -> {
            boolean imgModeNow = isImgModeState[0];
            if (imgModeNow) {
                previewLogoView.setVisibility(View.GONE);
                boolean hasAnyPng = ConfigStore.hasLogoBrandImage(this) || ConfigStore.hasLogoImage(this);
                previewPngLogoView.setVisibility(hasAnyPng ? View.VISIBLE : View.GONE);
                previewPngPlaceholder.setVisibility(hasAnyPng ? View.GONE : View.VISIBLE);
                if (hasAnyPng) {
                    previewPngLogoView.updateDualRgbConfig(
                            brandRgbOn[0], brandStyleState[0], brandSpeedState[0], brandGlowState[0],
                            textRgbOn[0], textStyleState[0], textSpeedState[0], textGlowState[0],
                            outlineOnState[0], outlineSpeedState[0], outlineGlowState[0]);
                }
            } else {
                previewPngLogoView.setVisibility(View.GONE);
                previewPngPlaceholder.setVisibility(View.GONE);
                previewLogoView.setVisibility(View.VISIBLE);
                String txt = getTrimmed(etLogoText);
                String shown = txt.isEmpty() ? defaultModelSuffix : txt;
                previewLogoView.setText(shown);
                boolean hideNow = hideBrandHolder[0] != null && hideBrandHolder[0].isChecked();
                if (hideNow != lastBrandHidden[0]) {
                    lastBrandHidden[0] = hideNow;
                    previewLogoView.setBrandDrawable(hideNow ? null : stockBrandDrawable, hideNow ? 0 : brandGapPx);
                }
                previewLogoView.updateDualConfig(
                        brandRgbOn[0], brandStyleState[0], brandSpeedState[0], brandGlowState[0],
                        textRgbOn[0], textStyleState[0], textSpeedState[0], textGlowState[0],
                        outlineOnState[0], outlineSpeedState[0], outlineGlowState[0]);
            }
        };
        refreshPreviewHolder[0] = refreshPreview;
        this.refreshLogoPreviewRunnable = refreshPreview;
        reloadPngPreviewBitmaps();

        etLogoText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String txt = getTrimmed(etLogoText);
                previewLogoView.setText(txt.isEmpty() ? defaultModelSuffix : txt);
            }
        });

        // === Channel 1: Stock Brand Logo RGB (iQOO / vivo) ===
        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createLogoChannelSection(
                IosWidgets.ICON_SPARKLES, IosWidgets.COLOR_IOS_PINK,
                t("Brand Logo RGB (iQOO / vivo)", "M\u00e0u RGB Logo h\u00e3ng (iQOO / vivo)"),
                brandRgbOn[0], brandRgbSwHolder,
                isChecked -> {
                    brandRgbOn[0] = isChecked;
                    sp.edit().putBoolean(ConfigStore.KEY_BRAND_RGB_ENABLED, isChecked)
                            .putBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, isChecked || textRgbOn[0]).apply();
                    if (isChecked && logoEnableHolder[0] != null && !logoEnableHolder[0].isChecked()) {
                        logoEnableHolder[0].setChecked(true);
                    }
                    refreshPreview.run();
                },
                brandStyleState[0],
                styleIdx -> {
                    brandStyleState[0] = styleIdx;
                    sp.edit().putInt(ConfigStore.KEY_BRAND_RGB_STYLE, styleIdx).apply();
                    if (styleIdx == RgbLogoEffect.STYLE_HOLLOW_WHITE
                            && whiteOutlineHolder[0] != null && !whiteOutlineHolder[0].isChecked()) {
                        whiteOutlineHolder[0].setChecked(true);
                    }
                    refreshPreview.run();
                },
                t("Brand logo speed", "T\u1ed1c \u0111\u1ed9 LED logo h\u00e3ng"), brandSpeedState[0],
                val -> {
                    brandSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BRAND_RGB_SPEED, val).apply();
                    refreshPreview.run();
                },
                t("Brand logo glow", "\u0110\u1ed9 s\u00e1ng LED logo h\u00e3ng"), brandGlowState[0],
                val -> {
                    brandGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BRAND_RGB_GLOW, val).apply();
                    refreshPreview.run();
                }));

        // === Channel 2: Model Text RGB (e.g. Z9 Turbo) ===
        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createLogoChannelSection(
                IosWidgets.ICON_LAYER_TEXT, IosWidgets.COLOR_IOS_BLUE,
                t("Model Text RGB", "M\u00e0u RGB Ch\u1eef k\u1ebf b\u00ean") + " (" + defaultModelSuffix + ")",
                textRgbOn[0], textRgbSwHolder,
                isChecked -> {
                    textRgbOn[0] = isChecked;
                    sp.edit().putBoolean(ConfigStore.KEY_TEXT_RGB_ENABLED, isChecked)
                            .putBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, isChecked || brandRgbOn[0]).apply();
                    if (isChecked && logoEnableHolder[0] != null && !logoEnableHolder[0].isChecked()) {
                        logoEnableHolder[0].setChecked(true);
                    }
                    refreshPreview.run();
                },
                textStyleState[0],
                styleIdx -> {
                    textStyleState[0] = styleIdx;
                    sp.edit().putInt(ConfigStore.KEY_TEXT_RGB_STYLE, styleIdx).apply();
                    if (styleIdx == RgbLogoEffect.STYLE_HOLLOW_WHITE
                            && whiteOutlineHolder[0] != null && !whiteOutlineHolder[0].isChecked()) {
                        whiteOutlineHolder[0].setChecked(true);
                    }
                    refreshPreview.run();
                },
                t("Model text speed", "T\u1ed1c \u0111\u1ed9 LED ch\u1eef"), textSpeedState[0],
                val -> {
                    textSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_TEXT_RGB_SPEED, val).apply();
                    refreshPreview.run();
                },
                t("Model text glow", "\u0110\u1ed9 s\u00e1ng LED ch\u1eef"), textGlowState[0],
                val -> {
                    textGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_TEXT_RGB_GLOW, val).apply();
                    refreshPreview.run();
                }));

        // === Channel 3: Independent White LED Outline Wave ===
        card.addView(IosWidgets.createHairline(this, 16));
        final LinearLayout outlineBody = new LinearLayout(this);
        outlineBody.setOrientation(LinearLayout.VERTICAL);
        outlineBody.setVisibility(outlineOnState[0] ? View.VISIBLE : View.GONE);

        LinearLayout outlineHeader = new LinearLayout(this);
        outlineHeader.setOrientation(LinearLayout.HORIZONTAL);
        outlineHeader.setGravity(Gravity.CENTER_VERTICAL);
        outlineHeader.setPadding(dp(16), dp(12), dp(16), dp(12));

        IosWidgets.IosIconBadge outlineBadge = new IosWidgets.IosIconBadge(this, IosWidgets.ICON_LAYER_BORDER, 0xFF636366);
        LinearLayout.LayoutParams obLp = new LinearLayout.LayoutParams(dp(26), dp(26));
        obLp.rightMargin = dp(11);
        outlineHeader.addView(outlineBadge, obLp);

        TextView outlineTitle = new TextView(this);
        outlineTitle.setText(t("White LED outline beam", "Vi\u1ec1n LED tr\u1eafng ch\u1ea1y"));
        outlineTitle.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        outlineTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        outlineTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        outlineHeader.addView(outlineTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        IosWidgets.IosSwitch outlineSw = new IosWidgets.IosSwitch(this);
        outlineSw.setCheckedSilent(outlineOnState[0]);
        outlineSw.setOnCheckedChangeListener((b, isChecked) -> {
            outlineOnState[0] = isChecked;
            outlineBody.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            sp.edit().putBoolean(ConfigStore.KEY_LOGO_WHITE_OUTLINE, isChecked).apply();
            if (isChecked && logoEnableHolder[0] != null && !logoEnableHolder[0].isChecked()) {
                logoEnableHolder[0].setChecked(true);
            }
            refreshPreview.run();
        });
        whiteOutlineHolder[0] = outlineSw;
        outlineHeader.addView(outlineSw);
        card.addView(outlineHeader);

        outlineBody.addView(createIosSliderRow(
                t("Outline LED speed", "T\u1ed1c \u0111\u1ed9 LED vi\u1ec1n"),
                "x", outlineSpeedState[0], 1, 10, Color.WHITE,
                val -> {
                    outlineSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_LOGO_OUTLINE_SPEED, val).apply();
                    refreshPreview.run();
                }));
        outlineBody.addView(createIosSliderRow(
                t("Outline LED glow", "\u0110\u1ed9 s\u00e1ng LED vi\u1ec1n"),
                "%", outlineGlowState[0], 0, 100, Color.WHITE,
                val -> {
                    outlineGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_LOGO_OUTLINE_GLOW, val).apply();
                    refreshPreview.run();
                }));
        card.addView(outlineBody);

        previewBox.post(refreshPreview);

        card.addView(IosWidgets.createHairline(this, 16));

        // Bottom Save & Reset buttons
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setPadding(dp(14), dp(12), dp(14), dp(12));
        actionRow.addView(IosWidgets.createIosButton(
                this, t("Save Logo", "L\u01b0u logo"),
                IosWidgets.COLOR_IOS_BLUE, Color.WHITE,
                v -> {
                    boolean active = !getTrimmed(etLogoText).isEmpty()
                            || (hideBrandHolder[0] != null && hideBrandHolder[0].isChecked())
                            || brandRgbOn[0]
                            || textRgbOn[0]
                            || outlineOnState[0]
                            || ConfigStore.hasLogoImage(this)
                            || ConfigStore.hasLogoBrandImage(this);
                    if (active && logoEnableHolder[0] != null && !logoEnableHolder[0].isChecked()) {
                        logoEnableHolder[0].setChecked(true);
                    }
                    saveSpecsToPrefs(false);
                    Toast.makeText(
                            this,
                            t("Device logo & LED effects saved \u2014 tap Apply to restart Settings",
                                    "\u0110\u00e3 l\u01b0u logo & hi\u1ec7u \u1ee9ng LED \u2014 nh\u1ea5n \u00c1p d\u1ee5ng \u0111\u1ec3 kh\u1edfi \u0111\u1ed9ng l\u1ea1i C\u00e0i \u0111\u1eb7t"),
                            Toast.LENGTH_LONG).show();
                }), weightLp());
        actionRow.addView(hSpacer(10));
        actionRow.addView(IosWidgets.createIosButton(
                this, t("Reset", "Kh\u00f4i ph\u1ee5c g\u1ed1c"),
                IosWidgets.COLOR_CARD_ELEVATED, IosWidgets.COLOR_LABEL_PRIMARY,
                v -> resetDeviceLogo(
                        logoEnableHolder[0], hideBrandHolder[0],
                        brandRgbSwHolder[0], textRgbSwHolder[0], whiteOutlineHolder[0])),
                weightLp());
        card.addView(actionRow);

        return card;
    }

    private View createLogoChannelSection(
            int iconType, int accentColor, String title,
            boolean initialEnabled, IosWidgets.IosSwitch[] swHolder, BoolCallback onToggle,
            int initialStyle, IntCallback onStyle,
            String speedLabel, int initialSpeed, IntCallback onSpeed,
            String glowLabel, int initialGlow, IntCallback onGlow) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(initialEnabled ? View.VISIBLE : View.GONE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(12), dp(16), dp(12));

        IosWidgets.IosIconBadge badge = new IosWidgets.IosIconBadge(this, iconType, accentColor);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(26), dp(26));
        bLp.rightMargin = dp(11);
        header.addView(badge, bLp);

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        header.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        IosWidgets.IosSwitch sw = new IosWidgets.IosSwitch(this);
        sw.setCheckedSilent(initialEnabled);
        sw.setOnCheckedChangeListener((b, isChecked) -> {
            body.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            onToggle.onChanged(isChecked);
        });
        if (swHolder != null && swHolder.length > 0) {
            swHolder[0] = sw;
        }
        header.addView(sw);
        box.addView(header);

        LinearLayout segWrap = new LinearLayout(this);
        segWrap.setPadding(dp(16), dp(2), dp(16), dp(6));
        IosWidgets.IosSegmentedControl seg = new IosWidgets.IosSegmentedControl(
                this,
                new String[]{
                        t("Evo X", "C\u1ea7u v\u1ed3ng"),
                        t("Cyber", "Neon"),
                        t("Fire", "L\u1eeda"),
                        t("Hollow", "R\u1ed7ng")
                },
                initialStyle,
                onStyle::onChanged);
        segWrap.addView(seg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(segWrap);

        body.addView(createIosSliderRow(speedLabel, "x", initialSpeed, 1, 10, accentColor, onSpeed));
        body.addView(createIosSliderRow(glowLabel, "%", initialGlow, 0, 100, accentColor, onGlow));
        box.addView(body);
        return box;
    }

    // ==================== CUSTOM PHONE SPECS CARD ====================

    private LinearLayout createPhoneSpecsCard(SharedPreferences sp) {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        card.addView(IosWidgets.createCardHeaderRow(
                this,
                IosWidgets.ICON_CPU,
                IosWidgets.COLOR_IOS_ORANGE,
                t("Custom Phone Specs", "T\u00f9y ch\u1ec9nh th\u00f4ng s\u1ed1 \u0111i\u1ec7n tho\u1ea1i"),
                t("All 6 hardware fields on OriginOS 5, 6 & 7", "H\u1ed7 tr\u1ee3 \u0111\u1ea7y \u0111\u1ee7 6/6 m\u1ee5c th\u00f4ng s\u1ed1")));

        card.addView(IosWidgets.createHairline(this, 58));

        final IosWidgets.IosSwitch[] enableHolder = new IosWidgets.IosSwitch[1];
        card.addView(createIosSwitchRowWithHolder(
                t("Enable custom specs", "B\u1eadt t\u00f9y ch\u1ec9nh th\u00f4ng s\u1ed1"),
                sp.getBoolean(ConfigStore.KEY_SPECS_ENABLED, false),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_SPECS_ENABLED, checked).apply(),
                enableHolder));

        card.addView(IosWidgets.createHairline(this, 16));
        etSpecCpu = addIosGroupedInput(card,
                t("Processor", "B\u1ed9 x\u1eed l\u00fd"),
                t("e.g. 4.32 GHz Snapdragon\u00AE 8 Elite", "VD: 4,32 GHz Snapdragon\u00AE 8 Elite"),
                sp.getString(ConfigStore.KEY_SPECS_CPU, ""));

        card.addView(IosWidgets.createHairline(this, 16));
        etSpecRam = addIosGroupedInput(card,
                "RAM",
                t("e.g. 16 GB", "VD: 16 GB"),
                sp.getString(ConfigStore.KEY_SPECS_RAM, ""));

        card.addView(IosWidgets.createHairline(this, 16));
        etSpecStorage = addIosGroupedInput(card,
                t("Phone storage", "B\u1ed9 nh\u1edb \u0111i\u1ec7n tho\u1ea1i"),
                t("e.g. 512 GB", "VD: 512 GB"),
                sp.getString(ConfigStore.KEY_SPECS_STORAGE, ""));

        card.addView(IosWidgets.createHairline(this, 16));
        etSpecCompress = addIosGroupedInput(card,
                t("Storage compression", "N\u00e9n l\u01b0u tr\u1eef"),
                t("e.g. 50 GB", "VD: 50 GB"),
                sp.getString(ConfigStore.KEY_SPECS_COMPRESS, ""));

        card.addView(IosWidgets.createHairline(this, 16));
        etSpecChip = addIosGroupedInput(card,
                "Chip",
                t("e.g. Supercomputing Chip Q2", "VD: Chip th\u1ec3 thao \u0111i\u1ec7n t\u1eed Q2"),
                sp.getString(ConfigStore.KEY_SPECS_CHIP, ""));

        card.addView(IosWidgets.createHairline(this, 16));
        etSpecBattery = addIosGroupedInput(card,
                t("Battery capacity", "Dung l\u01b0\u1ee3ng pin"),
                t("e.g. 7000 mAh", "VD: 7000 mAh"),
                sp.getString(ConfigStore.KEY_SPECS_BATTERY, ""));

        card.addView(IosWidgets.createHairline(this, 16));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(dp(14), dp(12), dp(14), dp(12));
        btnRow.addView(IosWidgets.createIosButton(
                this, t("Save Specs", "L\u01b0u th\u00f4ng s\u1ed1"),
                IosWidgets.COLOR_IOS_BLUE, Color.WHITE,
                v -> {
                    if (hasAnySpecText() && enableHolder[0] != null && !enableHolder[0].isChecked()) {
                        enableHolder[0].setChecked(true);
                    }
                    saveSpecsToPrefs(true);
                }), weightLp());
        btnRow.addView(hSpacer(10));
        btnRow.addView(IosWidgets.createIosButton(
                this, t("Reset All", "Kh\u00f4i ph\u1ee5c g\u1ed1c"),
                IosWidgets.COLOR_CARD_ELEVATED, IosWidgets.COLOR_LABEL_PRIMARY,
                v -> resetSpecs(enableHolder[0])), weightLp());
        card.addView(btnRow);

        return card;
    }

    // ==================== VIVO ACCOUNT CARD RGB (3 INDEPENDENT LAYERS) ====================

    private LinearLayout createAccountCardRgbCard(SharedPreferences sp) {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        card.addView(IosWidgets.createCardHeaderRow(
                this,
                IosWidgets.ICON_PERSON,
                IosWidgets.COLOR_IOS_INDIGO,
                t("Vivo Account Card RGB", "Th\u1ebb T\u00e0i kho\u1ea3n vivo RGB"),
                t("Independent Background, Border & Name LED", "T\u00e1ch ri\u00eang LED N\u1ec1n, Vi\u1ec1n v\u00e0 T\u00ean t\u00e0i kho\u1ea3n")));

        card.addView(IosWidgets.createHairline(this, 58));

        boolean initMaster = sp.getBoolean(ConfigStore.KEY_ACC_RGB_ENABLED, false);
        final boolean[] bgOnState = new boolean[]{sp.getBoolean(ConfigStore.KEY_ACC_BG_ENABLED, false)};
        final int[] bgStyleState = new int[]{sp.getInt(ConfigStore.KEY_ACC_BG_STYLE, 0)};
        final int[] bgSpeedState = new int[]{sp.getInt(ConfigStore.KEY_ACC_BG_SPEED, 5)};
        final int[] bgAlphaState = new int[]{sp.getInt(ConfigStore.KEY_ACC_BG_ALPHA, 55)};

        final boolean[] borderOnState = new boolean[]{sp.getBoolean(ConfigStore.KEY_ACC_BORDER_ENABLED, true)};
        final int[] borderStyleState = new int[]{sp.getInt(ConfigStore.KEY_ACC_BORDER_STYLE, 0)};
        final int[] borderSpeedState = new int[]{sp.getInt(ConfigStore.KEY_ACC_BORDER_SPEED, 5)};
        final int[] borderGlowState = new int[]{sp.getInt(ConfigStore.KEY_ACC_BORDER_GLOW, 80)};

        final boolean[] nameOnState = new boolean[]{sp.getBoolean(ConfigStore.KEY_ACC_NAME_ENABLED, false)};
        final int[] nameStyleState = new int[]{sp.getInt(ConfigStore.KEY_ACC_NAME_STYLE, 0)};
        final int[] nameSpeedState = new int[]{sp.getInt(ConfigStore.KEY_ACC_NAME_SPEED, 5)};
        final int[] nameGlowState = new int[]{sp.getInt(ConfigStore.KEY_ACC_NAME_GLOW, 65)};

        final LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);

        // Live Settings Vivo Account Card Preview
        final LinearLayout previewCard = new LinearLayout(this);
        previewCard.setOrientation(LinearLayout.HORIZONTAL);
        previewCard.setGravity(Gravity.CENTER_VERTICAL);
        previewCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prevLp.setMargins(dp(14), dp(12), dp(14), dp(10));

        TextView avatarBadge = new TextView(this);
        avatarBadge.setText("V");
        avatarBadge.setTextColor(Color.WHITE);
        avatarBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        avatarBadge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        avatarBadge.setGravity(Gravity.CENTER);
        GradientDrawable avBg = new GradientDrawable();
        avBg.setShape(GradientDrawable.OVAL);
        avBg.setColor(IosWidgets.COLOR_IOS_BLUE);
        avatarBadge.setBackground(avBg);
        LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        avLp.rightMargin = dp(12);
        previewCard.addView(avatarBadge, avLp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        final TextView accNameTv = new TextView(this);
        accNameTv.setText("huyzxr");
        accNameTv.setTextColor(Color.WHITE);
        accNameTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        accNameTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        textCol.addView(accNameTv);

        TextView accSubTv = new TextView(this);
        accSubTv.setText(t("vivo Account, vivo Cloud, Find My...", "T\u00e0i kho\u1ea3n vivo, vivo Cloud, T\u00ecm thi\u1ebft b\u1ecb..."));
        accSubTv.setTextColor(0xFFD0D8E8);
        accSubTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        accSubTv.setSingleLine(true);
        accSubTv.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(accSubTv);
        previewCard.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(this);
        chevron.setText("\u203A");
        chevron.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        previewCard.addView(chevron);

        accPreviewDrawable = new AccountCardHook.RgbCardDrawable(
                this,
                bgOnState[0], bgStyleState[0], bgSpeedState[0], bgAlphaState[0],
                borderOnState[0], borderStyleState[0], borderSpeedState[0], borderGlowState[0]);
        previewCard.setBackground(accPreviewDrawable);
        previewCard.setPadding(dp(14), dp(14), dp(14), dp(14));

        final IosWidgets.IosSwitch[] masterHolder = new IosWidgets.IosSwitch[1];
        final Runnable refreshAccPreview = () -> {
            boolean on = masterHolder[0] != null && masterHolder[0].isChecked();
            controls.setVisibility(on ? View.VISIBLE : View.GONE);
            if (on) {
                accPreviewDrawable.updateConfig(
                        bgOnState[0], bgStyleState[0], bgSpeedState[0], bgAlphaState[0],
                        borderOnState[0], borderStyleState[0], borderSpeedState[0], borderGlowState[0]);
                accPreviewDrawable.resumeOrStart();
                if (nameOnState[0]) {
                    RgbLogoEffect.attachToText(accNameTv, null, nameStyleState[0], nameSpeedState[0], nameGlowState[0]);
                } else {
                    RgbLogoEffect.detachFromText(accNameTv);
                    accNameTv.setTextColor(Color.WHITE);
                }
            } else {
                accPreviewDrawable.pause();
                RgbLogoEffect.detachFromText(accNameTv);
                accNameTv.setTextColor(Color.WHITE);
            }
        };

        card.addView(createIosSwitchRowWithHolder(
                t("Enable RGB account card", "B\u1eadt RGB cho \u00f4 T\u00e0i kho\u1ea3n vivo"),
                initMaster,
                isChecked -> {
                    sp.edit().putBoolean(ConfigStore.KEY_ACC_RGB_ENABLED, isChecked).apply();
                    refreshAccPreview.run();
                },
                masterHolder));

        controls.addView(IosWidgets.createHairline(this, 16));
        controls.addView(previewCard, prevLp);

        // Layer 1: Card Background LED
        controls.addView(IosWidgets.createHairline(this, 16));
        controls.addView(createAccLayerSection(
                IosWidgets.ICON_LAYER_BG, IosWidgets.COLOR_IOS_BLUE,
                t("Card Background LED", "LED n\u1ec1n th\u1ebb"),
                bgOnState[0],
                checked -> {
                    bgOnState[0] = checked;
                    sp.edit().putBoolean(ConfigStore.KEY_ACC_BG_ENABLED, checked).apply();
                    refreshAccPreview.run();
                },
                bgStyleState[0],
                styleIdx -> {
                    bgStyleState[0] = styleIdx;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BG_STYLE, styleIdx).apply();
                    refreshAccPreview.run();
                },
                t("Background speed", "T\u1ed1c \u0111\u1ed9 LED n\u1ec1n"), bgSpeedState[0],
                val -> {
                    bgSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BG_SPEED, val).apply();
                    refreshAccPreview.run();
                },
                t("Background intensity", "\u0110\u1ed9 \u0111\u1eadm m\u00e0u n\u1ec1n"), bgAlphaState[0], 10, 100,
                val -> {
                    bgAlphaState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BG_ALPHA, val).apply();
                    refreshAccPreview.run();
                }));

        // Layer 2: Card Border LED
        controls.addView(IosWidgets.createHairline(this, 16));
        controls.addView(createAccLayerSection(
                IosWidgets.ICON_LAYER_BORDER, IosWidgets.COLOR_IOS_PURPLE,
                t("Card Border LED", "LED vi\u1ec1n th\u1ebb"),
                borderOnState[0],
                checked -> {
                    borderOnState[0] = checked;
                    sp.edit().putBoolean(ConfigStore.KEY_ACC_BORDER_ENABLED, checked).apply();
                    refreshAccPreview.run();
                },
                borderStyleState[0],
                styleIdx -> {
                    borderStyleState[0] = styleIdx;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BORDER_STYLE, styleIdx).apply();
                    refreshAccPreview.run();
                },
                t("Border speed", "T\u1ed1c \u0111\u1ed9 LED vi\u1ec1n"), borderSpeedState[0],
                val -> {
                    borderSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BORDER_SPEED, val).apply();
                    refreshAccPreview.run();
                },
                t("Border glow", "\u0110\u1ed9 s\u00e1ng vi\u1ec1n"), borderGlowState[0], 20, 100,
                val -> {
                    borderGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BORDER_GLOW, val).apply();
                    refreshAccPreview.run();
                }));

        // Layer 3: Account Name LED
        controls.addView(IosWidgets.createHairline(this, 16));
        controls.addView(createAccLayerSection(
                IosWidgets.ICON_LAYER_TEXT, IosWidgets.COLOR_IOS_TEAL,
                t("Account Name LED", "LED t\u00ean t\u00e0i kho\u1ea3n"),
                nameOnState[0],
                checked -> {
                    nameOnState[0] = checked;
                    sp.edit().putBoolean(ConfigStore.KEY_ACC_NAME_ENABLED, checked).apply();
                    refreshAccPreview.run();
                },
                nameStyleState[0],
                styleIdx -> {
                    nameStyleState[0] = styleIdx;
                    sp.edit().putInt(ConfigStore.KEY_ACC_NAME_STYLE, styleIdx).apply();
                    refreshAccPreview.run();
                },
                t("Name LED speed", "T\u1ed1c \u0111\u1ed9 LED t\u00ean"), nameSpeedState[0],
                val -> {
                    nameSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_NAME_SPEED, val).apply();
                    refreshAccPreview.run();
                },
                t("Name LED glow", "\u0110\u1ed9 s\u00e1ng LED t\u00ean"), nameGlowState[0], 0, 100,
                val -> {
                    nameGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_NAME_GLOW, val).apply();
                    refreshAccPreview.run();
                }));

        controls.setVisibility(initMaster ? View.VISIBLE : View.GONE);
        card.addView(controls);
        if (initMaster) {
            previewCard.post(refreshAccPreview);
        }

        return card;
    }

    private View createAccLayerSection(
            int iconType, int accentColor, String title,
            boolean initialEnabled, BoolCallback onToggle,
            int initialStyle, IntCallback onStyle,
            String speedLabel, int initialSpeed, IntCallback onSpeed,
            String glowLabel, int initialGlow, int glowMin, int glowMax, IntCallback onGlow) {

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(initialEnabled ? View.VISIBLE : View.GONE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(12), dp(16), dp(12));

        IosWidgets.IosIconBadge badge = new IosWidgets.IosIconBadge(this, iconType, accentColor);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(26), dp(26));
        bLp.rightMargin = dp(11);
        header.addView(badge, bLp);

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        header.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        IosWidgets.IosSwitch sw = new IosWidgets.IosSwitch(this);
        sw.setCheckedSilent(initialEnabled);
        sw.setOnCheckedChangeListener((b, isChecked) -> {
            body.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            onToggle.onChanged(isChecked);
        });
        header.addView(sw);
        box.addView(header);

        // 4-option iOS Segmented Palette Picker
        LinearLayout segWrap = new LinearLayout(this);
        segWrap.setPadding(dp(16), dp(2), dp(16), dp(6));
        IosWidgets.IosSegmentedControl seg = new IosWidgets.IosSegmentedControl(
                this,
                new String[]{
                        t("Rainbow", "C\u1ea7u v\u1ed3ng"),
                        t("Cyber", "Neon"),
                        t("Fire", "L\u1eeda"),
                        t("White", "Tr\u1eafng")
                },
                initialStyle,
                onStyle::onChanged);
        segWrap.addView(seg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(segWrap);

        body.addView(createIosSliderRow(speedLabel, "x", initialSpeed, 1, 10, accentColor, onSpeed));
        body.addView(createIosSliderRow(glowLabel, "%", initialGlow, glowMin, glowMax, accentColor, onGlow));
        box.addView(body);
        return box;
    }

    // ==================== VIVO ACCOUNT PAGE BACKGROUND CARD ====================

    private LinearLayout createVivoAccountPageBgCard(final SharedPreferences sp) {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        card.addView(IosWidgets.createCardHeaderRow(
                this,
                IosWidgets.ICON_WALLPAPER,
                IosWidgets.COLOR_IOS_TEAL,
                t("Vivo Account Background", "M\u00e0u n\u1ec1n T\u00e0i kho\u1ea3n vivo"),
                t("Custom solid color or animated RGB for com.bbk.account",
                        "Ch\u1ec9nh m\u00e0u \u0111\u01a1n ho\u1eb7c RGB \u0111\u1ed9ng cho trang T\u00e0i kho\u1ea3n vivo")));

        TextView bbkStatus = new TextView(this);
        bbkStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        bbkStatus.setPadding(dp(16), 0, dp(16), dp(10));
        this.bbkHookStatusView = bbkStatus;
        refreshBbkHookStatus();
        card.addView(bbkStatus);

        card.addView(IosWidgets.createHairline(this, 16));

        final boolean initEnabled = sp.getBoolean(ConfigStore.KEY_BBK_BG_ENABLED, false);
        final int[] modeState = {sp.getInt(ConfigStore.KEY_BBK_BG_MODE, ConfigStore.BBK_BG_MODE_SOLID)};
        final int[] colorState = {sp.getInt(ConfigStore.KEY_BBK_BG_COLOR, ConfigStore.DEFAULT_BBK_BG_COLOR)};
        final int[] rgbStyleState = {sp.getInt(ConfigStore.KEY_BBK_BG_RGB_STYLE, VivoAccountPageHook.STYLE_CYBER)};
        final int[] rgbSpeedState = {sp.getInt(ConfigStore.KEY_BBK_BG_RGB_SPEED, 4)};
        final int[] rgbAlphaState = {sp.getInt(ConfigStore.KEY_BBK_BG_RGB_ALPHA, 55)};
        final boolean[] cardBlurEnabledState = {sp.getBoolean(ConfigStore.KEY_BBK_BG_CARD_BLUR_ENABLED, true)};
        final int[] cardAlphaState = {sp.getInt(ConfigStore.KEY_BBK_BG_CARD_ALPHA, 55)};
        final int[] cardBlurState = {sp.getInt(ConfigStore.KEY_BBK_BG_CARD_BLUR, 65)};

        final boolean[] nameRgbEnabledState = {sp.getBoolean(ConfigStore.KEY_BBK_NAME_RGB_ENABLED, false)};
        final int[] nameRgbStyleState = {sp.getInt(ConfigStore.KEY_BBK_NAME_RGB_STYLE, 0)};
        final int[] nameRgbSpeedState = {sp.getInt(ConfigStore.KEY_BBK_NAME_RGB_SPEED, 5)};
        final int[] nameRgbGlowState = {sp.getInt(ConfigStore.KEY_BBK_NAME_RGB_GLOW, 75)};

        final boolean[] cardBorderEnabledState = {sp.getBoolean(ConfigStore.KEY_BBK_CARD_BORDER_ENABLED, false)};
        final int[] cardBorderStyleState = {sp.getInt(ConfigStore.KEY_BBK_CARD_BORDER_STYLE, 0)};
        final int[] cardBorderSpeedState = {sp.getInt(ConfigStore.KEY_BBK_CARD_BORDER_SPEED, 5)};
        final int[] cardBorderGlowState = {sp.getInt(ConfigStore.KEY_BBK_CARD_BORDER_GLOW, 80)};

        final LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);

        // Live Miniature Preview of the Vivo Account screen
        LinearLayout previewWrap = new LinearLayout(this);
        previewWrap.setPadding(dp(16), dp(12), dp(16), dp(12));

        final LinearLayout miniScreen = new LinearLayout(this);
        miniScreen.setOrientation(LinearLayout.VERTICAL);
        miniScreen.setPadding(dp(14), dp(12), dp(14), dp(14));
        miniScreen.setClipToOutline(true);
        miniScreen.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(18));
            }
        });
        RgbLogoEffect.disableVivoNightMode(miniScreen);

        // Top nav bar ("<  Tài khoản vivo")
        TextView miniNav = new TextView(this);
        miniNav.setText(t("<  vivo Account", "<  T\u00e0i kho\u1ea3n vivo"));
        miniNav.setTextColor(Color.WHITE);
        miniNav.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        miniNav.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        miniScreen.addView(miniNav);

        // Center avatar + name
        LinearLayout profileCol = new LinearLayout(this);
        profileCol.setOrientation(LinearLayout.VERTICAL);
        profileCol.setGravity(Gravity.CENTER_HORIZONTAL);
        profileCol.setPadding(0, dp(10), 0, dp(10));

        TextView miniAvatar = new TextView(this);
        miniAvatar.setText("H");
        miniAvatar.setTextColor(Color.WHITE);
        miniAvatar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        miniAvatar.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        miniAvatar.setGravity(Gravity.CENTER);
        GradientDrawable avBg = new GradientDrawable();
        avBg.setShape(GradientDrawable.OVAL);
        avBg.setColor(IosWidgets.COLOR_IOS_BLUE);
        miniAvatar.setBackground(avBg);
        profileCol.addView(miniAvatar, new LinearLayout.LayoutParams(dp(42), dp(42)));

        final TextView miniName = new TextView(this);
        miniName.setText("huyzxr");
        miniName.setTextColor(Color.WHITE);
        miniName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        miniName.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        miniName.setPadding(0, dp(5), 0, 0);
        RgbLogoEffect.disableVivoNightMode(miniName);
        profileCol.addView(miniName);

        TextView miniPhone = new TextView(this);
        miniPhone.setText("862****19");
        miniPhone.setTextColor(0x99FFFFFF);
        miniPhone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        profileCol.addView(miniPhone);
        miniScreen.addView(profileCol);

        // Seamless grouped frosted glass & RGB border menu cards matching real Vivo Account page
        final VivoAccountPageHook.FrostedGlassCardDrawable miniCardGlass1a =
                new VivoAccountPageHook.FrostedGlassCardDrawable(this, null, null,
                        cardBlurEnabledState[0], cardAlphaState[0], cardBlurState[0],
                        cardBorderEnabledState[0], cardBorderStyleState[0], cardBorderGlowState[0], 12f);
        miniCardGlass1a.setForcedPosition(VivoAccountPageHook.POS_TOP);
        final VivoAccountPageHook.FrostedGlassCardDrawable miniCardGlass1b =
                new VivoAccountPageHook.FrostedGlassCardDrawable(this, null, null,
                        cardBlurEnabledState[0], cardAlphaState[0], cardBlurState[0],
                        cardBorderEnabledState[0], cardBorderStyleState[0], cardBorderGlowState[0], 12f);
        miniCardGlass1b.setForcedPosition(VivoAccountPageHook.POS_BOTTOM);
        final VivoAccountPageHook.FrostedGlassCardDrawable miniCardGlass2 =
                new VivoAccountPageHook.FrostedGlassCardDrawable(this, null, null,
                        cardBlurEnabledState[0], cardAlphaState[0], cardBlurState[0],
                        cardBorderEnabledState[0], cardBorderStyleState[0], cardBorderGlowState[0], 12f);
        miniCardGlass2.setForcedPosition(VivoAccountPageHook.POS_SINGLE);

        final float miniR = dp(12);
        final GradientDrawable miniSolid1a = new GradientDrawable();
        miniSolid1a.setColor(0xFF1C1C1E);
        miniSolid1a.setCornerRadii(new float[]{miniR, miniR, miniR, miniR, 0f, 0f, 0f, 0f});
        final GradientDrawable miniSolid1b = new GradientDrawable();
        miniSolid1b.setColor(0xFF1C1C1E);
        miniSolid1b.setCornerRadii(new float[]{0f, 0f, 0f, 0f, miniR, miniR, miniR, miniR});
        final GradientDrawable miniSolid2 = new GradientDrawable();
        miniSolid2.setColor(0xFF1C1C1E);
        miniSolid2.setCornerRadius(miniR);

        final LinearLayout miniCard1a = new LinearLayout(this);
        miniCard1a.setOrientation(LinearLayout.VERTICAL);
        miniCard1a.setPadding(dp(12), dp(7), dp(12), dp(7));
        RgbLogoEffect.disableVivoNightMode(miniCard1a);
        TextView mc1a = new TextView(this);
        mc1a.setText(t("Profile", "H\u1ed3 s\u01a1"));
        mc1a.setTextColor(0xE6FFFFFF);
        mc1a.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        miniCard1a.addView(mc1a);
        miniScreen.addView(miniCard1a, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout miniCard1b = new LinearLayout(this);
        miniCard1b.setOrientation(LinearLayout.VERTICAL);
        miniCard1b.setPadding(dp(12), dp(7), dp(12), dp(7));
        RgbLogoEffect.disableVivoNightMode(miniCard1b);
        TextView mc1b = new TextView(this);
        mc1b.setText(t("Security & Password  \u2022  Avatar",
                "B\u1ea3o m\u1eadt v\u00e0 m\u1eadt kh\u1ea9u  \u2022  H\u00ecnh \u0111\u1ea1i di\u1ec7n"));
        mc1b.setTextColor(0xE6FFFFFF);
        mc1b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        miniCard1b.addView(mc1b);
        miniScreen.addView(miniCard1b, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout miniCard2 = new LinearLayout(this);
        miniCard2.setOrientation(LinearLayout.VERTICAL);
        miniCard2.setPadding(dp(12), dp(8), dp(12), dp(8));
        RgbLogoEffect.disableVivoNightMode(miniCard2);
        TextView mc2 = new TextView(this);
        mc2.setText(t("vivo Cloud  \u2022  Find  \u2022  Family Sharing",
                "vivo Cloud  \u2022  T\u00ecm  \u2022  Chia s\u1ebb gia \u0111\u00ecnh"));
        mc2.setTextColor(0xE6FFFFFF);
        mc2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        miniCard2.addView(mc2);
        LinearLayout.LayoutParams mc2Lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mc2Lp.topMargin = dp(8);
        miniScreen.addView(miniCard2, mc2Lp);

        miniCardGlass1a.setHostView(miniCard1a);
        miniCardGlass1b.setHostView(miniCard1b);
        miniCardGlass2.setHostView(miniCard2);

        previewWrap.addView(miniScreen, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView hexBadge = new TextView(this);
        final Runnable refreshBbkPreview = () -> {
            if (bbkPreviewDrawable == null) {
                bbkPreviewDrawable = new VivoAccountPageHook.BbkPageBgDrawable(
                        modeState[0], colorState[0], rgbStyleState[0], rgbSpeedState[0], rgbAlphaState[0]);
            } else {
                bbkPreviewDrawable.updateConfig(
                        modeState[0], colorState[0], rgbStyleState[0], rgbSpeedState[0], rgbAlphaState[0]);
            }
            miniScreen.setBackground(bbkPreviewDrawable);

            boolean pageEnabled = sp.getBoolean(ConfigStore.KEY_BBK_BG_ENABLED, false);
            if (cardBlurEnabledState[0] || cardBorderEnabledState[0]) {
                bbkPreviewDrawable.attachGlassFollower(miniCardGlass1a);
                bbkPreviewDrawable.attachGlassFollower(miniCardGlass1b);
                bbkPreviewDrawable.attachGlassFollower(miniCardGlass2);
                miniCardGlass1a.updateConfig(bbkPreviewDrawable, cardBlurEnabledState[0],
                        cardAlphaState[0], cardBlurState[0],
                        cardBorderEnabledState[0], cardBorderStyleState[0], cardBorderGlowState[0]);
                miniCardGlass1b.updateConfig(bbkPreviewDrawable, cardBlurEnabledState[0],
                        cardAlphaState[0], cardBlurState[0],
                        cardBorderEnabledState[0], cardBorderStyleState[0], cardBorderGlowState[0]);
                miniCardGlass2.updateConfig(bbkPreviewDrawable, cardBlurEnabledState[0],
                        cardAlphaState[0], cardBlurState[0],
                        cardBorderEnabledState[0], cardBorderStyleState[0], cardBorderGlowState[0]);
                miniCard1a.setBackground(miniCardGlass1a);
                miniCard1b.setBackground(miniCardGlass1b);
                miniCard2.setBackground(miniCardGlass2);
            } else {
                miniCard1a.setBackground(miniSolid1a);
                miniCard1b.setBackground(miniSolid1b);
                miniCard2.setBackground(miniSolid2);
            }
            miniCard1a.setPadding(dp(12), dp(7), dp(12), dp(7));
            miniCard1b.setPadding(dp(12), dp(7), dp(12), dp(7));
            miniCard2.setPadding(dp(12), dp(8), dp(12), dp(8));

            if (pageEnabled && cardBorderEnabledState[0]) {
                bbkPreviewBorderClock.attach(miniCardGlass1a);
                bbkPreviewBorderClock.attach(miniCardGlass1b);
                bbkPreviewBorderClock.attach(miniCardGlass2);
                bbkPreviewBorderClock.updateSpeed(cardBorderSpeedState[0]);
                bbkPreviewBorderClock.resumeOrStart();
            } else {
                bbkPreviewBorderClock.pause();
            }

            if (pageEnabled && nameRgbEnabledState[0]) {
                RgbLogoEffect.attachToText(miniName, null,
                        nameRgbStyleState[0], nameRgbSpeedState[0], nameRgbGlowState[0]);
            } else {
                RgbLogoEffect.detachFromText(miniName);
                miniName.setTextColor(Color.WHITE);
            }

            if (pageEnabled) {
                bbkPreviewDrawable.resumeOrStart();
            } else {
                bbkPreviewDrawable.pause();
            }
            hexBadge.setText(String.format(Locale.US, "#%06X", colorState[0] & 0x00FFFFFF));
            GradientDrawable hbBg = new GradientDrawable();
            hbBg.setCornerRadius(dp(8));
            hbBg.setColor(0xFF000000 | (colorState[0] & 0x00FFFFFF));
            hbBg.setStroke(dp(1), 0x44FFFFFF);
            hexBadge.setBackground(hbBg);
        };

        card.addView(createIosSwitchRow(
                t("Enable Vivo Account background", "B\u1eadt m\u00e0u n\u1ec1n T\u00e0i kho\u1ea3n vivo"),
                initEnabled,
                checked -> {
                    sp.edit().putBoolean(ConfigStore.KEY_BBK_BG_ENABLED, checked).apply();
                    controls.setVisibility(checked ? View.VISIBLE : View.GONE);
                    if (checked) {
                        miniScreen.post(refreshBbkPreview);
                    } else {
                        if (bbkPreviewDrawable != null) bbkPreviewDrawable.pause();
                        bbkPreviewBorderClock.pause();
                        RgbLogoEffect.detachFromText(miniName);
                    }
                }));

        controls.addView(IosWidgets.createHairline(this, 16));
        controls.addView(previewWrap);

        // Mode Segmented Control: Solid Color | Animated RGB
        final LinearLayout solidPanel = new LinearLayout(this);
        solidPanel.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout rgbPanel = new LinearLayout(this);
        rgbPanel.setOrientation(LinearLayout.VERTICAL);

        LinearLayout modeSegWrap = new LinearLayout(this);
        modeSegWrap.setPadding(dp(16), dp(2), dp(16), dp(10));
        IosWidgets.IosSegmentedControl modeSeg = new IosWidgets.IosSegmentedControl(
                this,
                new String[]{
                        t("Solid Color", "M\u00e0u \u0111\u01a1n"),
                        t("Animated RGB", "RGB \u0110\u1ed9ng")
                },
                modeState[0],
                idx -> {
                    modeState[0] = idx;
                    sp.edit().putInt(ConfigStore.KEY_BBK_BG_MODE, idx).apply();
                    solidPanel.setVisibility(idx == ConfigStore.BBK_BG_MODE_SOLID ? View.VISIBLE : View.GONE);
                    rgbPanel.setVisibility(idx == ConfigStore.BBK_BG_MODE_RGB ? View.VISIBLE : View.GONE);
                    refreshBbkPreview.run();
                });
        modeSegWrap.addView(modeSeg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        controls.addView(modeSegWrap);

        // ===== SOLID COLOR PANEL =====
        final int[] presets = {
                0xFF131B36, 0xFF1E1B4B, 0xFF3B0764, 0xFF4C0519, 0xFF064E3B,
                0xFF0C4A6E, 0xFF451A03, 0xFF831843, 0xFF1E293B, 0xFF09090B
        };
        final View[] swatchViews = new View[presets.length];
        final IosWidgets.IosSlider[] rgbSliders = new IosWidgets.IosSlider[3];
        final TextView[] rgbValLabels = new TextView[3];

        final Runnable updateSwatchRings = () -> {
            for (int i = 0; i < presets.length; i++) {
                if (swatchViews[i] == null) continue;
                boolean sel = ((colorState[0] & 0x00FFFFFF) == (presets[i] & 0x00FFFFFF));
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(presets[i]);
                gd.setStroke(dp(sel ? 3 : 1), sel ? Color.WHITE : 0x38FFFFFF);
                swatchViews[i].setBackground(gd);
            }
        };

        // Header row with live HEX badge
        LinearLayout hexRow = new LinearLayout(this);
        hexRow.setOrientation(LinearLayout.HORIZONTAL);
        hexRow.setGravity(Gravity.CENTER_VERTICAL);
        hexRow.setPadding(dp(16), dp(4), dp(16), dp(8));

        TextView hexLbl = new TextView(this);
        hexLbl.setText(t("Color Presets & Custom RGB", "M\u00e0u m\u1eabu & T\u00f9y ch\u1ec9nh RGB"));
        hexLbl.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        hexLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        hexRow.addView(hexLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        hexBadge.setTextColor(Color.WHITE);
        hexBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        hexBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        hexBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        hexRow.addView(hexBadge);
        solidPanel.addView(hexRow);

        // 2 rows of 5 circular color preset swatches
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout swRow = new LinearLayout(this);
            swRow.setOrientation(LinearLayout.HORIZONTAL);
            swRow.setGravity(Gravity.CENTER);
            swRow.setPadding(dp(14), dp(4), dp(14), dp(6));
            for (int colIdx = 0; colIdx < 5; colIdx++) {
                final int idx = rowIdx * 5 + colIdx;
                final int pColor = presets[idx];
                FrameLayout cell = new FrameLayout(this);
                View dot = new View(this);
                FrameLayout.LayoutParams dLp = new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER);
                cell.addView(dot, dLp);
                swatchViews[idx] = dot;
                cell.setOnClickListener(v -> {
                    colorState[0] = pColor;
                    sp.edit().putInt(ConfigStore.KEY_BBK_BG_COLOR, pColor).apply();
                    int r = Color.red(pColor);
                    int g = Color.green(pColor);
                    int b = Color.blue(pColor);
                    if (rgbSliders[0] != null) rgbSliders[0].setValue(r);
                    if (rgbSliders[1] != null) rgbSliders[1].setValue(g);
                    if (rgbSliders[2] != null) rgbSliders[2].setValue(b);
                    if (rgbValLabels[0] != null) rgbValLabels[0].setText(String.valueOf(r));
                    if (rgbValLabels[1] != null) rgbValLabels[1].setText(String.valueOf(g));
                    if (rgbValLabels[2] != null) rgbValLabels[2].setText(String.valueOf(b));
                    updateSwatchRings.run();
                    refreshBbkPreview.run();
                });
                swRow.addView(cell, new LinearLayout.LayoutParams(0, dp(42), 1f));
            }
            solidPanel.addView(swRow);
        }
        updateSwatchRings.run();

        // Custom R, G, B sliders (0..255)
        String[] chNames = {t("Red (R)", "\u0110\u1ecf (R)"), t("Green (G)", "Xanh l\u00e1 (G)"), t("Blue (B)", "Xanh d\u01b0\u01a1ng (B)")};
        int[] chAccents = {IosWidgets.COLOR_IOS_RED, IosWidgets.COLOR_IOS_GREEN, IosWidgets.COLOR_IOS_BLUE};
        int[] initCh = {Color.red(colorState[0]), Color.green(colorState[0]), Color.blue(colorState[0])};
        for (int ch = 0; ch < 3; ch++) {
            final int channel = ch;
            LinearLayout sWrap = new LinearLayout(this);
            sWrap.setOrientation(LinearLayout.VERTICAL);
            sWrap.setPadding(dp(16), dp(6), dp(16), dp(4));

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            TextView lbl = new TextView(this);
            lbl.setText(chNames[ch]);
            lbl.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            top.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView valTv = new TextView(this);
            valTv.setText(String.valueOf(initCh[ch]));
            valTv.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
            valTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            rgbValLabels[ch] = valTv;
            top.addView(valTv);
            sWrap.addView(top);

            IosWidgets.IosSlider slider = new IosWidgets.IosSlider(this);
            slider.setAccentColor(chAccents[ch]);
            slider.setRange(0, 255);
            slider.setValue(initCh[ch]);
            slider.setOnValueChangeListener((v, fromUser) -> {
                if (!fromUser) return;
                valTv.setText(String.valueOf(v));
                int r = (channel == 0) ? v : Color.red(colorState[0]);
                int g = (channel == 1) ? v : Color.green(colorState[0]);
                int b = (channel == 2) ? v : Color.blue(colorState[0]);
                colorState[0] = Color.rgb(r, g, b);
                sp.edit().putInt(ConfigStore.KEY_BBK_BG_COLOR, colorState[0]).apply();
                updateSwatchRings.run();
                refreshBbkPreview.run();
            });
            rgbSliders[ch] = slider;
            sWrap.addView(slider, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            solidPanel.addView(sWrap);
        }

        // ===== ANIMATED RGB PANEL =====
        LinearLayout palSegWrap = new LinearLayout(this);
        palSegWrap.setPadding(dp(16), dp(2), dp(16), dp(6));
        IosWidgets.IosSegmentedControl palSeg = new IosWidgets.IosSegmentedControl(
                this,
                new String[]{
                        t("Rainbow", "C\u1ea7u v\u1ed3ng"),
                        t("Cyber", "Neon"),
                        t("Fire", "L\u1eeda"),
                        t("Aurora", "C\u1ef1c quang")
                },
                rgbStyleState[0],
                idx -> {
                    rgbStyleState[0] = idx;
                    sp.edit().putInt(ConfigStore.KEY_BBK_BG_RGB_STYLE, idx).apply();
                    refreshBbkPreview.run();
                });
        palSegWrap.addView(palSeg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rgbPanel.addView(palSegWrap);

        rgbPanel.addView(createIosSliderRow(
                t("RGB Wave Speed", "T\u1ed1c \u0111\u1ed9 ch\u1ea1y RGB"), "x",
                rgbSpeedState[0], 1, 10, IosWidgets.COLOR_IOS_PURPLE,
                val -> {
                    rgbSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BBK_BG_RGB_SPEED, val).apply();
                    refreshBbkPreview.run();
                }));

        rgbPanel.addView(createIosSliderRow(
                t("Background Color Intensity", "\u0110\u1ed9 \u0111\u1eadm m\u00e0u n\u1ec1n"), "%",
                rgbAlphaState[0], 15, 100, IosWidgets.COLOR_IOS_TEAL,
                val -> {
                    rgbAlphaState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BBK_BG_RGB_ALPHA, val).apply();
                    refreshBbkPreview.run();
                }));

        solidPanel.setVisibility(modeState[0] == ConfigStore.BBK_BG_MODE_SOLID ? View.VISIBLE : View.GONE);
        rgbPanel.setVisibility(modeState[0] == ConfigStore.BBK_BG_MODE_RGB ? View.VISIBLE : View.GONE);
        controls.addView(solidPanel);
        controls.addView(rgbPanel);

        // Independent toggle + sliders for Menu Card Glass Blur
        controls.addView(IosWidgets.createHairline(this, 16));
        final LinearLayout blurSlidersBox = new LinearLayout(this);
        blurSlidersBox.setOrientation(LinearLayout.VERTICAL);

        controls.addView(createIosSwitchRow(
                t("Enable Menu Card Blur", "B\u1eadt hi\u1ec7u \u1ee9ng m\u1edd b\u1ea3ng menu (Blur)"),
                cardBlurEnabledState[0],
                checked -> {
                    cardBlurEnabledState[0] = checked;
                    sp.edit().putBoolean(ConfigStore.KEY_BBK_BG_CARD_BLUR_ENABLED, checked).apply();
                    blurSlidersBox.setVisibility(checked ? View.VISIBLE : View.GONE);
                    refreshBbkPreview.run();
                }));

        blurSlidersBox.addView(createIosSliderRow(
                t("Menu Card Glass Blur", "\u0110\u1ed9 m\u1edd k\u00ednh b\u1ea3ng menu (Blur)"), "%",
                cardBlurState[0], 0, 100, IosWidgets.COLOR_IOS_TEAL,
                val -> {
                    cardBlurState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BBK_BG_CARD_BLUR, val).apply();
                    refreshBbkPreview.run();
                }));
        blurSlidersBox.addView(createIosSliderRow(
                t("Menu Card Opacity", "\u0110\u1ed9 \u0111\u1eadm n\u1ec1n b\u1ea3ng menu"), "%",
                cardAlphaState[0], 15, 100, IosWidgets.COLOR_IOS_BLUE,
                val -> {
                    cardAlphaState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BBK_BG_CARD_ALPHA, val).apply();
                    refreshBbkPreview.run();
                }));
        blurSlidersBox.setVisibility(cardBlurEnabledState[0] ? View.VISIBLE : View.GONE);
        controls.addView(blurSlidersBox);

        // ===== INDEPENDENT RGB FOR ACCOUNT NAME ("huyzxr") =====
        controls.addView(IosWidgets.createHairline(this, 16));
        final LinearLayout bbkNameRgbBox = new LinearLayout(this);
        bbkNameRgbBox.setOrientation(LinearLayout.VERTICAL);

        controls.addView(createIosSwitchRow(
                t("Account Name RGB LED", "M\u00e0u LED RGB cho t\u00ean t\u00e0i kho\u1ea3n"),
                nameRgbEnabledState[0],
                checked -> {
                    nameRgbEnabledState[0] = checked;
                    sp.edit().putBoolean(ConfigStore.KEY_BBK_NAME_RGB_ENABLED, checked).apply();
                    bbkNameRgbBox.setVisibility(checked ? View.VISIBLE : View.GONE);
                    refreshBbkPreview.run();
                }));

        LinearLayout namePalWrap = new LinearLayout(this);
        namePalWrap.setPadding(dp(16), dp(2), dp(16), dp(6));
        IosWidgets.IosSegmentedControl namePalSeg = new IosWidgets.IosSegmentedControl(
                this,
                new String[]{
                        t("Rainbow", "C\u1ea7u v\u1ed3ng"),
                        t("Cyber", "Neon"),
                        t("Fire", "L\u1eeda"),
                        t("White", "Tr\u1eafng")
                },
                nameRgbStyleState[0],
                idx -> {
                    nameRgbStyleState[0] = idx;
                    sp.edit().putInt(ConfigStore.KEY_BBK_NAME_RGB_STYLE, idx).apply();
                    refreshBbkPreview.run();
                });
        namePalWrap.addView(namePalSeg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bbkNameRgbBox.addView(namePalWrap);

        bbkNameRgbBox.addView(createIosSliderRow(
                t("Name LED Speed", "T\u1ed1c \u0111\u1ed9 LED t\u00ean"), "x",
                nameRgbSpeedState[0], 1, 10, IosWidgets.COLOR_IOS_PURPLE,
                val -> {
                    nameRgbSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BBK_NAME_RGB_SPEED, val).apply();
                    refreshBbkPreview.run();
                }));
        bbkNameRgbBox.addView(createIosSliderRow(
                t("Name LED Glow", "\u0110\u1ed9 ph\u00e1t s\u00e1ng LED t\u00ean"), "%",
                nameRgbGlowState[0], 0, 100, IosWidgets.COLOR_IOS_PINK,
                val -> {
                    nameRgbGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BBK_NAME_RGB_GLOW, val).apply();
                    refreshBbkPreview.run();
                }));
        bbkNameRgbBox.setVisibility(nameRgbEnabledState[0] ? View.VISIBLE : View.GONE);
        controls.addView(bbkNameRgbBox);

        // ===== INDEPENDENT RGB BORDER FOR GROUPED MENU CARDS =====
        controls.addView(IosWidgets.createHairline(this, 16));
        final LinearLayout bbkBorderRgbBox = new LinearLayout(this);
        bbkBorderRgbBox.setOrientation(LinearLayout.VERTICAL);

        controls.addView(createIosSwitchRow(
                t("Menu Card RGB Border", "Vi\u1ec1n LED RGB cho b\u1ea3ng menu"),
                cardBorderEnabledState[0],
                checked -> {
                    cardBorderEnabledState[0] = checked;
                    sp.edit().putBoolean(ConfigStore.KEY_BBK_CARD_BORDER_ENABLED, checked).apply();
                    bbkBorderRgbBox.setVisibility(checked ? View.VISIBLE : View.GONE);
                    refreshBbkPreview.run();
                }));

        LinearLayout borderPalWrap = new LinearLayout(this);
        borderPalWrap.setPadding(dp(16), dp(2), dp(16), dp(6));
        IosWidgets.IosSegmentedControl borderPalSeg = new IosWidgets.IosSegmentedControl(
                this,
                new String[]{
                        t("Rainbow", "C\u1ea7u v\u1ed3ng"),
                        t("Cyber", "Neon"),
                        t("Fire", "L\u1eeda"),
                        t("White", "Tr\u1eafng")
                },
                cardBorderStyleState[0],
                idx -> {
                    cardBorderStyleState[0] = idx;
                    sp.edit().putInt(ConfigStore.KEY_BBK_CARD_BORDER_STYLE, idx).apply();
                    refreshBbkPreview.run();
                });
        borderPalWrap.addView(borderPalSeg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bbkBorderRgbBox.addView(borderPalWrap);

        bbkBorderRgbBox.addView(createIosSliderRow(
                t("Border LED Speed", "T\u1ed1c \u0111\u1ed9 vi\u1ec1n RGB"), "x",
                cardBorderSpeedState[0], 1, 10, IosWidgets.COLOR_IOS_ORANGE,
                val -> {
                    cardBorderSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BBK_CARD_BORDER_SPEED, val).apply();
                    refreshBbkPreview.run();
                }));
        bbkBorderRgbBox.addView(createIosSliderRow(
                t("Border LED Glow", "\u0110\u1ed9 ph\u00e1t s\u00e1ng vi\u1ec1n RGB"), "%",
                cardBorderGlowState[0], 15, 100, IosWidgets.COLOR_IOS_TEAL,
                val -> {
                    cardBorderGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_BBK_CARD_BORDER_GLOW, val).apply();
                    refreshBbkPreview.run();
                }));
        bbkBorderRgbBox.setVisibility(cardBorderEnabledState[0] ? View.VISIBLE : View.GONE);
        controls.addView(bbkBorderRgbBox);

        // Quick Force Stop Vivo Account button
        LinearLayout bbkBtnRow = new LinearLayout(this);
        bbkBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        bbkBtnRow.setPadding(dp(16), dp(8), dp(16), dp(14));
        TextView stopBbkBtn = IosWidgets.createIosButton(
                this,
                t("Force Stop vivo Account", "Bu\u1ed9c d\u1eebng T\u00e0i kho\u1ea3n vivo"),
                IosWidgets.COLOR_IOS_BLUE,
                Color.WHITE,
                v -> forceStopVivoAccount());
        bbkBtnRow.addView(stopBbkBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        controls.addView(bbkBtnRow);

        controls.setVisibility(initEnabled ? View.VISIBLE : View.GONE);
        card.addView(controls);
        miniScreen.post(refreshBbkPreview);

        return card;
    }

    // ==================== BATTERY HEALTH & CHARGING CARD (com.iqoo.powersaving) ====================

    private LinearLayout createBatteryHealthCard(SharedPreferences sp) {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        card.addView(IosWidgets.createCardHeaderRow(
                this,
                IosWidgets.ICON_BATTERY,
                IosWidgets.COLOR_IOS_GREEN,
                t("Fake Maximum Battery Capacity", "Gi\u1ea3 l\u1eadp dung l\u01b0\u1ee3ng pin t\u1ed1i \u0111a"),
                t("Spoof Battery Health percentage in com.iqoo.powersaving",
                        "\u0110\u1ed5i % pin t\u1ed1i \u0111a & x\u00f3a c\u1ea3nh b\u00e1o pin th\u1ea5p trong S\u1ee9c kh\u1ecfe pin")));

        TextView pwrStatus = new TextView(this);
        pwrStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        pwrStatus.setPadding(dp(16), 0, dp(16), dp(10));
        this.pwrHookStatusView = pwrStatus;
        refreshPwrHookStatus();
        card.addView(pwrStatus);

        card.addView(IosWidgets.createHairline(this, 16));

        final boolean initEnabled = sp.getBoolean(ConfigStore.KEY_BAT_HEALTH_ENABLED, false);
        final int[] pctState = {Math.max(50, Math.min(100, sp.getInt(ConfigStore.KEY_BAT_HEALTH_PERCENT, 100)))};

        final LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);

        // Live OriginOS Battery Health Preview Card
        LinearLayout prevWrap = new LinearLayout(this);
        prevWrap.setPadding(dp(16), dp(12), dp(16), dp(10));

        LinearLayout miniBatCard = new LinearLayout(this);
        miniBatCard.setOrientation(LinearLayout.HORIZONTAL);
        miniBatCard.setGravity(Gravity.CENTER_VERTICAL);
        miniBatCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable mbBg = new GradientDrawable();
        mbBg.setCornerRadius(dp(16));
        mbBg.setColor(0xFF141416);
        mbBg.setStroke(dp(1), 0x1AFFFFFF);
        miniBatCard.setBackground(mbBg);
        RgbLogoEffect.disableVivoNightMode(miniBatCard);

        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);

        TextView pvTitle = new TextView(this);
        pvTitle.setText(t("Maximum battery capacity", "Dung l\u01b0\u1ee3ng pin t\u1ed1i \u0111a"));
        pvTitle.setTextColor(Color.WHITE);
        pvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        pvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        leftCol.addView(pvTitle);

        final TextView pvSub = new TextView(this);
        pvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        pvSub.setPadding(0, dp(4), dp(10), 0);
        leftCol.addView(pvSub);

        miniBatCard.addView(leftCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView pvVal = new TextView(this);
        pvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        pvVal.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        miniBatCard.addView(pvVal);

        prevWrap.addView(miniBatCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        controls.addView(prevWrap);

        final TextView[] sliderValRef = new TextView[1];
        final IosWidgets.IosSlider[] sliderRef = new IosWidgets.IosSlider[1];

        final Runnable refreshBatPreview = () -> {
            int p = pctState[0];
            pvVal.setText(p + "%");
            if (p >= 80) {
                pvVal.setTextColor(IosWidgets.COLOR_IOS_GREEN);
                pvSub.setText(t(
                        "Battery capacity is normal. No service warning shown.",
                        "Dung l\u01b0\u1ee3ng pin hi\u1ec7n t\u1ea1i b\u00ecnh th\u01b0\u1eddng (kh\u00f4ng hi\u1ec7n c\u1ea3nh b\u00e1o thay pin)."));
                pvSub.setTextColor(0xFF98989F);
            } else {
                pvVal.setTextColor(IosWidgets.COLOR_IOS_ORANGE);
                pvSub.setText(t(
                        "Low battery capacity (< 80%). Service center notice will be shown.",
                        "Dung l\u01b0\u1ee3ng pin th\u1ea5p (< 80%). S\u1ebd hi\u1ec7n th\u00f4ng b\u00e1o thay pin."));
                pvSub.setTextColor(IosWidgets.COLOR_IOS_ORANGE);
            }
        };

        card.addView(createIosSwitchRow(
                t("Enable fake maximum capacity", "B\u1eadt gi\u1ea3 l\u1eadp dung l\u01b0\u1ee3ng pin t\u1ed1i \u0111a"),
                initEnabled,
                checked -> {
                    sp.edit().putBoolean(ConfigStore.KEY_BAT_HEALTH_ENABLED, checked).apply();
                    controls.setVisibility(checked ? View.VISIBLE : View.GONE);
                }));

        controls.addView(IosWidgets.createHairline(this, 16));

        // Percentage Slider (50% .. 100%)
        LinearLayout sWrap = new LinearLayout(this);
        sWrap.setOrientation(LinearLayout.VERTICAL);
        sWrap.setPadding(dp(16), dp(8), dp(16), dp(6));

        LinearLayout sTop = new LinearLayout(this);
        sTop.setOrientation(LinearLayout.HORIZONTAL);
        TextView sLbl = new TextView(this);
        sLbl.setText(t("Target capacity percentage", "Ph\u1ea7n tr\u0103m pin t\u1ed1i \u0111a mong mu\u1ed1n"));
        sLbl.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        sLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        sTop.addView(sLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView sVal = new TextView(this);
        sVal.setText(pctState[0] + "%");
        sVal.setTextColor(IosWidgets.COLOR_IOS_GREEN);
        sVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        sVal.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        sliderValRef[0] = sVal;
        sTop.addView(sVal);
        sWrap.addView(sTop);

        IosWidgets.IosSlider slider = new IosWidgets.IosSlider(this);
        slider.setAccentColor(IosWidgets.COLOR_IOS_GREEN);
        slider.setRange(50, 100);
        slider.setValue(pctState[0]);
        slider.setOnValueChangeListener((v, fromUser) -> {
            if (!fromUser) return;
            pctState[0] = v;
            sVal.setText(v + "%");
            sp.edit().putInt(ConfigStore.KEY_BAT_HEALTH_PERCENT, v).apply();
            refreshBatPreview.run();
        });
        sliderRef[0] = slider;
        sWrap.addView(slider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        controls.addView(sWrap);

        // Quick Preset Chips: 100% | 99% | 95% | 90% | 85%
        int[] quickPcts = {100, 99, 95, 90, 85};
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(dp(16), dp(2), dp(16), dp(8));
        for (int i = 0; i < quickPcts.length; i++) {
            final int qp = quickPcts[i];
            if (i > 0) chipRow.addView(hSpacer(6));
            TextView chip = IosWidgets.createIosButton(
                    this,
                    qp + "%",
                    qp == 100 ? 0x2E30D158 : IosWidgets.COLOR_CARD_ELEVATED,
                    qp == 100 ? IosWidgets.COLOR_IOS_GREEN : IosWidgets.COLOR_LABEL_PRIMARY,
                    v -> {
                        pctState[0] = qp;
                        sp.edit().putInt(ConfigStore.KEY_BAT_HEALTH_PERCENT, qp).apply();
                        if (sliderRef[0] != null) sliderRef[0].setValue(qp);
                        if (sliderValRef[0] != null) sliderValRef[0].setText(qp + "%");
                        refreshBatPreview.run();
                    });
            chipRow.addView(chip, weightLp());
        }
        controls.addView(chipRow);

        // Quick Force Stop Power Saving button
        LinearLayout pwrBtnRow = new LinearLayout(this);
        pwrBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        pwrBtnRow.setPadding(dp(16), dp(4), dp(16), dp(14));
        TextView stopPwrBtn = IosWidgets.createIosButton(
                this,
                t("Force Stop Battery App", "Bu\u1ed9c d\u1eebng \u1ee9ng d\u1ee5ng Pin"),
                IosWidgets.COLOR_IOS_GREEN,
                Color.WHITE,
                v -> forceStopPowerSaving());
        pwrBtnRow.addView(stopPwrBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        controls.addView(pwrBtnRow);

        refreshBatPreview.run();
        controls.setVisibility(initEnabled ? View.VISIBLE : View.GONE);
        card.addView(controls);

        return card;
    }

    // ==================== GUIDE & ABOUT CARD ====================

    private LinearLayout createGuideAndAboutCard() {
        LinearLayout card = IosWidgets.createGroupedCard(this);

        // How to Apply
        card.addView(IosWidgets.createCardHeaderRow(
                this,
                IosWidgets.ICON_BOOK,
                0xFF636366,
                t("How to Apply", "H\u01b0\u1edbng d\u1eabn \u00e1p d\u1ee5ng"),
                null));

        TextView steps = new TextView(this);
        steps.setText(t(
                "1. Enable About Phone in LSPosed and select System Settings (com.android.settings).\n"
                        + "2. Customize Banner/Background media, Device Logo LED, Hardware Specs, and Account Card RGB.\n"
                        + "3. Tap Force Stop Settings (or Apply at the top right), then open Settings.",
                "1. B\u1eadt m\u00f4-\u0111un About Phone trong LSPosed v\u00e0 ch\u1ecdn C\u00e0i \u0111\u1eb7t h\u1ec7 th\u1ed1ng (com.android.settings).\n"
                        + "2. T\u00f9y ch\u1ec9nh \u1ea2nh/Video, Logo LED, Th\u00f4ng s\u1ed1 \u0111i\u1ec7n tho\u1ea1i v\u00e0 Th\u1ebb T\u00e0i kho\u1ea3n vivo RGB.\n"
                        + "3. Nh\u1ea5n Bu\u1ed9c d\u1eebng C\u00e0i \u0111\u1eb7t (ho\u1eb7c \u00c1p d\u1ee5ng \u1edf g\u00f3c tr\u00ean ph\u1ea3i), sau \u0111\u00f3 m\u1edf l\u1ea1i C\u00e0i \u0111\u1eb7t."));
        steps.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        steps.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        steps.setLineSpacing(dp(3), 1.0f);
        steps.setPadding(dp(16), 0, dp(16), dp(14));
        card.addView(steps);

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createDetailRow(t("Version", "Phi\u00ean b\u1ea3n"), "About Phone \u2022 v3.7.0 (OS5, OS6 & OS7)"));

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(createDetailRow(t("Developer", "Ph\u00e1t tri\u1ec3n b\u1edfi"), "huyzxr"));

        card.addView(IosWidgets.createHairline(this, 16));
        card.addView(IosWidgets.createActionRow(
                this,
                t("Open GitHub (github.com/huyzxr)", "M\u1edf GitHub (github.com/huyzxr)"),
                IosWidgets.COLOR_IOS_BLUE,
                true,
                v -> openUrl(GITHUB_URL)));

        return card;
    }

    // ==================== REUSABLE iOS ACCORDION DRAWER BUILDER ====================

    private void addAccordionDrawer(
            LinearLayout parent,
            final ScrollView scroll,
            int iconType,
            int iconColor,
            String title,
            String subtitle,
            View bodyContent,
            String footerText,
            BadgeSupplier badgeSupplier) {
        final DrawerEntry entry = new DrawerEntry();
        entry.badgeSupplier = badgeSupplier;
        entry.expanded = false;

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wLp.bottomMargin = dp(10);
        entry.outerCard = wrapper;

        // Tappable iOS Drawer Header Row Card
        LinearLayout headerCard = IosWidgets.createGroupedCard(this);
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        headerRow.setPadding(dp(14), dp(12), dp(14), dp(12));

        IosWidgets.IosIconBadge icon = new IosWidgets.IosIconBadge(this, iconType, iconColor);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(32), dp(32));
        iconLp.rightMargin = dp(12);
        headerRow.addView(icon, iconLp);

        LinearLayout txtCol = new LinearLayout(this);
        txtCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tvTitle.setMaxLines(1);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        txtCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(this);
            tvSub.setText(subtitle);
            tvSub.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
            tvSub.setMaxLines(1);
            tvSub.setEllipsize(TextUtils.TruncateAt.END);
            tvSub.setPadding(0, dp(2), dp(6), 0);
            txtCol.addView(tvSub);
        }
        headerRow.addView(txtCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = new TextView(this);
        badge.setTextColor(IosWidgets.COLOR_IOS_GREEN);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        badge.setPadding(dp(8), dp(3), dp(8), dp(3));
        GradientDrawable bBg = new GradientDrawable();
        bBg.setCornerRadius(dp(9));
        bBg.setColor(0x2830D158);
        badge.setBackground(bBg);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.rightMargin = dp(8);
        headerRow.addView(badge, bLp);
        entry.badge = badge;
        updateDrawerBadge(entry);

        TextView chevron = new TextView(this);
        chevron.setText("\u203A");
        chevron.setTextColor(IosWidgets.COLOR_LABEL_TERTIARY);
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
        chevron.setGravity(Gravity.CENTER);
        chevron.setIncludeFontPadding(false);
        headerRow.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(22)));
        entry.chevron = chevron;

        IosWidgets.attachTouchDim(headerRow);
        headerCard.addView(headerRow);
        wrapper.addView(headerCard);

        // Collapsible Drawer Body Container
        LinearLayout bodyWrap = new LinearLayout(this);
        bodyWrap.setOrientation(LinearLayout.VERTICAL);
        bodyWrap.setPadding(0, dp(8), 0, dp(2));
        bodyWrap.addView(bodyContent);
        if (footerText != null && !footerText.isEmpty()) {
            bodyWrap.addView(IosWidgets.createSectionFooter(this, footerText));
        }
        bodyWrap.setVisibility(View.GONE);
        entry.bodyWrap = bodyWrap;
        wrapper.addView(bodyWrap);

        headerRow.setOnClickListener(v -> {
            boolean willOpen = !entry.expanded;
            // Accordion focus: smoothly collapse any previously open drawer
            for (DrawerEntry other : drawerEntries) {
                if (other != entry && other.expanded) {
                    other.expanded = false;
                    other.bodyWrap.setVisibility(View.GONE);
                    other.chevron.animate().rotation(0f).setDuration(180L).start();
                }
            }
            entry.expanded = willOpen;
            entry.bodyWrap.setVisibility(willOpen ? View.VISIBLE : View.GONE);
            entry.chevron.animate().rotation(willOpen ? 90f : 0f).setDuration(200L).start();
            if (willOpen && scroll != null) {
                scroll.post(() -> {
                    int targetY = Math.max(0, entry.outerCard.getTop() - dp(68));
                    scroll.smoothScrollTo(0, targetY);
                });
            }
        });

        drawerEntries.add(entry);
        parent.addView(wrapper, wLp);
    }

    // ==================== REUSABLE iOS ROW BUILDERS ====================

    private LinearLayout createDetailRow(String key, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(13), dp(16), dp(13));

        TextView k = new TextView(this);
        k.setText(key);
        k.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        k.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        row.addView(k, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        row.addView(v);
        return row;
    }

    private LinearLayout createIosSwitchRow(String label, boolean initial, BoolCallback cb) {
        return createIosSwitchRowWithHolder(label, initial, cb, null);
    }

    private LinearLayout createIosSwitchRowWithHolder(String label, boolean initial, BoolCallback cb, IosWidgets.IosSwitch[] holder) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(11), dp(16), dp(11));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        IosWidgets.IosSwitch sw = new IosWidgets.IosSwitch(this);
        sw.setCheckedSilent(initial);
        sw.setOnCheckedChangeListener((view, isChecked) -> cb.onChanged(isChecked));
        if (holder != null && holder.length > 0) {
            holder[0] = sw;
        }
        row.addView(sw);
        return row;
    }

    private LinearLayout createIosSliderRow(String label, String unit, int initial, int min, int max, int accentColor, IntCallback cb) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(10));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        header.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView valTv = new TextView(this);
        valTv.setText(initial + unit);
        valTv.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        valTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        valTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(valTv);
        box.addView(header);

        IosWidgets.IosSlider slider = new IosWidgets.IosSlider(this);
        slider.setRange(min, max);
        slider.setValue(initial);
        slider.setAccentColor(accentColor);
        slider.setOnValueChangeListener((val, fromUser) -> {
            valTv.setText(val + unit);
            if (fromUser) {
                cb.onChanged(val);
            }
        });
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(4);
        box.addView(slider, sLp);
        return box;
    }

    private EditText addIosGroupedInput(LinearLayout parent, String label, String hint, String initialValue) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(16), dp(9), dp(16), dp(9));

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        lbl.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        row.addView(lbl);

        EditText et = new EditText(this);
        et.setText(initialValue != null ? initialValue : "");
        et.setHint(hint);
        et.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        et.setHintTextColor(IosWidgets.COLOR_LABEL_TERTIARY);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        et.setBackground(null);
        et.setPadding(0, dp(3), 0, dp(2));
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                syncLiveAboutPreview();
            }
        });
        row.addView(et, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        parent.addView(row);
        return et;
    }

    private TextView createStatusChip() {
        TextView tv = new TextView(this);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setPadding(dp(12), dp(7), dp(12), dp(7));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(10));
        gd.setColor(0xFF141416);
        gd.setStroke(Math.max(1, dp(1) / 2), 0x18FFFFFF);
        tv.setBackground(gd);
        return tv;
    }

    private LinearLayout.LayoutParams weightLp() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private View hSpacer(int dpWidth) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(dpWidth), 1));
        return v;
    }

    private View vSpacer(int dpHeight) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dpHeight)));
        return v;
    }

    private int dp(int value) {
        return IosWidgets.dp(this, value);
    }

    private int getStatusBarHeight() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resId > 0) {
            int h = getResources().getDimensionPixelSize(resId);
            if (h > 0) return h;
        }
        return dp(36);
    }

    // ==================== ACTIONS & PERSISTENCE ====================

    private void reloadPngPreviewBitmaps() {
        if (previewPngLogoView == null) return;
        File bf = ConfigStore.getLogoBrandImageFile(this);
        File tf = ConfigStore.getLogoImageFile(this);
        Bitmap bBmp = (bf.exists() && bf.length() > 0) ? BitmapFactory.decodeFile(bf.getAbsolutePath()) : null;
        Bitmap tBmp = (tf.exists() && tf.length() > 0) ? BitmapFactory.decodeFile(tf.getAbsolutePath()) : null;
        previewPngLogoView.setBrandLogoBitmap(bBmp);
        previewPngLogoView.setLogoBitmap(tBmp);
        if (refreshLogoPreviewRunnable != null) {
            refreshLogoPreviewRunnable.run();
        }
    }

    private void clearBrandLogoImage() {
        File f = ConfigStore.getLogoBrandImageFile(this);
        if (f.exists()) f.delete();
        refreshMediaStatuses();
        reloadPngPreviewBitmaps();
        Toast.makeText(this, t("Brand logo PNG cleared", "\u0110\u00e3 x\u00f3a \u1ea3nh logo h\u00e3ng PNG"), Toast.LENGTH_SHORT).show();
    }

    private void clearLogoImage() {
        File f = ConfigStore.getLogoImageFile(this);
        if (f.exists()) f.delete();
        refreshMediaStatuses();
        reloadPngPreviewBitmaps();
        Toast.makeText(this, t("Model text PNG cleared", "\u0110\u00e3 x\u00f3a \u1ea3nh ch\u1eef PNG"), Toast.LENGTH_SHORT).show();
    }

    private void resetDeviceLogo(
            IosWidgets.IosSwitch enableSw,
            IosWidgets.IosSwitch hideBrandSw,
            IosWidgets.IosSwitch brandRgbSw,
            IosWidgets.IosSwitch textRgbSw,
            IosWidgets.IosSwitch whiteOutlineSw) {
        if (etLogoText != null) etLogoText.setText("");
        if (enableSw != null) enableSw.setChecked(false);
        if (hideBrandSw != null) hideBrandSw.setChecked(false);
        if (brandRgbSw != null) brandRgbSw.setChecked(false);
        if (textRgbSw != null) textRgbSw.setChecked(false);
        if (whiteOutlineSw != null) whiteOutlineSw.setChecked(false);
        File f = ConfigStore.getLogoImageFile(this);
        if (f.exists()) f.delete();
        File bf = ConfigStore.getLogoBrandImageFile(this);
        if (bf.exists()) bf.delete();
        ConfigStore.prefs(this).edit()
                .putBoolean(ConfigStore.KEY_LOGO_ENABLED, false)
                .putString(ConfigStore.KEY_LOGO_TEXT, "")
                .putBoolean(ConfigStore.KEY_LOGO_HIDE_BRAND, false)
                .putBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, false)
                .putBoolean(ConfigStore.KEY_BRAND_RGB_ENABLED, false)
                .putBoolean(ConfigStore.KEY_TEXT_RGB_ENABLED, false)
                .putBoolean(ConfigStore.KEY_LOGO_WHITE_OUTLINE, false)
                .apply();
        refreshMediaStatuses();
        reloadPngPreviewBitmaps();
        Toast.makeText(
                this,
                t("Restored original device logo \u2014 tap Apply",
                        "\u0110\u00e3 kh\u00f4i ph\u1ee5c logo m\u00e1y g\u1ed1c \u2014 nh\u1ea5n \u00c1p d\u1ee5ng"),
                Toast.LENGTH_LONG).show();
    }

    private boolean hasAnySpecText() {
        return !getTrimmed(etSpecCpu).isEmpty()
                || !getTrimmed(etSpecRam).isEmpty()
                || !getTrimmed(etSpecStorage).isEmpty()
                || !getTrimmed(etSpecCompress).isEmpty()
                || !getTrimmed(etSpecChip).isEmpty()
                || !getTrimmed(etSpecBattery).isEmpty();
    }

    private String getTrimmed(EditText et) {
        if (et == null || et.getText() == null) return "";
        return et.getText().toString().trim();
    }

    private void saveSpecsToPrefs(boolean showToast) {
        SharedPreferences sp = ConfigStore.prefs(this);
        SharedPreferences.Editor ed = sp.edit();
        if (etLogoText != null) {
            ed.putString(ConfigStore.KEY_LOGO_TEXT, getTrimmed(etLogoText));
        }
        if (etSpecCpu != null) {
            ed.putString(ConfigStore.KEY_SPECS_CPU, getTrimmed(etSpecCpu))
                    .putString(ConfigStore.KEY_SPECS_RAM, getTrimmed(etSpecRam))
                    .putString(ConfigStore.KEY_SPECS_STORAGE, getTrimmed(etSpecStorage))
                    .putString(ConfigStore.KEY_SPECS_COMPRESS, getTrimmed(etSpecCompress))
                    .putString(ConfigStore.KEY_SPECS_CHIP, getTrimmed(etSpecChip))
                    .putString(ConfigStore.KEY_SPECS_BATTERY, getTrimmed(etSpecBattery));
        }
        ed.apply();
        if (showToast) {
            Toast.makeText(
                    this,
                    t("Phone specs saved \u2014 tap Apply to restart Settings",
                            "\u0110\u00e3 l\u01b0u th\u00f4ng s\u1ed1 \u2014 nh\u1ea5n \u00c1p d\u1ee5ng \u0111\u1ec3 kh\u1edfi \u0111\u1ed9ng l\u1ea1i C\u00e0i \u0111\u1eb7t"),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void resetSpecs(IosWidgets.IosSwitch enableSwitch) {
        if (etSpecCpu != null) etSpecCpu.setText("");
        if (etSpecRam != null) etSpecRam.setText("");
        if (etSpecStorage != null) etSpecStorage.setText("");
        if (etSpecCompress != null) etSpecCompress.setText("");
        if (etSpecChip != null) etSpecChip.setText("");
        if (etSpecBattery != null) etSpecBattery.setText("");
        if (enableSwitch != null) enableSwitch.setChecked(false);
        SharedPreferences sp = ConfigStore.prefs(this);
        sp.edit()
                .putBoolean(ConfigStore.KEY_SPECS_ENABLED, false)
                .putString(ConfigStore.KEY_SPECS_CPU, "")
                .putString(ConfigStore.KEY_SPECS_RAM, "")
                .putString(ConfigStore.KEY_SPECS_STORAGE, "")
                .putString(ConfigStore.KEY_SPECS_COMPRESS, "")
                .putString(ConfigStore.KEY_SPECS_CHIP, "")
                .putString(ConfigStore.KEY_SPECS_BATTERY, "")
                .apply();
        Toast.makeText(
                this,
                t("Restored original phone specs \u2014 tap Apply",
                        "\u0110\u00e3 kh\u00f4i ph\u1ee5c th\u00f4ng s\u1ed1 g\u1ed1c \u2014 nh\u1ea5n \u00c1p d\u1ee5ng"),
                Toast.LENGTH_LONG).show();
    }

    private void openEditor(boolean isCard) {
        boolean has = isCard ? ConfigStore.hasCardMedia(this) : ConfigStore.hasBgMedia(this);
        if (!has) {
            Toast.makeText(
                    this,
                    t("Pick a video or image first", "H\u00e3y ch\u1ecdn video ho\u1eb7c \u1ea3nh tr\u01b0\u1edbc"),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        MediaEditorDialog.show(this, isCard, appLang, () -> {
            refreshMediaStatuses();
            Toast.makeText(
                    this,
                    t("Crop & rotate saved \u2014 tap Apply to restart Settings",
                            "\u0110\u00e3 l\u01b0u c\u1eaft & xoay \u2014 nh\u1ea5n \u00c1p d\u1ee5ng \u0111\u1ec3 kh\u1edfi \u0111\u1ed9ng l\u1ea1i C\u00e0i \u0111\u1eb7t"),
                    Toast.LENGTH_LONG).show();
        });
    }

    private void forceStopSettings() {
        new Thread(() -> {
            boolean success = false;
            try {
                Process p = Runtime.getRuntime().exec(new String[]{
                        "su", "-c",
                        "am force-stop " + SETTINGS_PKG + "; am force-stop " + BBK_ACCOUNT_PKG + "; am force-stop " + POWERSAVING_PKG
                });
                int code = p.waitFor();
                success = (code == 0);
            } catch (Throwable ignored) {
            }
            final boolean ok = success;
            runOnUiThread(() -> {
                if (ok) {
                    Toast.makeText(
                            this,
                            t("Settings force stopped! Open Settings \u2192 About phone.",
                                    "\u0110\u00e3 bu\u1ed9c d\u1eebng C\u00e0i \u0111\u1eb7t! H\u00e3y m\u1edf C\u00e0i \u0111\u1eb7t \u2192 Gi\u1edbi thi\u1ec7u v\u1ec1 \u0111i\u1ec7n tho\u1ea1i."),
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(
                            this,
                            t("Root not granted \u2014 opening Settings App Info to force stop manually.",
                                    "Ch\u01b0a c\u00f3 quy\u1ec1n Root \u2014 \u0111ang m\u1edf Th\u00f4ng tin C\u00e0i \u0111\u1eb7t \u0111\u1ec3 b\u1ea1n bu\u1ed9c d\u1eebng th\u1ee7 c\u00f4ng."),
                            Toast.LENGTH_LONG).show();
                    openSettingsAppInfo();
                }
            });
        }).start();
    }

    private void refreshBbkHookStatus() {
        if (this.bbkHookStatusView == null) return;
        long ts = ConfigStore.prefs(this).getLong(MediaBridgeProvider.KEY_LAST_BBK_HOOK_TS, 0L);
        if (ts > 0L) {
            this.bbkHookStatusView.setText(t(
                    "\u2713 Connected to vivo Account (com.bbk.account)",
                    "\u2713 \u0110\u00e3 k\u1ebft n\u1ed1i T\u00e0i kho\u1ea3n vivo (com.bbk.account)"));
            this.bbkHookStatusView.setTextColor(IosWidgets.COLOR_IOS_GREEN);
        } else {
            this.bbkHookStatusView.setText(t(
                    "\u26A0 Not hooked yet \u2014 enable \"vivo Account\" (com.bbk.account) in LSPosed",
                    "\u26A0 Ch\u01b0a nh\u1eadn hook \u2014 h\u00e3y t\u00edch \"T\u00e0i kho\u1ea3n vivo\" trong LSPosed r\u1ed3i m\u1edf l\u1ea1i"));
            this.bbkHookStatusView.setTextColor(IosWidgets.COLOR_IOS_ORANGE);
        }
    }

    private void forceStopVivoAccount() {
        new Thread(() -> {
            boolean success = false;
            try {
                Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "am force-stop " + BBK_ACCOUNT_PKG});
                int code = p.waitFor();
                success = (code == 0);
            } catch (Throwable ignored) {
            }
            final boolean ok = success;
            runOnUiThread(() -> {
                if (ok) {
                    Toast.makeText(
                            this,
                            t("vivo Account force stopped! Reopen Settings \u2192 vivo Account.",
                                    "\u0110\u00e3 bu\u1ed9c d\u1eebng T\u00e0i kho\u1ea3n vivo! H\u00e3y m\u1edf l\u1ea1i C\u00e0i \u0111\u1eb7t \u2192 T\u00e0i kho\u1ea3n vivo."),
                            Toast.LENGTH_LONG).show();
                } else {
                    try {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.parse("package:" + BBK_ACCOUNT_PKG));
                        startActivity(intent);
                    } catch (Throwable e) {
                        Toast.makeText(this, t("Cannot open vivo Account info", "Kh\u00f4ng th\u1ec3 m\u1edf th\u00f4ng tin T\u00e0i kho\u1ea3n vivo"), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }).start();
    }

    private void refreshPwrHookStatus() {
        if (this.pwrHookStatusView == null) return;
        long ts = ConfigStore.prefs(this).getLong(MediaBridgeProvider.KEY_LAST_PWR_HOOK_TS, 0L);
        if (ts > 0L) {
            this.pwrHookStatusView.setText(t(
                    "\u2713 Connected to Battery App (com.iqoo.powersaving)",
                    "\u2713 \u0110\u00e3 k\u1ebft n\u1ed1i \u1ee9ng d\u1ee5ng Pin (com.iqoo.powersaving)"));
            this.pwrHookStatusView.setTextColor(IosWidgets.COLOR_IOS_GREEN);
        } else {
            this.pwrHookStatusView.setText(t(
                    "\u26A0 Not hooked yet \u2014 enable \"Battery\" (com.iqoo.powersaving) in LSPosed",
                    "\u26A0 Ch\u01b0a nh\u1eadn hook \u2014 h\u00e3y t\u00edch \"Pin / Ti\u1ebft ki\u1ec7m pin\" trong LSPosed"));
            this.pwrHookStatusView.setTextColor(IosWidgets.COLOR_IOS_ORANGE);
        }
    }

    private void forceStopPowerSaving() {
        new Thread(() -> {
            boolean success = false;
            try {
                Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "am force-stop " + POWERSAVING_PKG});
                int code = p.waitFor();
                success = (code == 0);
            } catch (Throwable ignored) {
            }
            final boolean ok = success;
            runOnUiThread(() -> {
                if (ok) {
                    Toast.makeText(
                            this,
                            t("Battery app force stopped! Open Settings \u2192 Battery \u2192 Battery health.",
                                    "\u0110\u00e3 bu\u1ed9c d\u1eebng \u1ee9ng d\u1ee5ng Pin! H\u00e3y m\u1edf C\u00e0i \u0111\u1eb7t \u2192 Pin \u2192 S\u1ee9c kh\u1ecfe pin v\u00e0 s\u1ea1c."),
                            Toast.LENGTH_LONG).show();
                } else {
                    try {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.parse("package:" + POWERSAVING_PKG));
                        startActivity(intent);
                    } catch (Throwable e) {
                        Toast.makeText(this, t("Cannot open Battery app info", "Kh\u00f4ng th\u1ec3 m\u1edf th\u00f4ng tin \u1ee9ng d\u1ee5ng Pin"), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }).start();
    }

    private void openSettingsAppInfo() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + SETTINGS_PKG));
            startActivity(intent);
        } catch (Throwable e) {
            Toast.makeText(this, t("Cannot open Settings info", "Kh\u00f4ng th\u1ec3 m\u1edf th\u00f4ng tin C\u00e0i \u0111\u1eb7t"), Toast.LENGTH_SHORT).show();
        }
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable e) {
            Toast.makeText(this, t("Cannot open link", "Kh\u00f4ng th\u1ec3 m\u1edf li\u00ean k\u1ebft"), Toast.LENGTH_SHORT).show();
        }
    }

    private void pickMedia(int requestCode, String mimeType) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mimeType);
        startActivityForResult(intent, requestCode);
    }

    private void clearMedia(boolean isCard) {
        File vf = isCard ? ConfigStore.getCardVideoFile(this) : ConfigStore.getBgVideoFile(this);
        File imf = isCard ? ConfigStore.getCardImageFile(this) : ConfigStore.getBgImageFile(this);
        File pf = isCard ? ConfigStore.getCardPosterFile(this) : ConfigStore.getBgPosterFile(this);
        if (vf.exists()) vf.delete();
        if (imf.exists()) imf.delete();
        if (pf.exists()) pf.delete();
        SharedPreferences sp = ConfigStore.prefs(this);
        ConfigStore.resetTransform(sp, isCard);
        refreshMediaStatuses();
        String msg = isCard
                ? t("Card media cleared", "\u0110\u00e3 x\u00f3a \u1ea3nh / video th\u1ebb")
                : t("Background media cleared", "\u0110\u00e3 x\u00f3a \u1ea3nh / video n\u1ec1n");
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        if (requestCode == REQ_PICK_LOGO_IMAGE || requestCode == REQ_PICK_LOGO_BRAND_IMAGE) {
            final boolean isBrandPng = (requestCode == REQ_PICK_LOGO_BRAND_IMAGE);
            new Thread(() -> {
                try {
                    File dst = isBrandPng
                            ? ConfigStore.getLogoBrandImageFile(this)
                            : ConfigStore.getLogoImageFile(this);
                    saveLogoImagePng(uri, dst);
                    ConfigStore.prefs(this).edit()
                            .putString(ConfigStore.KEY_LOGO_MODE, ConfigStore.LOGO_MODE_IMAGE)
                            .putBoolean(ConfigStore.KEY_LOGO_ENABLED, true)
                            .apply();
                    runOnUiThread(() -> {
                        if (logoEnableSwitch != null && !logoEnableSwitch.isChecked()) {
                            logoEnableSwitch.setChecked(true);
                        }
                        refreshMediaStatuses();
                        reloadPngPreviewBitmaps();
                        Toast.makeText(
                                this,
                                isBrandPng
                                        ? t("Brand Logo PNG saved \u2014 tap Apply", "\u0110\u00e3 l\u01b0u \u1ea3nh Logo h\u00e3ng PNG \u2014 nh\u1ea5n \u00c1p d\u1ee5ng")
                                        : t("Model Text PNG saved \u2014 tap Apply", "\u0110\u00e3 l\u01b0u \u1ea3nh Ch\u1eef PNG \u2014 nh\u1ea5n \u00c1p d\u1ee5ng"),
                                Toast.LENGTH_LONG).show();
                    });
                } catch (Throwable tErr) {
                    runOnUiThread(() -> Toast.makeText(
                            this,
                            t("Import logo failed: ", "Nh\u1eadp \u1ea3nh logo th\u1ea5t b\u1ea1i: ") + tErr.getMessage(),
                            Toast.LENGTH_LONG).show());
                }
            }).start();
            return;
        }
        final boolean isCard = (requestCode == REQ_PICK_CARD_VIDEO || requestCode == REQ_PICK_CARD_IMAGE);
        final boolean isImage = (requestCode == REQ_PICK_CARD_IMAGE || requestCode == REQ_PICK_BG_IMAGE);

        new Thread(() -> {
            try {
                if (isImage) {
                    File dst = isCard ? ConfigStore.getCardImageFile(this) : ConfigStore.getBgImageFile(this);
                    File oldVideo = isCard ? ConfigStore.getCardVideoFile(this) : ConfigStore.getBgVideoFile(this);
                    File oldPoster = isCard ? ConfigStore.getCardPosterFile(this) : ConfigStore.getBgPosterFile(this);
                    saveImageNormalized(uri, dst);
                    if (oldVideo.exists()) oldVideo.delete();
                    if (oldPoster.exists()) oldPoster.delete();
                } else {
                    File dst = isCard ? ConfigStore.getCardVideoFile(this) : ConfigStore.getBgVideoFile(this);
                    File oldImg = isCard ? ConfigStore.getCardImageFile(this) : ConfigStore.getBgImageFile(this);
                    File posterDst = isCard ? ConfigStore.getCardPosterFile(this) : ConfigStore.getBgPosterFile(this);
                    try (InputStream in = getContentResolver().openInputStream(uri);
                         FileOutputStream out = new FileOutputStream(dst)) {
                        if (in == null) {
                            throw new IllegalStateException(t("Cannot open stream", "Kh\u00f4ng th\u1ec3 m\u1edf t\u1ec7p"));
                        }
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                        }
                        out.flush();
                    }
                    if (oldImg.exists()) oldImg.delete();
                    generateVideoPoster(dst, posterDst);
                }

                SharedPreferences sp = ConfigStore.prefs(this);
                sp.edit().putString(
                        isCard ? ConfigStore.KEY_CARD_MEDIA_TYPE : ConfigStore.KEY_BG_MEDIA_TYPE,
                        isImage ? ConfigStore.MEDIA_IMAGE : ConfigStore.MEDIA_VIDEO
                ).apply();
                ConfigStore.resetTransform(sp, isCard);

                runOnUiThread(() -> {
                    refreshMediaStatuses();
                    openEditor(isCard);
                });
            } catch (Throwable tErr) {
                runOnUiThread(() -> Toast.makeText(
                        this,
                        t("Import failed: ", "Nh\u1eadp t\u1ec7p th\u1ea5t b\u1ea1i: ") + tErr.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void generateVideoPoster(File videoFile, File posterFile) {
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        Bitmap frame = null;
        Bitmap scaled = null;
        try {
            mmr.setDataSource(videoFile.getAbsolutePath());
            frame = mmr.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (frame == null) {
                frame = mmr.getFrameAtTime(-1L);
            }
            if (frame != null) {
                int w = frame.getWidth();
                int h = frame.getHeight();
                int maxDim = 1080;
                Bitmap outBmp = frame;
                if (w > maxDim || h > maxDim) {
                    float s = Math.min((float) maxDim / w, (float) maxDim / h);
                    scaled = Bitmap.createScaledBitmap(frame, Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s)), true);
                    outBmp = scaled;
                }
                try (FileOutputStream out = new FileOutputStream(posterFile)) {
                    outBmp.compress(Bitmap.CompressFormat.JPEG, 82, out);
                    out.flush();
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (scaled != null && scaled != frame && !scaled.isRecycled()) {
                scaled.recycle();
            }
            if (frame != null && !frame.isRecycled()) {
                frame.recycle();
            }
            try {
                mmr.release();
            } catch (Throwable ignored) {
            }
        }
    }

    private void saveImageNormalized(Uri uri, File dst) throws Exception {
        ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
        Bitmap bmp = ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
            int w = info.getSize().getWidth();
            int h = info.getSize().getHeight();
            int maxDim = 2160;
            if (w > maxDim || h > maxDim) {
                float scale = Math.min((float) maxDim / w, (float) maxDim / h);
                decoder.setTargetSize(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
            }
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        try (FileOutputStream out = new FileOutputStream(dst)) {
            bmp.compress(Bitmap.CompressFormat.JPEG, 92, out);
            out.flush();
        } finally {
            bmp.recycle();
        }
    }

    private void saveLogoImagePng(Uri uri, File dst) throws Exception {
        ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
        Bitmap bmp = ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
            int w = info.getSize().getWidth();
            int h = info.getSize().getHeight();
            int maxDim = 1080;
            if (w > maxDim || h > maxDim) {
                float scale = Math.min((float) maxDim / w, (float) maxDim / h);
                decoder.setTargetSize(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
            }
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        try (FileOutputStream out = new FileOutputStream(dst)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
        } finally {
            bmp.recycle();
        }
    }

    private void refreshMediaStatuses() {
        updateStatusChip(cardStatusText, true);
        updateStatusChip(bgStatusText, false);
        updateLogoStatusChip();
        syncLiveAboutPreview();
    }

    private void updateLogoStatusChip() {
        if (logoBrandStatusText != null) {
            File brandFile = ConfigStore.getLogoBrandImageFile(this);
            if (brandFile.exists() && brandFile.length() > 0L) {
                logoBrandStatusText.setText(String.format(Locale.US, "%s \u2022 %s",
                        t("Brand Logo PNG ready", "\u0110\u00e3 ch\u1ecdn \u1ea3nh Logo h\u00e3ng"), formatSize(brandFile.length())));
                logoBrandStatusText.setTextColor(IosWidgets.COLOR_IOS_GREEN);
            } else {
                logoBrandStatusText.setText(t("No brand logo PNG selected", "Ch\u01b0a ch\u1ecdn \u1ea3nh Logo h\u00e3ng"));
                logoBrandStatusText.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
            }
        }
        if (logoStatusText != null) {
            File logoFile = ConfigStore.getLogoImageFile(this);
            if (logoFile.exists() && logoFile.length() > 0L) {
                logoStatusText.setText(String.format(Locale.US, "%s \u2022 %s",
                        t("Model Text PNG ready", "\u0110\u00e3 ch\u1ecdn \u1ea3nh Ch\u1eef t\u00ean m\u00e1y"), formatSize(logoFile.length())));
                logoStatusText.setTextColor(IosWidgets.COLOR_IOS_GREEN);
            } else {
                logoStatusText.setText(t("No model text PNG selected", "Ch\u01b0a ch\u1ecdn \u1ea3nh Ch\u1eef t\u00ean m\u00e1y"));
                logoStatusText.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
            }
        }
    }

    private void updateStatusChip(TextView tv, boolean isCard) {
        SharedPreferences sp = ConfigStore.prefs(this);
        File activeFile = ConfigStore.getActiveMediaFile(this, isCard);
        if (activeFile.exists() && activeFile.length() > 0L) {
            String type = ConfigStore.getMediaType(this, isCard);
            String typeLabel = ConfigStore.MEDIA_IMAGE.equals(type)
                    ? t("Image", "\u1ea2nh")
                    : t("Video", "Video");
            int rot = sp.getInt(isCard ? ConfigStore.KEY_CARD_ROTATION : ConfigStore.KEY_BG_ROTATION, 0);
            float zoom = sp.getFloat(isCard ? ConfigStore.KEY_CARD_ZOOM : ConfigStore.KEY_BG_ZOOM, 1.0f);
            tv.setText(String.format(Locale.US, "%s \u2022 %s \u2022 %d\u00B0 \u2022 %.2fx",
                    typeLabel, formatSize(activeFile.length()), rot, zoom));
            tv.setTextColor(IosWidgets.COLOR_IOS_GREEN);
        } else {
            tv.setText(isCard
                    ? t("No card video or image selected", "Ch\u01b0a ch\u1ecdn \u1ea3nh / video th\u1ebb")
                    : t("No background video or image selected", "Ch\u01b0a ch\u1ecdn \u1ea3nh / video n\u1ec1n"));
            tv.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        }
    }

    private String formatSize(long bytes) {
        return String.format(Locale.US, "%.2f MB", bytes / 1048576.0);
    }
}
