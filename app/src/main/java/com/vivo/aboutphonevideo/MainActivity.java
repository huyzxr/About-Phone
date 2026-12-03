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
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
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

    private static final String KEY_APP_LANG = "app_lang";
    private static final String LANG_EN = "en";
    private static final String LANG_VI = "vi";
    private static final String GITHUB_URL = "https://github.com/huyzxr";
    private static final String SETTINGS_PKG = "com.android.settings";

    private TextView cardStatusText;
    private TextView bgStatusText;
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

    private String t(String en, String vi) {
        return isVi ? vi : en;
    }

    private void setLanguage(String lang) {
        SharedPreferences sp = ConfigStore.prefs(this);
        String current = sp.getString(KEY_APP_LANG, LANG_EN);
        if (current.equals(lang)) {
            return;
        }
        sp.edit().putString(KEY_APP_LANG, lang).apply();
        recreate();
    }

    private void setupEdgeToEdge() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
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

        // App Title (always kept as "About Phone Video")
        TextView title = new TextView(this);
        title.setText("About Phone Video");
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

        // Card 3: How to Apply
        LinearLayout card3 = createGlassCard();
        card3.addView(createCardTitle(t("How to Apply", "Hướng dẫn áp dụng")));
        card3.addView(createCardDesc(t(
                "1. Enable this module in LSPosed and select System Settings (com.android.settings).\n"
                        + "2. Pick a Video or Image for Card and/or Background, then Crop & Rotate as desired.\n"
                        + "3. Tap Force Stop Settings at the top, then open Settings \u2192 About phone.",
                "1. Bật mô-đun này trong LSPosed và chọn Cài đặt hệ thống (com.android.settings).\n"
                        + "2. Chọn Video hoặc Ảnh cho Thẻ và/hoặc Nền, sau đó Cắt & Xoay theo ý muốn.\n"
                        + "3. Nhấn Buộc dừng Cài đặt ở đầu ứng dụng rồi mở Cài đặt \u2192 Giới thiệu về điện thoại.")));
        content.addView(card3, cardLayoutParams());

        // Card 4: About App & GitHub
        LinearLayout card4 = createGlassCard();
        card4.addView(createCardTitle(t("About App", "Giới thiệu ứng dụng")));

        TextView appMeta = new TextView(this);
        appMeta.setText("About Phone Video \u2022 v2.2.1 (OS5 & OS6)");
        appMeta.setTextColor(Color.parseColor("#8CF0B6"));
        appMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        appMeta.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        appMeta.setPadding(0, dp(6), 0, dp(4));
        card4.addView(appMeta);

        card4.addView(createCardDesc(t(
                "About Phone Video is a lightweight LSPosed module supporting both OriginOS 5 and OriginOS 6. Customize your About Phone banner & full-screen background with Videos or Images, complete with built-in Crop & Rotate.\n\n"
                        + "Maintained & localized by huyzxr.",
                "About Phone Video là mô-đun LSPosed gọn nhẹ hỗ trợ cả OriginOS 5 và OriginOS 6. Tùy biến ảnh thẻ & hình nền toàn màn hình trang Giới thiệu điện thoại bằng Video hoặc Ảnh, tích hợp sẵn trình Cắt & Xoay.\n\n"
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
        actionRow.addView(createPillButton(
                t("Force Stop Settings", "Buộc dừng Cài đặt"),
                "#E85D5D",
                v -> forceStopSettings()));
        actionRow.addView(hSpacer(10));
        actionRow.addView(createPillButton(
                t("App Info", "Thông tin Cài đặt"),
                "#33FFFFFF",
                v -> openSettingsAppInfo()));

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

    private void refreshMediaStatuses() {
        updateStatusChip(cardStatusText, true);
        updateStatusChip(bgStatusText, false);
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
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        btn.setPadding(dp(16), dp(8), dp(16), dp(8));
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
