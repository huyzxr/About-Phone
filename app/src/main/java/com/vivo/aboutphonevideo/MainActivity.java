package com.vivo.aboutphonevideo;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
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
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_PICK_CARD_VIDEO = 1001;
    private static final int REQ_PICK_BG_VIDEO = 1002;
    private static final int REQ_PICK_CARD_IMAGE = 1003;
    private static final int REQ_PICK_BG_IMAGE = 1004;
    private static final int REQ_PICK_LOGO_IMAGE = 1005;

    private static final String KEY_APP_LANG = "app_lang";
    private static final String LANG_EN = "en";
    private static final String LANG_VI = "vi";
    private static final String GITHUB_URL = "https://github.com/huyzxr";
    private static final String SETTINGS_PKG = "com.android.settings";

    private TextView cardStatusText;
    private TextView bgStatusText;
    private TextView logoStatusText;
    private EditText etLogoText;
    private Switch logoEnableSwitch;
    private AccountCardHook.RgbCardDrawable accPreviewDrawable;
    private EditText etSpecCpu;
    private EditText etSpecRam;
    private EditText etSpecStorage;
    private EditText etSpecCompress;
    private EditText etSpecChip;
    private EditText etSpecBattery;
    private boolean isVi;

    private interface BoolCallback {
        void onChanged(boolean value);
    }

    private interface IntCallback {
        void onChanged(int value);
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
        this.isVi = LANG_VI.equals(sp.getString(KEY_APP_LANG, LANG_EN));
        setupEdgeToEdge();
        setContentView(buildLiquidGlassUi());
        refreshMediaStatuses();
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
        RgbLogoEffect.resumeAll();
        if (accPreviewDrawable != null && ConfigStore.prefs(this).getBoolean(ConfigStore.KEY_ACC_RGB_ENABLED, false)) {
            accPreviewDrawable.resumeOrStart();
        }
    }

    @Override
    protected void onPause() {
        RgbLogoEffect.pauseAll();
        if (accPreviewDrawable != null) {
            accPreviewDrawable.pause();
        }
        saveSpecsToPrefs(false);
        super.onPause();
    }

    private String t(String en, String vi) {
        return isVi ? vi : en;
    }

    private void setLanguage(String lang) {
        SharedPreferences sp = ConfigStore.prefs(this);
        String current = sp.getString(KEY_APP_LANG, LANG_EN);
        if (current.equals(lang)) {
            return;
        }
        saveSpecsToPrefs(false);
        sp.edit().putString(KEY_APP_LANG, lang).apply();
        recreate();
    }

    private void setupEdgeToEdge() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        int bgColor = Color.parseColor("#0A0F1F");
        w.setStatusBarColor(bgColor);
        w.setNavigationBarColor(bgColor);
    }

    private View buildLiquidGlassUi() {
        FrameLayout root = new FrameLayout(this);
        root.addView(
                new AmbientOrbBackground(this),
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        content.setPadding(pad, dp(42), pad, dp(36));

        // App Title ("About Phone")
        TextView title = new TextView(this);
        title.setText("About Phone");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        content.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(t(
                "OriginOS 5 & 6 \u2022 Companion module for Vivo Tool",
                "OriginOS 5 & 6 \u2022 Mô-đun bổ trợ cho Vivo Tool"));
        subtitle.setTextColor(Color.parseColor("#B8C7E8"));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        subtitle.setPadding(0, dp(4), 0, dp(14));
        content.addView(subtitle);

        // Language switcher bar (English / Tiếng Việt)
        content.addView(createLanguageSwitcherRow());

        SharedPreferences sp = ConfigStore.prefs(this);

        // Top Card: Module Activation Status + Force Stop Settings button
        content.addView(createModuleStatusCard(sp), cardLayoutParams());

        // Card 1: About Phone Image / Video
        LinearLayout card1 = createGlassCard();
        card1.addView(createCardTitle(t(
                "About Phone Image / Video",
                "Ảnh / Video thẻ Giới thiệu điện thoại")));
        card1.addView(createCardDesc(t(
                "Replaces the stock OriginOS 5 / 6 banner with a looping video or custom image (supports crop & rotate).",
                "Thay thế ảnh biểu ngữ OriginOS 5 / 6 mặc định bằng video lặp lại hoặc ảnh tùy chỉnh (hỗ trợ cắt & xoay).")));

        card1.addView(createSwitchRow(
                t("Enable card media", "Bật ảnh / video thẻ"),
                sp.getBoolean(ConfigStore.KEY_CARD_ENABLED, true),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_CARD_ENABLED, checked).apply()));

        cardStatusText = createStatusChip();
        card1.addView(cardStatusText);

        LinearLayout cardPickRow = new LinearLayout(this);
        cardPickRow.setOrientation(LinearLayout.HORIZONTAL);
        cardPickRow.setPadding(0, dp(10), 0, dp(8));
        cardPickRow.addView(createPillButton(
                t("Pick Video", "Chọn video"),
                "#4E8CFF",
                v -> pickMedia(REQ_PICK_CARD_VIDEO, "video/*")));
        cardPickRow.addView(hSpacer(8));
        cardPickRow.addView(createPillButton(
                t("Pick Image", "Chọn ảnh"),
                "#18A8B8",
                v -> pickMedia(REQ_PICK_CARD_IMAGE, "image/*")));
        card1.addView(cardPickRow);

        LinearLayout cardEditRow = new LinearLayout(this);
        cardEditRow.setOrientation(LinearLayout.HORIZONTAL);
        cardEditRow.setPadding(0, 0, 0, dp(12));
        cardEditRow.addView(createPillButton(
                t("Crop & Rotate", "Cắt & Xoay"),
                "#3B5BDB",
                v -> openEditor(true)));
        cardEditRow.addView(hSpacer(8));
        cardEditRow.addView(createPillButton(
                t("Clear", "Xóa"),
                "#33FFFFFF",
                v -> clearMedia(true)));
        card1.addView(cardEditRow);

        card1.addView(createSwitchRow(
                t("Mute card video", "Tắt tiếng video ảnh thẻ"),
                sp.getBoolean(ConfigStore.KEY_CARD_MUTED, true),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_CARD_MUTED, checked).apply()));

        card1.addView(createSliderRow(
                t("Card volume", "Âm lượng video thẻ"),
                "%",
                sp.getInt(ConfigStore.KEY_CARD_VOLUME, 60),
                100,
                val -> sp.edit().putInt(ConfigStore.KEY_CARD_VOLUME, val).apply()));

        card1.addView(createSliderRow(
                t("Corner radius", "Bo góc"),
                "dp",
                sp.getInt(ConfigStore.KEY_CARD_CORNER_DP, 18),
                36,
                val -> sp.edit().putInt(ConfigStore.KEY_CARD_CORNER_DP, val).apply()));

        content.addView(card1, cardLayoutParams());

        // Card 2: About Phone Background Image / Video
        LinearLayout card2 = createGlassCard();
        card2.addView(createCardTitle(t(
                "About Phone Background",
                "Hình nền Giới thiệu điện thoại")));
        card2.addView(createCardDesc(t(
                "Displays a full-screen looping video or custom photo behind the About Phone page with readable dim & glass cards.",
                "Hiển thị video lặp lại hoặc ảnh toàn màn hình phía sau trang Giới thiệu điện thoại với lớp phủ tối và thẻ kính dễ đọc.")));

        card2.addView(createSwitchRow(
                t("Enable background media", "Bật ảnh / video nền"),
                sp.getBoolean(ConfigStore.KEY_BG_ENABLED, true),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_BG_ENABLED, checked).apply()));

        bgStatusText = createStatusChip();
        card2.addView(bgStatusText);

        LinearLayout bgPickRow = new LinearLayout(this);
        bgPickRow.setOrientation(LinearLayout.HORIZONTAL);
        bgPickRow.setPadding(0, dp(10), 0, dp(8));
        bgPickRow.addView(createPillButton(
                t("Pick Video", "Chọn video"),
                "#8B6BFF",
                v -> pickMedia(REQ_PICK_BG_VIDEO, "video/*")));
        bgPickRow.addView(hSpacer(8));
        bgPickRow.addView(createPillButton(
                t("Pick Image", "Chọn ảnh"),
                "#B85CD6",
                v -> pickMedia(REQ_PICK_BG_IMAGE, "image/*")));
        card2.addView(bgPickRow);

        LinearLayout bgEditRow = new LinearLayout(this);
        bgEditRow.setOrientation(LinearLayout.HORIZONTAL);
        bgEditRow.setPadding(0, 0, 0, dp(12));
        bgEditRow.addView(createPillButton(
                t("Crop & Rotate", "Cắt & Xoay"),
                "#6741D9",
                v -> openEditor(false)));
        bgEditRow.addView(hSpacer(8));
        bgEditRow.addView(createPillButton(
                t("Clear", "Xóa"),
                "#33FFFFFF",
                v -> clearMedia(false)));
        card2.addView(bgEditRow);

        card2.addView(createSwitchRow(
                t("Mute background video", "Tắt tiếng video nền"),
                sp.getBoolean(ConfigStore.KEY_BG_MUTED, true),
                checked -> sp.edit().putBoolean(ConfigStore.KEY_BG_MUTED, checked).apply()));

        card2.addView(createSliderRow(
                t("Background volume", "Âm lượng video nền"),
                "%",
                sp.getInt(ConfigStore.KEY_BG_VOLUME, 40),
                100,
                val -> sp.edit().putInt(ConfigStore.KEY_BG_VOLUME, val).apply()));

        card2.addView(createSliderRow(
                t("Dark scrim dim", "Độ tối lớp phủ nền"),
                "%",
                sp.getInt(ConfigStore.KEY_BG_DIM_ALPHA, 35),
                85,
                val -> sp.edit().putInt(ConfigStore.KEY_BG_DIM_ALPHA, val).apply()));

        card2.addView(createSliderRow(
                t("Info card opacity", "Độ mờ thẻ thông tin"),
                "%",
                sp.getInt(ConfigStore.KEY_BG_CARD_ALPHA, 75),
                100,
                val -> sp.edit().putInt(ConfigStore.KEY_BG_CARD_ALPHA, val).apply()));

        content.addView(card2, cardLayoutParams());

        // Card 3: Device Logo & Model Name
        content.addView(createDeviceLogoCard(sp), cardLayoutParams());

        // Card 4: Custom Phone Specifications
        content.addView(createPhoneSpecsCard(sp), cardLayoutParams());

        // Card 5: Vivo Account Card RGB (Settings Homepage)
        content.addView(createAccountCardRgbCard(sp), cardLayoutParams());

        // Card 6: How to Apply
        LinearLayout card3 = createGlassCard();
        card3.addView(createCardTitle(t("How to Apply", "Hướng dẫn áp dụng")));
        card3.addView(createCardDesc(t(
                "1. Enable this module in LSPosed and select System Settings (com.android.settings).\n"
                        + "2. Pick a Video or Image for Card/Background, customize Device Logo & Phone Specs.\n"
                        + "3. Tap Force Stop Settings at the top, then open Settings \u2192 About phone.",
                "1. Bật mô-đun này trong LSPosed và chọn Cài đặt hệ thống (com.android.settings).\n"
                        + "2. Chọn Video/Ảnh cho Thẻ/Nền, tùy chỉnh Logo tên máy & Thông số điện thoại.\n"
                        + "3. Nhấn Buộc dừng Cài đặt ở đầu ứng dụng rồi mở Cài đặt \u2192 Giới thiệu về điện thoại.")));
        content.addView(card3, cardLayoutParams());

        // Card 6: About App & GitHub
        LinearLayout card4 = createGlassCard();
        card4.addView(createCardTitle(t("About App", "Giới thiệu ứng dụng")));

        TextView appMeta = new TextView(this);
        appMeta.setText("About Phone \u2022 v2.5.6 (OS5 & OS6)");
        appMeta.setTextColor(Color.parseColor("#8CF0B6"));
        appMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        appMeta.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        appMeta.setPadding(0, dp(6), 0, dp(4));
        card4.addView(appMeta);

        card4.addView(createCardDesc(t(
                "About Phone is a lightweight LSPosed module supporting both OriginOS 5 and OriginOS 6. Customize your About Phone banner, full-screen background (Videos or Images with Crop & Rotate), device logo, and hardware specifications.\n\n"
                        + "Maintained & localized by huyzxr.",
                "About Phone là mô-đun LSPosed gọn nhẹ hỗ trợ cả OriginOS 5 và OriginOS 6. Tùy biến ảnh thẻ, hình nền toàn màn hình (Video hoặc Ảnh kèm Cắt & Xoay), logo tên máy và thông số cấu hình trong Giới thiệu điện thoại.\n\n"
                        + "Phát triển & Việt hóa bởi huyzxr.")));

        TextView repoChip = createStatusChip();
        repoChip.setText("GitHub: https://github.com/huyzxr");
        repoChip.setTextColor(Color.parseColor("#B8D4FF"));
        card4.addView(repoChip);

        LinearLayout githubBtnRow = new LinearLayout(this);
        githubBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        githubBtnRow.setPadding(0, dp(12), 0, dp(2));
        githubBtnRow.addView(createPillButton(
                t("Open GitHub (huyzxr)", "Mở GitHub (huyzxr)"),
                "#4E8CFF",
                v -> openUrl(GITHUB_URL)));
        card4.addView(githubBtnRow);

        content.addView(card4, cardLayoutParams());

        scroll.addView(content);
        root.addView(scroll);
        return root;
    }

    private View hSpacer(int dpWidth) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(dpWidth), 1));
        return v;
    }

    private View createDeviceLogoCard(SharedPreferences sp) {
        LinearLayout card = createGlassCard();
        card.addView(createCardTitle(t(
                "Device Logo & Title",
                "Logo & Tên máy (iQOO / vivo)")));
        card.addView(createCardDesc(t(
                "Customize the large device model logo below the banner (e.g. \"iQOO Z9 Turbo\"). Edit text, hide the stock brand mark, or replace it with a transparent PNG logo.",
                "Tùy chỉnh dòng logo tên máy lớn dưới ảnh thẻ (VD: \"iQOO Z9 Turbo\"). Có thể đổi chữ, ẩn logo hãng gốc, hoặc thay bằng ảnh logo PNG trong suốt.")));

        final Switch[] logoEnableHolder = new Switch[1];
        LinearLayout swRow = new LinearLayout(this);
        swRow.setOrientation(LinearLayout.HORIZONTAL);
        swRow.setGravity(Gravity.CENTER_VERTICAL);
        swRow.setPadding(0, dp(6), 0, dp(8));

        TextView swLbl = new TextView(this);
        swLbl.setText(t("Enable custom logo / title", "Bật tùy chỉnh logo / tên máy"));
        swLbl.setTextColor(Color.WHITE);
        swLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        swRow.addView(swLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(sp.getBoolean(ConfigStore.KEY_LOGO_ENABLED, false));
        sw.setOnCheckedChangeListener((btn, isChecked) ->
                sp.edit().putBoolean(ConfigStore.KEY_LOGO_ENABLED, isChecked).apply());
        logoEnableHolder[0] = sw;
        this.logoEnableSwitch = sw;
        swRow.addView(sw);
        card.addView(swRow);

        // Mode switcher: Text Mode | Image Mode (PNG)
        String curMode = sp.getString(ConfigStore.KEY_LOGO_MODE, ConfigStore.LOGO_MODE_TEXT);
        boolean isImgMode = ConfigStore.LOGO_MODE_IMAGE.equals(curMode);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setPadding(0, dp(2), 0, dp(10));

        final LinearLayout textPanel = new LinearLayout(this);
        textPanel.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout imagePanel = new LinearLayout(this);
        imagePanel.setOrientation(LinearLayout.VERTICAL);

        final TextView[] modeTabs = new TextView[2];
        modeTabs[0] = createLangChip(t("Text Logo", "Chế độ chữ"), !isImgMode, v -> {
            sp.edit().putString(ConfigStore.KEY_LOGO_MODE, ConfigStore.LOGO_MODE_TEXT).apply();
            styleModeTab(modeTabs[0], true);
            styleModeTab(modeTabs[1], false);
            textPanel.setVisibility(View.VISIBLE);
            imagePanel.setVisibility(View.GONE);
        });
        modeTabs[1] = createLangChip(t("PNG Image Logo", "Chế độ ảnh PNG"), isImgMode, v -> {
            sp.edit().putString(ConfigStore.KEY_LOGO_MODE, ConfigStore.LOGO_MODE_IMAGE).apply();
            styleModeTab(modeTabs[0], false);
            styleModeTab(modeTabs[1], true);
            textPanel.setVisibility(View.GONE);
            imagePanel.setVisibility(View.VISIBLE);
        });

        LinearLayout pillGroup = new LinearLayout(this);
        pillGroup.setOrientation(LinearLayout.HORIZONTAL);
        pillGroup.setPadding(dp(4), dp(4), dp(4), dp(4));
        GradientDrawable groupBg = new GradientDrawable();
        groupBg.setCornerRadius(dp(22));
        groupBg.setColor(Color.argb(38, 255, 255, 255));
        groupBg.setStroke(dp(1), Color.argb(65, 255, 255, 255));
        pillGroup.setBackground(groupBg);
        pillGroup.addView(modeTabs[0]);
        pillGroup.addView(hSpacer(4));
        pillGroup.addView(modeTabs[1]);
        modeRow.addView(pillGroup);
        card.addView(modeRow);

        // Text Mode Panel
        etLogoText = addSpecInput(textPanel,
                t("Custom model text", "Chữ hiển thị tên máy"),
                t("e.g. 13 Ultra  or  vivo X200 Pro", "VD: 13 Ultra  hoặc  vivo X200 Pro"),
                sp.getString(ConfigStore.KEY_LOGO_TEXT, ""));

        final Switch[] hideBrandHolder = new Switch[1];
        LinearLayout hideRow = new LinearLayout(this);
        hideRow.setOrientation(LinearLayout.HORIZONTAL);
        hideRow.setGravity(Gravity.CENTER_VERTICAL);
        hideRow.setPadding(0, dp(10), 0, dp(4));

        TextView hideLbl = new TextView(this);
        hideLbl.setText(t("Hide stock brand icon (iQOO / vivo)", "Ẩn logo hãng gốc (iQOO / vivo)"));
        hideLbl.setTextColor(Color.parseColor("#D9E4FA"));
        hideLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        hideRow.addView(hideLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch hideSw = new Switch(this);
        hideSw.setChecked(sp.getBoolean(ConfigStore.KEY_LOGO_HIDE_BRAND, false));
        hideSw.setOnCheckedChangeListener((btn, isChecked) ->
                sp.edit().putBoolean(ConfigStore.KEY_LOGO_HIDE_BRAND, isChecked).apply());
        hideBrandHolder[0] = hideSw;
        hideRow.addView(hideSw);
        textPanel.addView(hideRow);

        TextView textTip = new TextView(this);
        textTip.setText(t(
                "Tip: Leave \"Hide stock brand icon\" OFF to keep the iQOO logo and change only the model name (e.g. iQOO 15 Ultra).",
                "Mẹo: Tắt \"Ẩn logo hãng gốc\" nếu muốn giữ chữ iQOO gốc và chỉ đổi phần tên máy (VD: iQOO 15 Ultra)."));
        textTip.setTextColor(Color.parseColor("#9FB0CF"));
        textTip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        textTip.setPadding(0, dp(2), 0, dp(6));
        textPanel.addView(textTip);

        // Image Mode Panel
        logoStatusText = createStatusChip();
        imagePanel.addView(logoStatusText);

        LinearLayout imgBtnRow = new LinearLayout(this);
        imgBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        imgBtnRow.setPadding(0, dp(10), 0, dp(8));
        imgBtnRow.addView(createPillButton(
                t("Pick Logo (PNG)", "Chọn ảnh logo (PNG)"),
                "#18A8B8",
                v -> pickMedia(REQ_PICK_LOGO_IMAGE, "image/*")));
        imgBtnRow.addView(hSpacer(8));
        imgBtnRow.addView(createPillButton(
                t("Clear Logo", "Xóa ảnh"),
                "#33FFFFFF",
                v -> clearLogoImage()));
        imagePanel.addView(imgBtnRow);

        int savedH = Math.max(24, Math.min(96, sp.getInt(ConfigStore.KEY_LOGO_HEIGHT_DP, 44)));
        imagePanel.addView(createSliderRowOffset(
                t("Logo height", "Chiều cao logo"),
                "dp",
                savedH,
                24,
                96,
                val -> sp.edit().putInt(ConfigStore.KEY_LOGO_HEIGHT_DP, val).apply()));

        textPanel.setVisibility(isImgMode ? View.GONE : View.VISIBLE);
        imagePanel.setVisibility(isImgMode ? View.VISIBLE : View.GONE);
        card.addView(textPanel);
        card.addView(imagePanel);

        // Divider + Evolution X style RGB LED section
        View div = new View(this);
        div.setBackgroundColor(Color.argb(45, 255, 255, 255));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        divLp.topMargin = dp(10);
        divLp.bottomMargin = dp(10);
        card.addView(div, divLp);

        final Switch[] rgbEnableHolder = new Switch[1];
        final Switch[] whiteOutlineHolder = new Switch[1];
        final int[] rgbStyleState = new int[]{sp.getInt(ConfigStore.KEY_LOGO_RGB_STYLE, RgbLogoEffect.STYLE_RAINBOW)};
        final int[] rgbSpeedState = new int[]{sp.getInt(ConfigStore.KEY_LOGO_RGB_SPEED, 5)};
        final int[] rgbGlowState = new int[]{sp.getInt(ConfigStore.KEY_LOGO_RGB_GLOW, 65)};
        final int[] outlineSpeedState = new int[]{sp.getInt(ConfigStore.KEY_LOGO_OUTLINE_SPEED, rgbSpeedState[0])};
        final int[] outlineGlowState = new int[]{sp.getInt(ConfigStore.KEY_LOGO_OUTLINE_GLOW, sp.getInt(ConfigStore.KEY_LOGO_RGB_GLOW, 70))};

        // Live RGB / Hollow Outline Preview Box
        FrameLayout previewBox = new FrameLayout(this);
        previewBox.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable prevBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#1D2B58"), Color.parseColor("#2A1B47"), Color.parseColor("#0D1528")});
        prevBg.setCornerRadius(dp(16));
        prevBg.setStroke(dp(1), Color.argb(72, 255, 255, 255));
        previewBox.setBackground(prevBg);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prevLp.topMargin = dp(8);
        prevLp.bottomMargin = dp(8);

        final TextView previewTv = new TextView(this);
        String initPreview = getTrimmed(etLogoText);
        String initPreviewText = initPreview.isEmpty() ? "iQOO Z9 Turbo" : initPreview;
        previewTv.setText(initPreviewText);
        previewTv.setTextColor(Color.WHITE);
        previewTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f);
        previewTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        previewTv.setGravity(Gravity.CENTER);
        previewTv.setPadding(0, dp(6), 0, dp(6));
        previewBox.addView(previewTv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        boolean initRgbOn = sp.getBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, false);
        boolean initWhiteOutline = sp.getBoolean(ConfigStore.KEY_LOGO_WHITE_OUTLINE, false);

        final RgbLogoEffect.HollowTraceTextView previewHollow = new RgbLogoEffect.HollowTraceTextView(
                this,
                initPreviewText,
                TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 25f, getResources().getDisplayMetrics()),
                Typeface.create("sans-serif-medium", Typeface.BOLD),
                null,
                0,
                initRgbOn,
                rgbStyleState[0],
                initWhiteOutline,
                rgbSpeedState[0],
                rgbGlowState[0],
                outlineSpeedState[0],
                outlineGlowState[0]);
        previewHollow.setVisibility(View.GONE);
        previewBox.addView(previewHollow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        final LinearLayout ledStylePanel = new LinearLayout(this);
        ledStylePanel.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout outlineControlsPanel = new LinearLayout(this);
        outlineControlsPanel.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout ledSharedControls = new LinearLayout(this);
        ledSharedControls.setOrientation(LinearLayout.VERTICAL);

        final Runnable refreshPreview = () -> {
            String txt = getTrimmed(etLogoText);
            String shown = txt.isEmpty() ? "iQOO Z9 Turbo" : txt;
            previewTv.setText(shown);
            previewHollow.setText(shown);
            boolean rgbOn = rgbEnableHolder[0] != null && rgbEnableHolder[0].isChecked();
            boolean outlineOn = whiteOutlineHolder[0] != null && whiteOutlineHolder[0].isChecked();
            boolean anyLed = rgbOn || outlineOn;
            ledStylePanel.setVisibility(rgbOn ? View.VISIBLE : View.GONE);
            outlineControlsPanel.setVisibility(outlineOn ? View.VISIBLE : View.GONE);
            ledSharedControls.setVisibility(anyLed ? View.VISIBLE : View.GONE);

            if (outlineOn || (rgbOn && rgbStyleState[0] == RgbLogoEffect.STYLE_HOLLOW_WHITE)) {
                RgbLogoEffect.detachFromText(previewTv);
                previewTv.setVisibility(View.GONE);
                previewHollow.setVisibility(View.VISIBLE);
                previewHollow.updateConfig(rgbOn, rgbStyleState[0], outlineOn,
                        rgbSpeedState[0], rgbGlowState[0], outlineSpeedState[0], outlineGlowState[0]);
            } else if (rgbOn) {
                previewHollow.setVisibility(View.GONE);
                previewTv.setVisibility(View.VISIBLE);
                RgbLogoEffect.attachToText(previewTv, null, rgbStyleState[0], rgbSpeedState[0], rgbGlowState[0]);
            } else {
                previewHollow.setVisibility(View.GONE);
                previewTv.setVisibility(View.VISIBLE);
                RgbLogoEffect.detachFromText(previewTv);
                previewTv.setTextColor(Color.WHITE);
            }
        };

        etLogoText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String txt = getTrimmed(etLogoText);
                String shown = txt.isEmpty() ? "iQOO Z9 Turbo" : txt;
                previewTv.setText(shown);
                previewHollow.setText(shown);
            }
        });

        // Switch 1: RGB / Fill LED effect
        LinearLayout rgbSwRow = new LinearLayout(this);
        rgbSwRow.setOrientation(LinearLayout.HORIZONTAL);
        rgbSwRow.setGravity(Gravity.CENTER_VERTICAL);
        rgbSwRow.setPadding(0, dp(2), 0, dp(4));

        TextView rgbLbl = new TextView(this);
        rgbLbl.setText(t("RGB LED color effect (Evo X)", "Hiệu ứng màu LED RGB (Evo X)"));
        rgbLbl.setTextColor(Color.WHITE);
        rgbLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        rgbSwRow.addView(rgbLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch rgbSw = new Switch(this);
        rgbSw.setChecked(initRgbOn);
        rgbSw.setOnCheckedChangeListener((btn, isChecked) -> {
            sp.edit().putBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, isChecked).apply();
            if (isChecked && logoEnableHolder[0] != null && !logoEnableHolder[0].isChecked()) {
                logoEnableHolder[0].setChecked(true);
            }
            refreshPreview.run();
        });
        rgbEnableHolder[0] = rgbSw;
        rgbSwRow.addView(rgbSw);
        card.addView(rgbSwRow);

        // Switch 2 (INDEPENDENT): White glowing outline beam combinable with ALL LED effects!
        LinearLayout outlineSwRow = new LinearLayout(this);
        outlineSwRow.setOrientation(LinearLayout.HORIZONTAL);
        outlineSwRow.setGravity(Gravity.CENTER_VERTICAL);
        outlineSwRow.setPadding(0, dp(2), 0, dp(6));

        TextView outlineLbl = new TextView(this);
        outlineLbl.setText(t("White LED outline beam", "Viền LED trắng chạy quanh chữ"));
        outlineLbl.setTextColor(Color.WHITE);
        outlineLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        outlineSwRow.addView(outlineLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch outlineSw = new Switch(this);
        outlineSw.setChecked(initWhiteOutline);
        outlineSw.setOnCheckedChangeListener((btn, isChecked) -> {
            sp.edit().putBoolean(ConfigStore.KEY_LOGO_WHITE_OUTLINE, isChecked).apply();
            if (isChecked && logoEnableHolder[0] != null && !logoEnableHolder[0].isChecked()) {
                logoEnableHolder[0].setChecked(true);
            }
            refreshPreview.run();
        });
        whiteOutlineHolder[0] = outlineSw;
        outlineSwRow.addView(outlineSw);
        card.addView(outlineSwRow);

        // Panel A: Logo Fill LED Style + independent Logo LED Speed & Glow
        TextView styleLbl = new TextView(this);
        styleLbl.setText(t("LED color style (inside logo)", "Kiểu màu bên trong chữ / logo"));
        styleLbl.setTextColor(Color.parseColor("#D9E4FA"));
        styleLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        styleLbl.setPadding(dp(2), dp(2), 0, dp(6));
        ledStylePanel.addView(styleLbl);

        final TextView[] styleChips = new TextView[4];
        String[] styleNames = new String[]{
                t("Rainbow (Evo X)", "Cầu vồng (Evo X)"),
                t("Cyber Neon", "Neon Tím-Xanh"),
                t("Fire Gold", "Lửa Vàng"),
                t("Transparent", "Trong suốt (Rỗng)")
        };
        for (int i = 0; i < 4; i++) {
            final int styleIdx = i;
            styleChips[i] = createLangChip(styleNames[i], rgbStyleState[0] == i, v -> {
                rgbStyleState[0] = styleIdx;
                sp.edit().putInt(ConfigStore.KEY_LOGO_RGB_STYLE, styleIdx).apply();
                if (styleIdx == RgbLogoEffect.STYLE_HOLLOW_WHITE
                        && whiteOutlineHolder[0] != null && !whiteOutlineHolder[0].isChecked()) {
                    whiteOutlineHolder[0].setChecked(true);
                }
                for (int j = 0; j < 4; j++) {
                    styleModeTab(styleChips[j], j == styleIdx);
                }
                refreshPreview.run();
            });
            styleChips[i].setGravity(Gravity.CENTER);
            styleChips[i].setSingleLine(true);
            styleChips[i].setEllipsize(TextUtils.TruncateAt.END);
            if (rgbStyleState[0] != i) {
                GradientDrawable idleBg = new GradientDrawable();
                idleBg.setCornerRadius(dp(18));
                idleBg.setColor(Color.argb(32, 255, 255, 255));
                styleChips[i].setBackground(idleBg);
            }
        }
        for (int row = 0; row < 2; row++) {
            LinearLayout styleRow = new LinearLayout(this);
            styleRow.setOrientation(LinearLayout.HORIZONTAL);
            styleRow.setPadding(0, 0, 0, dp(6));
            styleRow.addView(styleChips[row * 2], new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            styleRow.addView(hSpacer(8));
            styleRow.addView(styleChips[row * 2 + 1], new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            ledStylePanel.addView(styleRow);
        }

        ledStylePanel.addView(createSliderRowOffset(
                t("Logo LED speed", "Tốc độ LED logo"),
                "x",
                rgbSpeedState[0],
                1,
                10,
                val -> {
                    rgbSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_LOGO_RGB_SPEED, val).apply();
                    refreshPreview.run();
                }));

        ledStylePanel.addView(createSliderRowOffset(
                t("Logo LED glow", "Độ phát sáng LED logo"),
                "%",
                rgbGlowState[0],
                0,
                100,
                val -> {
                    rgbGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_LOGO_RGB_GLOW, val).apply();
                    refreshPreview.run();
                }));

        // Panel B: Independent White Outline Beam Speed & Glow
        outlineControlsPanel.addView(createSliderRowOffset(
                t("Outline LED speed", "Tốc độ LED viền"),
                "x",
                outlineSpeedState[0],
                1,
                10,
                val -> {
                    outlineSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_LOGO_OUTLINE_SPEED, val).apply();
                    refreshPreview.run();
                }));

        outlineControlsPanel.addView(createSliderRowOffset(
                t("Outline LED glow", "Độ phát sáng LED viền"),
                "%",
                outlineGlowState[0],
                0,
                100,
                val -> {
                    outlineGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_LOGO_OUTLINE_GLOW, val).apply();
                    refreshPreview.run();
                }));

        ledSharedControls.addView(previewBox, prevLp);
        ledSharedControls.addView(ledStylePanel);
        ledSharedControls.addView(outlineControlsPanel);

        boolean anyInitLed = initRgbOn || initWhiteOutline;
        ledStylePanel.setVisibility(initRgbOn ? View.VISIBLE : View.GONE);
        outlineControlsPanel.setVisibility(initWhiteOutline ? View.VISIBLE : View.GONE);
        ledSharedControls.setVisibility(anyInitLed ? View.VISIBLE : View.GONE);
        card.addView(ledSharedControls);
        if (anyInitLed) {
            previewBox.post(refreshPreview);
        }

        // Save & Reset row
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setPadding(0, dp(10), 0, dp(2));
        actionRow.addView(createPillButton(
                t("Save Logo", "Lưu logo"),
                "#4E8CFF",
                v -> {
                    boolean active = !getTrimmed(etLogoText).isEmpty()
                            || (hideBrandHolder[0] != null && hideBrandHolder[0].isChecked())
                            || (rgbEnableHolder[0] != null && rgbEnableHolder[0].isChecked())
                            || (whiteOutlineHolder[0] != null && whiteOutlineHolder[0].isChecked())
                            || ConfigStore.hasLogoImage(this);
                    if (active && logoEnableHolder[0] != null && !logoEnableHolder[0].isChecked()) {
                        logoEnableHolder[0].setChecked(true);
                    }
                    saveSpecsToPrefs(false);
                    Toast.makeText(
                            this,
                            t("Device logo & LED effects saved \u2014 tap Force Stop Settings to apply",
                                    "Đã lưu logo & hiệu ứng LED \u2014 nhấn Buộc dừng Cài đặt để áp dụng"),
                            Toast.LENGTH_LONG).show();
                }));
        actionRow.addView(hSpacer(8));
        actionRow.addView(createPillButton(
                t("Reset", "Khôi phục gốc"),
                "#33FFFFFF",
                v -> resetDeviceLogo(logoEnableHolder[0], hideBrandHolder[0], rgbEnableHolder[0], whiteOutlineHolder[0])));
        card.addView(actionRow);

        return card;
    }

    private void styleModeTab(TextView tv, boolean active) {
        tv.setTextColor(active ? Color.WHITE : Color.parseColor("#B8C7E8"));
        tv.setTypeface(Typeface.create("sans-serif-medium", active ? Typeface.BOLD : Typeface.NORMAL));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(18));
        gd.setColor(active ? Color.parseColor("#4E8CFF") : Color.argb(32, 255, 255, 255));
        tv.setBackground(gd);
    }

    private View createSliderRowOffset(String label, String unit, int initial, int min, int max, IntCallback cb) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(6), 0, dp(4));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(Color.parseColor("#D9E4FA"));
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        header.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView valTv = new TextView(this);
        valTv.setText(initial + unit);
        valTv.setTextColor(Color.WHITE);
        valTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        header.addView(valTv);
        box.addView(header);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, initial - min)));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int actual = min + progress;
                valTv.setText(actual + unit);
                if (fromUser) {
                    cb.onChanged(actual);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        box.addView(sb);
        return box;
    }

    private void clearLogoImage() {
        File f = ConfigStore.getLogoImageFile(this);
        if (f.exists()) f.delete();
        refreshMediaStatuses();
        Toast.makeText(this, t("Custom logo image cleared", "Đã xóa ảnh logo tùy chỉnh"), Toast.LENGTH_SHORT).show();
    }

    private void resetDeviceLogo(Switch enableSw, Switch hideBrandSw, Switch rgbSw, Switch whiteOutlineSw) {
        if (etLogoText != null) etLogoText.setText("");
        if (enableSw != null) enableSw.setChecked(false);
        if (hideBrandSw != null) hideBrandSw.setChecked(false);
        if (rgbSw != null) rgbSw.setChecked(false);
        if (whiteOutlineSw != null) whiteOutlineSw.setChecked(false);
        File f = ConfigStore.getLogoImageFile(this);
        if (f.exists()) f.delete();
        ConfigStore.prefs(this).edit()
                .putBoolean(ConfigStore.KEY_LOGO_ENABLED, false)
                .putString(ConfigStore.KEY_LOGO_TEXT, "")
                .putBoolean(ConfigStore.KEY_LOGO_HIDE_BRAND, false)
                .putBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, false)
                .putBoolean(ConfigStore.KEY_LOGO_WHITE_OUTLINE, false)
                .apply();
        refreshMediaStatuses();
        Toast.makeText(
                this,
                t("Restored original device logo \u2014 tap Force Stop Settings",
                        "Đã khôi phục logo máy gốc \u2014 nhấn Buộc dừng Cài đặt"),
                Toast.LENGTH_LONG).show();
    }

    private View createAccountCardRgbCard(SharedPreferences sp) {
        LinearLayout card = createGlassCard();
        card.addView(createCardTitle(t(
                "Vivo Account Card RGB",
                "Thẻ Tài khoản vivo RGB (Cài đặt)")));
        card.addView(createCardDesc(t(
                "Customize LED colors independently for the Background, Border, and Account Name of the Vivo Account card in Settings.",
                "Tùy chỉnh màu LED tách biệt cho Nền thẻ, Viền thẻ và Tên tài khoản vivo trên trang chính Cài đặt.")));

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
        prevLp.topMargin = dp(8);
        prevLp.bottomMargin = dp(10);

        TextView avatarBadge = new TextView(this);
        avatarBadge.setText("V");
        avatarBadge.setTextColor(Color.WHITE);
        avatarBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        avatarBadge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        avatarBadge.setGravity(Gravity.CENTER);
        GradientDrawable avBg = new GradientDrawable();
        avBg.setShape(GradientDrawable.OVAL);
        avBg.setColor(Color.parseColor("#3B5BDB"));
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
        accSubTv.setText(t("vivo Account, vivo Cloud, Find My...", "Tài khoản vivo, vivo Cloud, Tìm thiết bị..."));
        accSubTv.setTextColor(Color.parseColor("#C7D4EC"));
        accSubTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        accSubTv.setSingleLine(true);
        accSubTv.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(accSubTv);
        previewCard.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(this);
        chevron.setText("\u203A");
        chevron.setTextColor(Color.parseColor("#B0BED8"));
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        previewCard.addView(chevron);

        accPreviewDrawable = new AccountCardHook.RgbCardDrawable(
                this,
                bgOnState[0], bgStyleState[0], bgSpeedState[0], bgAlphaState[0],
                borderOnState[0], borderStyleState[0], borderSpeedState[0], borderGlowState[0]);
        previewCard.setBackground(accPreviewDrawable);
        previewCard.setPadding(dp(14), dp(14), dp(14), dp(14));

        final Switch[] masterHolder = new Switch[1];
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

        LinearLayout swRow = new LinearLayout(this);
        swRow.setOrientation(LinearLayout.HORIZONTAL);
        swRow.setGravity(Gravity.CENTER_VERTICAL);
        swRow.setPadding(0, dp(6), 0, dp(4));

        TextView swLbl = new TextView(this);
        swLbl.setText(t("Enable RGB account card", "Bật RGB cho ô Tài khoản vivo"));
        swLbl.setTextColor(Color.WHITE);
        swLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        swRow.addView(swLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(initMaster);
        sw.setOnCheckedChangeListener((btn, isChecked) -> {
            sp.edit().putBoolean(ConfigStore.KEY_ACC_RGB_ENABLED, isChecked).apply();
            refreshAccPreview.run();
        });
        masterHolder[0] = sw;
        swRow.addView(sw);
        card.addView(swRow);

        controls.addView(previewCard, prevLp);

        // Layer 1: Card Background LED
        controls.addView(createAccLayerSection(
                t("1. Card Background LED", "1. LED nền thẻ"),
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
                t("Background speed", "Tốc độ LED nền"), bgSpeedState[0],
                val -> {
                    bgSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BG_SPEED, val).apply();
                    refreshAccPreview.run();
                },
                t("Background intensity", "Độ đậm màu nền"), bgAlphaState[0], 10, 100,
                val -> {
                    bgAlphaState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BG_ALPHA, val).apply();
                    refreshAccPreview.run();
                }));

        // Layer 2: Card Border LED
        controls.addView(createAccLayerSection(
                t("2. Card Border LED", "2. LED viền thẻ"),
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
                t("Border speed", "Tốc độ LED viền"), borderSpeedState[0],
                val -> {
                    borderSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BORDER_SPEED, val).apply();
                    refreshAccPreview.run();
                },
                t("Border glow", "Độ sáng viền"), borderGlowState[0], 20, 100,
                val -> {
                    borderGlowState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_BORDER_GLOW, val).apply();
                    refreshAccPreview.run();
                }));

        // Layer 3: Account Name LED ("huyzxr")
        controls.addView(createAccLayerSection(
                t("3. Account Name LED", "3. LED tên tài khoản"),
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
                t("Name LED speed", "Tốc độ LED tên"), nameSpeedState[0],
                val -> {
                    nameSpeedState[0] = val;
                    sp.edit().putInt(ConfigStore.KEY_ACC_NAME_SPEED, val).apply();
                    refreshAccPreview.run();
                },
                t("Name LED glow", "Độ sáng LED tên"), nameGlowState[0], 0, 100,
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
            String title,
            boolean initialEnabled, BoolCallback onToggle,
            int initialStyle, IntCallback onStyle,
            String speedLabel, int initialSpeed, IntCallback onSpeed,
            String glowLabel, int initialGlow, int glowMin, int glowMax, IntCallback onGlow) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(Color.argb(26, 255, 255, 255));
        bg.setStroke(dp(1), Color.argb(42, 255, 255, 255));
        box.setBackground(bg);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        boxLp.topMargin = dp(8);
        box.setLayoutParams(boxLp);

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(initialEnabled ? View.VISIBLE : View.GONE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        header.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(initialEnabled);
        sw.setOnCheckedChangeListener((b, isChecked) -> {
            body.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            onToggle.onChanged(isChecked);
        });
        header.addView(sw);
        box.addView(header);

        // 4 Color Style chips in a neat 2x2 grid
        final TextView[] chips = new TextView[4];
        String[] names = new String[]{
                t("Rainbow (Evo X)", "Cầu vồng"),
                t("Cyber Neon", "Neon Tím"),
                t("Fire Gold", "Lửa Vàng"),
                t("White Glow", "Trắng sáng")
        };
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            chips[i] = createLangChip(names[i], initialStyle == i, v -> {
                for (int j = 0; j < 4; j++) {
                    styleModeTab(chips[j], j == idx);
                }
                onStyle.onChanged(idx);
            });
            chips[i].setGravity(Gravity.CENTER);
            chips[i].setSingleLine(true);
            chips[i].setEllipsize(TextUtils.TruncateAt.END);
            chips[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            chips[i].setPadding(dp(8), dp(7), dp(8), dp(7));
            if (initialStyle != i) {
                styleModeTab(chips[i], false);
            }
        }
        for (int row = 0; row < 2; row++) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setPadding(0, row == 0 ? dp(8) : dp(6), 0, 0);
            r.addView(chips[row * 2], new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(hSpacer(6));
            r.addView(chips[row * 2 + 1], new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            body.addView(r);
        }

        body.addView(createSliderRowOffset(speedLabel, "x", initialSpeed, 1, 10, onSpeed));
        body.addView(createSliderRowOffset(glowLabel, "%", initialGlow, glowMin, glowMax, onGlow));
        box.addView(body);
        return box;
    }

    private View createPhoneSpecsCard(SharedPreferences sp) {
        LinearLayout card = createGlassCard();
        card.addView(createCardTitle(t(
                "Custom Phone Specs",
                "Tùy chỉnh thông số điện thoại")));
        card.addView(createCardDesc(t(
                "Customize hardware specs shown on the About Phone page. Leave any field empty to keep the original value.",
                "Tùy chỉnh thông số hiển thị trong Giới thiệu về điện thoại. Để trống ô nào sẽ giữ nguyên thông số gốc.")));

        final Switch[] enableSwitchHolder = new Switch[1];
        LinearLayout switchRow = new LinearLayout(this);
        switchRow.setOrientation(LinearLayout.HORIZONTAL);
        switchRow.setGravity(Gravity.CENTER_VERTICAL);
        switchRow.setPadding(0, dp(6), 0, dp(8));

        TextView swLabel = new TextView(this);
        swLabel.setText(t("Enable custom specs", "Bật tùy chỉnh thông số"));
        swLabel.setTextColor(Color.WHITE);
        swLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        switchRow.addView(swLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(sp.getBoolean(ConfigStore.KEY_SPECS_ENABLED, false));
        sw.setOnCheckedChangeListener((btn, isChecked) ->
                sp.edit().putBoolean(ConfigStore.KEY_SPECS_ENABLED, isChecked).apply());
        enableSwitchHolder[0] = sw;
        switchRow.addView(sw);
        card.addView(switchRow);

        etSpecCpu = addSpecInput(card,
                t("Processor", "Bộ xử lý"),
                t("e.g. 4.32 GHz Snapdragon\u00AE 8 Elite Octa-core", "VD: 4,32 GHz Snapdragon\u00AE 8 Elite Lõi tám"),
                sp.getString(ConfigStore.KEY_SPECS_CPU, ""));

        etSpecRam = addSpecInput(card,
                t("RAM", "RAM"),
                t("e.g. 16 GB", "VD: 16 GB"),
                sp.getString(ConfigStore.KEY_SPECS_RAM, ""));

        etSpecStorage = addSpecInput(card,
                t("Phone storage", "Bộ nhớ điện thoại"),
                t("e.g. 512 GB", "VD: 512 GB"),
                sp.getString(ConfigStore.KEY_SPECS_STORAGE, ""));

        etSpecCompress = addSpecInput(card,
                t("Storage compression", "Nén lưu trữ"),
                t("e.g. 50 GB", "VD: 50 GB"),
                sp.getString(ConfigStore.KEY_SPECS_COMPRESS, ""));

        etSpecChip = addSpecInput(card,
                t("Chip", "Chip"),
                t("e.g. Supercomputing Chip Q2", "VD: Chip hiển thị thông minh Q2"),
                sp.getString(ConfigStore.KEY_SPECS_CHIP, ""));

        etSpecBattery = addSpecInput(card,
                t("Battery capacity", "Dung lượng pin"),
                t("e.g. 7000 mAh", "VD: 7000 mAh"),
                sp.getString(ConfigStore.KEY_SPECS_BATTERY, ""));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, dp(12), 0, dp(2));
        btnRow.addView(createPillButton(
                t("Save Specs", "Lưu thông số"),
                "#4E8CFF",
                v -> {
                    boolean hasAny = hasAnySpecText();
                    if (hasAny && enableSwitchHolder[0] != null && !enableSwitchHolder[0].isChecked()) {
                        enableSwitchHolder[0].setChecked(true);
                    }
                    saveSpecsToPrefs(true);
                }));
        btnRow.addView(hSpacer(8));
        btnRow.addView(createPillButton(
                t("Reset All", "Khôi phục gốc"),
                "#33FFFFFF",
                v -> resetSpecs(enableSwitchHolder[0])));
        card.addView(btnRow);

        return card;
    }

    private EditText addSpecInput(LinearLayout parent, String label, String hint, String initialValue) {
        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(Color.parseColor("#D9E4FA"));
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        lbl.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        lbl.setPadding(dp(2), dp(8), 0, dp(4));
        parent.addView(lbl);

        EditText et = new EditText(this);
        et.setText(initialValue != null ? initialValue : "");
        et.setHint(hint);
        et.setTextColor(Color.WHITE);
        et.setHintTextColor(Color.parseColor("#7AA2B8DD"));
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        et.setPadding(dp(14), dp(10), dp(14), dp(10));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(Color.parseColor("#1AFFFFFF"));
        bg.setStroke(dp(1), Color.parseColor("#38FFFFFF"));
        et.setBackground(bg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        parent.addView(et, lp);
        return et;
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
                    t("Phone specs saved \u2014 tap Force Stop Settings to apply",
                            "Đã lưu thông số \u2014 nhấn Buộc dừng Cài đặt để áp dụng"),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void resetSpecs(Switch enableSwitch) {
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
                t("Restored original phone specs \u2014 tap Force Stop Settings",
                        "Đã khôi phục thông số gốc \u2014 nhấn Buộc dừng Cài đặt"),
                Toast.LENGTH_LONG).show();
    }

    private void openEditor(boolean isCard) {
        boolean has = isCard ? ConfigStore.hasCardMedia(this) : ConfigStore.hasBgMedia(this);
        if (!has) {
            Toast.makeText(
                    this,
                    t("Pick a video or image first", "Hãy chọn video hoặc ảnh trước"),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        MediaEditorDialog.show(this, isCard, isVi, () -> {
            refreshMediaStatuses();
            Toast.makeText(
                    this,
                    t("Crop & rotate saved \u2014 tap Force Stop Settings to apply",
                            "Đã lưu cắt & xoay \u2014 nhấn Buộc dừng Cài đặt để áp dụng"),
                    Toast.LENGTH_LONG).show();
        });
    }

    private LinearLayout createModuleStatusCard(SharedPreferences sp) {
        boolean active = isModuleActive();
        String lastOs = sp.getString(MediaBridgeProvider.KEY_LAST_HOOK_OS, "");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(18);
        card.setPadding(p, p, p, p);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(24));
        if (active) {
            bg.setColor(Color.argb(46, 72, 209, 137));
            bg.setStroke(dp(1), Color.argb(120, 140, 240, 182));
        } else {
            bg.setColor(Color.argb(46, 255, 107, 107));
            bg.setStroke(dp(1), Color.argb(120, 255, 128, 128));
        }
        card.setBackground(bg);

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        View dot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Color.parseColor(active ? "#4ADE80" : "#FF6B6B"));
        dot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(10), dp(10));
        dotLp.rightMargin = dp(10);
        headerRow.addView(dot, dotLp);

        TextView statusTitle = new TextView(this);
        statusTitle.setText(active
                ? t("Module Active", "Mô-đun đã kích hoạt")
                : t("Module Not Active", "Mô-đun chưa kích hoạt"));
        statusTitle.setTextColor(Color.WHITE);
        statusTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
        statusTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        headerRow.addView(statusTitle);
        card.addView(headerRow);

        String subMsg;
        if (active) {
            if ("os5".equals(lastOs)) {
                subMsg = t(
                        "LSPosed hooked \u2022 OriginOS 5 mode detected",
                        "LSPosed đang hoạt động \u2022 Đã nhận diện OriginOS 5");
            } else if ("os6".equals(lastOs)) {
                subMsg = t(
                        "LSPosed hooked \u2022 OriginOS 6 mode detected",
                        "LSPosed đang hoạt động \u2022 Đã nhận diện OriginOS 6");
            } else {
                subMsg = t(
                        "LSPosed hooked \u2022 Make sure System Settings is checked in scope",
                        "LSPosed đang hoạt động \u2022 Đảm bảo đã tích Cài đặt hệ thống trong phạm vi");
            }
        } else {
            subMsg = t(
                    "Enable this module in LSPosed Manager and select System Settings (com.android.settings).",
                    "Hãy bật mô-đun này trong LSPosed Manager và chọn Cài đặt hệ thống (com.android.settings).");
        }

        TextView desc = new TextView(this);
        desc.setText(subMsg);
        desc.setTextColor(Color.parseColor(active ? "#D3F9E3" : "#FFD6D6"));
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        desc.setPadding(0, dp(6), 0, dp(12));
        card.addView(desc);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);

        Button forceBtn = createPillButton(
                t("Force Stop Settings", "Buộc dừng Cài đặt"),
                "#E85D5D",
                v -> forceStopSettings());
        forceBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        forceBtn.setPadding(dp(10), 0, dp(10), 0);

        Button infoBtn = createPillButton(
                t("Settings Info", "Thông tin Cài đặt"),
                "#33FFFFFF",
                v -> openSettingsAppInfo());
        infoBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        infoBtn.setPadding(dp(10), 0, dp(10), 0);

        actionRow.addView(forceBtn, new LinearLayout.LayoutParams(0, dp(42), 1f));
        actionRow.addView(hSpacer(10));
        actionRow.addView(infoBtn, new LinearLayout.LayoutParams(0, dp(42), 1f));

        card.addView(actionRow);
        return card;
    }

    private void forceStopSettings() {
        new Thread(() -> {
            boolean success = false;
            try {
                Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "am force-stop " + SETTINGS_PKG});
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
                                    "Đã buộc dừng Cài đặt! Hãy mở Cài đặt \u2192 Giới thiệu về điện thoại."),
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(
                            this,
                            t("Root not granted \u2014 opening Settings App Info to force stop manually.",
                                    "Chưa có quyền Root \u2014 đang mở Thông tin Cài đặt để bạn buộc dừng thủ công."),
                            Toast.LENGTH_LONG).show();
                    openSettingsAppInfo();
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
            Toast.makeText(this, t("Cannot open Settings info", "Không thể mở thông tin Cài đặt"), Toast.LENGTH_SHORT).show();
        }
    }

    private View createLanguageSwitcherRow() {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.HORIZONTAL);
        wrapper.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams wrapLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        wrapLp.bottomMargin = dp(18);
        wrapper.setLayoutParams(wrapLp);

        TextView langLabel = new TextView(this);
        langLabel.setText(t("Language", "Ngôn ngữ"));
        langLabel.setTextColor(Color.parseColor("#D9E4FA"));
        langLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        langLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        wrapper.addView(langLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout pillGroup = new LinearLayout(this);
        pillGroup.setOrientation(LinearLayout.HORIZONTAL);
        pillGroup.setPadding(dp(4), dp(4), dp(4), dp(4));
        GradientDrawable groupBg = new GradientDrawable();
        groupBg.setCornerRadius(dp(22));
        groupBg.setColor(Color.argb(42, 255, 255, 255));
        groupBg.setStroke(dp(1), Color.argb(72, 255, 255, 255));
        pillGroup.setBackground(groupBg);

        pillGroup.addView(createLangChip("English", !isVi, v -> setLanguage(LANG_EN)));
        View gap = new View(this);
        pillGroup.addView(gap, new LinearLayout.LayoutParams(dp(4), 1));
        pillGroup.addView(createLangChip("Tiếng Việt", isVi, v -> setLanguage(LANG_VI)));

        wrapper.addView(pillGroup);
        return wrapper;
    }

    private TextView createLangChip(String label, boolean active, View.OnClickListener listener) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setTextColor(active ? Color.WHITE : Color.parseColor("#B8C7E8"));
        tv.setTypeface(Typeface.create("sans-serif-medium", active ? Typeface.BOLD : Typeface.NORMAL));
        tv.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(18));
        gd.setColor(active ? Color.parseColor("#4E8CFF") : Color.TRANSPARENT);
        tv.setBackground(gd);
        tv.setOnClickListener(listener);
        return tv;
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable e) {
            Toast.makeText(this, t("Cannot open link", "Không thể mở liên kết"), Toast.LENGTH_SHORT).show();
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
                ? t("Card media cleared", "Đã xóa ảnh / video thẻ")
                : t("Background media cleared", "Đã xóa ảnh / video nền");
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        if (requestCode == REQ_PICK_LOGO_IMAGE) {
            new Thread(() -> {
                try {
                    File dst = ConfigStore.getLogoImageFile(this);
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
                        Toast.makeText(
                                this,
                                t("Logo PNG saved \u2014 tap Force Stop Settings to apply",
                                        "Đã lưu ảnh logo PNG \u2014 nhấn Buộc dừng Cài đặt để áp dụng"),
                                Toast.LENGTH_LONG).show();
                    });
                } catch (Throwable tErr) {
                    runOnUiThread(() -> Toast.makeText(
                            this,
                            t("Import logo failed: ", "Nhập ảnh logo thất bại: ") + tErr.getMessage(),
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
                            throw new IllegalStateException(t("Cannot open stream", "Không thể mở tệp"));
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
                    // Open Crop & Rotate editor immediately so user can frame & rotate
                    openEditor(isCard);
                });
            } catch (Throwable tErr) {
                runOnUiThread(() -> Toast.makeText(
                        this,
                        t("Import failed: ", "Nhập tệp thất bại: ") + tErr.getMessage(),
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
    }

    private void updateLogoStatusChip() {
        if (logoStatusText == null) return;
        File logoFile = ConfigStore.getLogoImageFile(this);
        if (logoFile.exists() && logoFile.length() > 0L) {
            logoStatusText.setText(String.format(Locale.US, "%s \u2022 %s",
                    t("PNG Logo ready", "Đã chọn ảnh logo PNG"), formatSize(logoFile.length())));
            logoStatusText.setTextColor(Color.parseColor("#8CF0B6"));
        } else {
            logoStatusText.setText(t("No logo image selected", "Chưa chọn ảnh logo"));
            logoStatusText.setTextColor(Color.parseColor("#9FB0CF"));
        }
    }

    private void updateStatusChip(TextView tv, boolean isCard) {
        SharedPreferences sp = ConfigStore.prefs(this);
        File activeFile = ConfigStore.getActiveMediaFile(this, isCard);
        if (activeFile.exists() && activeFile.length() > 0L) {
            String type = ConfigStore.getMediaType(this, isCard);
            String typeLabel = ConfigStore.MEDIA_IMAGE.equals(type)
                    ? t("Image", "Ảnh")
                    : t("Video", "Video");
            int rot = sp.getInt(isCard ? ConfigStore.KEY_CARD_ROTATION : ConfigStore.KEY_BG_ROTATION, 0);
            float zoom = sp.getFloat(isCard ? ConfigStore.KEY_CARD_ZOOM : ConfigStore.KEY_BG_ZOOM, 1.0f);
            tv.setText(String.format(Locale.US, "%s \u2022 %s \u2022 %d\u00B0 \u2022 %.2fx",
                    typeLabel, formatSize(activeFile.length()), rot, zoom));
            tv.setTextColor(Color.parseColor("#8CF0B6"));
        } else {
            tv.setText(isCard
                    ? t("No card video or image selected", "Chưa chọn ảnh / video thẻ")
                    : t("No background video or image selected", "Chưa chọn ảnh / video nền"));
            tv.setTextColor(Color.parseColor("#9FB0CF"));
        }
    }

    private String formatSize(long bytes) {
        return String.format(Locale.US, "%.2f MB", bytes / 1048576.0);
    }

    private LinearLayout createGlassCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(18);
        card.setPadding(p, p, p, p);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(24));
        bg.setColor(Color.argb(42, 255, 255, 255));
        bg.setStroke(dp(1), Color.argb(72, 255, 255, 255));
        card.setBackground(bg);
        return card;
    }

    private LinearLayout.LayoutParams cardLayoutParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(16);
        return lp;
    }

    private TextView createCardTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return tv;
    }

    private TextView createCardDesc(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#B6C5E2"));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setPadding(0, dp(4), 0, dp(10));
        return tv;
    }

    private TextView createStatusChip() {
        TextView tv = new TextView(this);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(14));
        gd.setColor(Color.argb(35, 0, 0, 0));
        tv.setBackground(gd);
        return tv;
    }

    private Button createPillButton(String label, String hexColor, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setMaxLines(1);
        btn.setEllipsize(TextUtils.TruncateAt.END);
        btn.setGravity(Gravity.CENTER);
        btn.setMinHeight(0);
        btn.setMinimumHeight(0);
        btn.setMinWidth(0);
        btn.setMinimumWidth(0);
        btn.setStateListAnimator(null);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        btn.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(22));
        gd.setColor(Color.parseColor(hexColor));
        btn.setBackground(gd);
        btn.setOnClickListener(listener);
        return btn;
    }

    private View createSwitchRow(String label, boolean initial, BoolCallback cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> cb.onChanged(isChecked));
        row.addView(sw);
        return row;
    }

    private View createSliderRow(String label, String unit, int initial, int max, IntCallback cb) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(6), 0, dp(4));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(Color.parseColor("#D9E4FA"));
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        header.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView valTv = new TextView(this);
        valTv.setText(initial + unit);
        valTv.setTextColor(Color.WHITE);
        valTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        header.addView(valTv);
        box.addView(header);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max);
        sb.setProgress(initial);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                valTv.setText(progress + unit);
                if (fromUser) {
                    cb.onChanged(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        box.addView(sb);
        return box;
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                (float) v,
                getResources().getDisplayMetrics());
    }

    private static final class AmbientOrbBackground extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        AmbientOrbBackground(Activity ctx) {
            super(ctx);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(Color.parseColor("#0A0F1F"));
            drawOrb(canvas, w * 0.18f, h * 0.16f, w * 0.65f, Color.argb(120, 62, 126, 255));
            drawOrb(canvas, w * 0.85f, h * 0.42f, w * 0.60f, Color.argb(105, 146, 84, 255));
            drawOrb(canvas, w * 0.30f, h * 0.85f, w * 0.70f, Color.argb(90, 28, 198, 214));
        }

        private void drawOrb(Canvas canvas, float cx, float cy, float radius, int color) {
            paint.setShader(new RadialGradient(cx, cy, radius, color, 0, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, radius, paint);
        }
    }
}
