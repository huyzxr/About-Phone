package com.vivo.aboutphonevideo;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

/**
 * Real-time interactive OriginOS About Phone live simulator embedded inside MainActivity.
 * Mirrors the real Settings -> About phone screen (background media + dim scrim, banner media +
 * corner radius, stock iQOO/vivo + dual-channel RGB / dual-PNG logo, and all 6 spec rows with
 * signature red accent bars) and updates instantaneously on every slider, switch, or keystroke.
 */
public final class AboutPhoneLivePreview extends FrameLayout {
    private final String appLang;
    private final float scaleFactor;

    private final LinearLayout fgContent;
    private final FrameLayout bgMediaSlot;
    private final View bgScrimView;
    private final FrameLayout bannerFrame;
    private final FrameLayout bannerMediaSlot;
    private final LinearLayout bannerPlaceholder;

    private final RgbLogoEffect.HollowTraceTextView logoTextView;
    private final RgbLogoEffect.RgbLogoImageView logoPngView;
    private final LinearLayout specsContainer;

    private final TextView tvCpuVal;
    private final TextView tvRamVal;
    private final TextView tvStorageVal;
    private final TextView tvCompressVal;
    private final TextView tvChipVal;
    private final TextView tvBatteryVal;

    private final Drawable stockBrandDrawable;
    private final String defaultModelSuffix;

    private VideoSurfaceView activeBgVideo;
    private ImageSurfaceView activeBgImage;
    private VideoSurfaceView activeCardVideo;
    private ImageSurfaceView activeCardImage;

    private String lastBgMediaKey = "";
    private String lastCardMediaKey = "";
    private String lastPngKey = "";
    private boolean lastHideBrand = false;
    private int currentCornerPx;

    public AboutPhoneLivePreview(Context ctx, String appLang, float scaleFactor) {
        super(ctx);
        this.appLang = AppStrings.normalize(appLang);
        this.scaleFactor = Math.max(0.45f, Math.min(1.0f, scaleFactor));
        RgbLogoEffect.disableVivoNightMode(this);

        GradientDrawable fallbackBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0A101D, 0xFF10192D, 0xFF070B14});
        setBackground(fallbackBg);

        // Layer 1: Full-screen background video/photo slot
        bgMediaSlot = new FrameLayout(ctx);
        addView(bgMediaSlot, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Layer 2: Live Dark Scrim Dim overlay
        bgScrimView = new View(ctx);
        bgScrimView.setBackgroundColor(Color.BLACK);
        bgScrimView.setAlpha(0.35f);
        addView(bgScrimView, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Layer 3: OriginOS About Phone Foreground Content
        fgContent = new LinearLayout(ctx);
        LinearLayout fg = fgContent;
        fg.setOrientation(LinearLayout.VERTICAL);
        int side = sdp(14);
        fg.setPadding(side, sdp(10), side, sdp(12));

        // Top OriginOS header bar ("<  Giới thiệu về điện thoại")
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, 0, 0, sdp(10));

        TextView backIcon = new TextView(ctx);
        backIcon.setText("\u2039");
        backIcon.setTextColor(Color.WHITE);
        backIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f * this.scaleFactor);
        backIcon.setPadding(0, 0, sdp(10), 0);
        topBar.addView(backIcon);

        TextView headerTitle = new TextView(ctx);
        headerTitle.setText(AppStrings.tr(this.appLang, "About phone", "Gi\u1edbi thi\u1ec7u v\u1ec1 \u0111i\u1ec7n tho\u1ea1i"));
        headerTitle.setTextColor(Color.WHITE);
        headerTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f * this.scaleFactor);
        headerTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        topBar.addView(headerTitle);
        fg.addView(topBar);

        // About Phone Banner Card (rounded 1.58:1 aspect ratio)
        currentCornerPx = sdp(18);
        bannerFrame = new FrameLayout(ctx);
        bannerFrame.setClipToOutline(true);
        bannerFrame.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), currentCornerPx);
            }
        });

        bannerPlaceholder = new LinearLayout(ctx);
        bannerPlaceholder.setOrientation(LinearLayout.VERTICAL);
        bannerPlaceholder.setGravity(Gravity.CENTER);
        GradientDrawable oceanGrad = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1A3A7A, 0xFF2B62B8, 0xFF152548});
        bannerPlaceholder.setBackground(oceanGrad);

        TextView phTitle = new TextView(ctx);
        phTitle.setText("OriginOS");
        phTitle.setTextColor(Color.WHITE);
        phTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f * this.scaleFactor);
        phTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        phTitle.setGravity(Gravity.CENTER);
        bannerPlaceholder.addView(phTitle);

        TextView phSub = new TextView(ctx);
        phSub.setText(AppStrings.tr(this.appLang, "No card video / photo", "Ch\u01b0a ch\u1ecdn video / \u1ea3nh th\u1ebb"));
        phSub.setTextColor(0xB8E2EEFF);
        phSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f * this.scaleFactor);
        phSub.setGravity(Gravity.CENTER);
        bannerPlaceholder.addView(phSub);

        bannerFrame.addView(bannerPlaceholder, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        bannerMediaSlot = new FrameLayout(ctx);
        bannerFrame.addView(bannerMediaSlot, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout.LayoutParams bannerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, sdp(158));
        bannerLp.bottomMargin = sdp(10);
        fg.addView(bannerFrame, bannerLp);

        // Device Logo Row (right-aligned like OriginOS 6!)
        defaultModelSuffix = RgbLogoEffect.detectDefaultModelSuffix();
        stockBrandDrawable = RgbLogoEffect.loadStockBrandDrawable(ctx, sdp(20));

        FrameLayout logoSlot = new FrameLayout(ctx);
        LinearLayout.LayoutParams logoSlotLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        logoSlotLp.bottomMargin = sdp(6);

        logoTextView = new RgbLogoEffect.HollowTraceTextView(
                ctx,
                defaultModelSuffix,
                TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 23f * this.scaleFactor,
                        ctx.getResources().getDisplayMetrics()),
                Typeface.create("sans-serif-medium", Typeface.BOLD),
                stockBrandDrawable,
                sdp(7),
                false, 0, 5, 65,
                false, 0, 5, 65,
                false, 5, 70);
        logoTextView.setHorizontalGravity(Gravity.RIGHT);
        logoSlot.addView(logoTextView, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

        logoPngView = new RgbLogoEffect.RgbLogoImageView(
                ctx,
                false, 0, 5, 65,
                false, 0, 5, 65,
                false, 5, 70);
        logoPngView.setHorizontalGravity(Gravity.RIGHT);
        logoPngView.setVisibility(View.GONE);
        logoSlot.addView(logoPngView, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, sdp(36), Gravity.CENTER_VERTICAL));
        fg.addView(logoSlot, logoSlotLp);

        // Device Name right-aligned row ("</>  Tên thiết bị >")
        LinearLayout nameRow = new LinearLayout(ctx);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        nameRow.setPadding(0, sdp(2), 0, sdp(10));

        TextView devTag = new TextView(ctx);
        devTag.setText("</>  ");
        devTag.setTextColor(Color.WHITE);
        devTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * this.scaleFactor);
        devTag.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        nameRow.addView(devTag);

        TextView devLbl = new TextView(ctx);
        devLbl.setText(AppStrings.tr(this.appLang, "Device name  \u203A", "T\u00ean thi\u1ebft b\u1ecb  \u203A"));
        devLbl.setTextColor(0xB8DCE6F8);
        devLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f * this.scaleFactor);
        nameRow.addView(devLbl);
        fg.addView(nameRow);

        // Hardware Specs Container (matches OriginOS 6 exact right-aligned layout + red bars)
        specsContainer = new LinearLayout(ctx);
        specsContainer.setOrientation(LinearLayout.VERTICAL);
        specsContainer.setPadding(sdp(10), sdp(6), sdp(8), sdp(8));

        // Row 1: Processor
        tvCpuVal = addSpecRow(specsContainer,
                AppStrings.tr(this.appLang, "Processor", "B\u1ed9 x\u1eed l\u00fd"),
                "Snapdragon\u00AE 8s Gen 3", false, true);

        // Row 2: RAM | Phone storage (same horizontal row like real OriginOS 6!)
        LinearLayout ramStorageRow = new LinearLayout(ctx);
        ramStorageRow.setOrientation(LinearLayout.HORIZONTAL);
        ramStorageRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        ramStorageRow.setPadding(0, sdp(6), 0, sdp(6));

        tvRamVal = createSpecValueTv("12 GB", false);
        ramStorageRow.addView(tvRamVal);
        ramStorageRow.addView(createSpecLabelTv("  RAM"));
        ramStorageRow.addView(createRedBar());
        View midGap = new View(ctx);
        ramStorageRow.addView(midGap, new LinearLayout.LayoutParams(sdp(8), 1));
        tvStorageVal = createSpecValueTv("256 GB", false);
        ramStorageRow.addView(tvStorageVal);
        ramStorageRow.addView(createSpecLabelTv(AppStrings.tr(this.appLang, "  Phone storage", "  B\u1ed9 nh\u1edb \u0111i\u1ec7n tho\u1ea1i")));
        ramStorageRow.addView(createRedBar());
        specsContainer.addView(ramStorageRow);

        // Row 3: Storage compression
        tvCompressVal = addSpecRow(specsContainer,
                AppStrings.tr(this.appLang, "Storage compression", "N\u00e9n l\u01b0u tr\u1eef"),
                "16 GB", true, false);

        // Row 4: Chip
        tvChipVal = addSpecRow(specsContainer,
                "Chip",
                AppStrings.tr(this.appLang, "Supercomputing Chip Q1", "Chip th\u1ec3 thao \u0111i\u1ec7n t\u1eed Q1"),
                false, false);

        // Row 5: Battery capacity
        tvBatteryVal = addSpecRow(specsContainer,
                AppStrings.tr(this.appLang, "Battery capacity", "Dung l\u01b0\u1ee3ng pin"),
                "6000 mAh", false, false);

        fg.addView(specsContainer);
        addView(fg, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private TextView addSpecRow(LinearLayout parent, String label, String defVal, boolean showInfoDot, boolean multiLine) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END | Gravity.TOP);
        row.setPadding(0, sdp(5), 0, sdp(5));

        TextView valTv = createSpecValueTv(defVal, multiLine);
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        valTv.setGravity(Gravity.END);
        row.addView(valTv, vLp);

        LinearLayout rightTag = new LinearLayout(getContext());
        rightTag.setOrientation(LinearLayout.HORIZONTAL);
        rightTag.setGravity(Gravity.CENTER_VERTICAL);
        rightTag.setPadding(sdp(6), sdp(2), 0, 0);

        if (showInfoDot) {
            TextView info = new TextView(getContext());
            info.setText("\u24D8 ");
            info.setTextColor(0xD8FFFFFF);
            info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * scaleFactor);
            rightTag.addView(info);
        }

        rightTag.addView(createSpecLabelTv(label));
        rightTag.addView(createRedBar());
        row.addView(rightTag);

        parent.addView(row);
        return valTv;
    }

    private TextView createSpecValueTv(String text, boolean multiLine) {
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f * scaleFactor);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        if (multiLine) {
            tv.setMaxLines(2);
            tv.setEllipsize(TextUtils.TruncateAt.END);
        } else {
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
        }
        return tv;
    }

    private TextView createSpecLabelTv(String text) {
        TextView tv = new TextView(getContext());
        tv.setText(text);
        tv.setTextColor(0xB8D8E2F4);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * scaleFactor);
        tv.setSingleLine(true);
        return tv;
    }

    private View createRedBar() {
        View bar = new View(getContext());
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(sdp(2));
        gd.setColor(0xFFFF453A);
        bar.setBackground(gd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.max(2, sdp(2.5f)), sdp(10));
        lp.leftMargin = sdp(5);
        bar.setLayoutParams(lp);
        return bar;
    }

    /**
     * Synchronizes EVERY visual aspect (media, corner radius, dim, opacity, logo/RGB, 6 specs)
     * in real time from SharedPreferences + optional live unsaved EditText strings.
     */
    public void syncFromConfig(
            String liveLogoText,
            String liveCpu, String liveRam, String liveStorage,
            String liveCompress, String liveChip, String liveBattery) {
        Context ctx = getContext();
        if (ctx == null) return;
        SharedPreferences sp = ConfigStore.prefs(ctx);

        // 1. Banner Corner Radius (instant 0ms)
        int cornerDp = sp.getInt(ConfigStore.KEY_CARD_CORNER_DP, 18);
        int newCornerPx = sdp(cornerDp);
        if (newCornerPx != currentCornerPx) {
            currentCornerPx = newCornerPx;
            bannerFrame.invalidateOutline();
        }

        // 2. Background Dark Scrim Dim & Info Card Opacity (instant 0ms)
        int dimAlpha = sp.getInt(ConfigStore.KEY_BG_DIM_ALPHA, 35);
        bgScrimView.setAlpha(Math.max(0f, Math.min(0.88f, dimAlpha / 100f)));

        boolean bgEnabled = sp.getBoolean(ConfigStore.KEY_BG_ENABLED, true) && ConfigStore.hasBgMedia(ctx);
        int cardAlphaPct = sp.getInt(ConfigStore.KEY_BG_CARD_ALPHA, 75);
        if (bgEnabled && cardAlphaPct < 98) {
            GradientDrawable specBg = new GradientDrawable();
            specBg.setCornerRadius(sdp(14));
            int a = Math.round(130f * (Math.max(0, Math.min(100, cardAlphaPct)) / 100f));
            specBg.setColor(Color.argb(a, 14, 18, 28));
            specsContainer.setBackground(specBg);
        } else {
            specsContainer.setBackground(null);
        }

        // 3. Banner & Background Media (only rebuild when file/transform/toggle actually changes!)
        syncMediaSlot(sp, true);
        syncMediaSlot(sp, false);

        // 4. Device Logo & Dual-Channel RGB / Dual-PNG
        boolean logoEnabled = sp.getBoolean(ConfigStore.KEY_LOGO_ENABLED, false);
        String logoMode = sp.getString(ConfigStore.KEY_LOGO_MODE, ConfigStore.LOGO_MODE_TEXT);
        boolean isImgMode = logoEnabled && ConfigStore.LOGO_MODE_IMAGE.equals(logoMode)
                && (ConfigStore.hasLogoBrandImage(ctx) || ConfigStore.hasLogoImage(ctx));

        boolean legacyRgb = sp.getBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, false);
        int legacyStyle = sp.getInt(ConfigStore.KEY_LOGO_RGB_STYLE, 0);
        int legacySpeed = sp.getInt(ConfigStore.KEY_LOGO_RGB_SPEED, 5);
        int legacyGlow = sp.getInt(ConfigStore.KEY_LOGO_RGB_GLOW, 65);

        boolean brandRgbOn = logoEnabled && sp.getBoolean(ConfigStore.KEY_BRAND_RGB_ENABLED, legacyRgb);
        int brandStyle = sp.getInt(ConfigStore.KEY_BRAND_RGB_STYLE, legacyStyle);
        int brandSpeed = sp.getInt(ConfigStore.KEY_BRAND_RGB_SPEED, legacySpeed);
        int brandGlow = sp.getInt(ConfigStore.KEY_BRAND_RGB_GLOW, legacyGlow);

        boolean textRgbOn = logoEnabled && sp.getBoolean(ConfigStore.KEY_TEXT_RGB_ENABLED, legacyRgb);
        int textStyle = sp.getInt(ConfigStore.KEY_TEXT_RGB_STYLE, legacyStyle);
        int textSpeed = sp.getInt(ConfigStore.KEY_TEXT_RGB_SPEED, legacySpeed);
        int textGlow = sp.getInt(ConfigStore.KEY_TEXT_RGB_GLOW, legacyGlow);

        boolean outlineOn = logoEnabled && sp.getBoolean(ConfigStore.KEY_LOGO_WHITE_OUTLINE, false);
        int outlineSpeed = sp.getInt(ConfigStore.KEY_LOGO_OUTLINE_SPEED, legacySpeed);
        int outlineGlow = sp.getInt(ConfigStore.KEY_LOGO_OUTLINE_GLOW, legacyGlow);

        if (isImgMode) {
            logoTextView.setVisibility(View.GONE);
            logoPngView.setVisibility(View.VISIBLE);
            int hDp = Math.max(24, Math.min(96, sp.getInt(ConfigStore.KEY_LOGO_HEIGHT_DP, 44)));
            ViewGroup.LayoutParams lp = logoPngView.getLayoutParams();
            int targetH = sdp(hDp);
            if (lp != null && lp.height != targetH) {
                lp.height = targetH;
                logoPngView.setLayoutParams(lp);
            }
            File bf = ConfigStore.getLogoBrandImageFile(ctx);
            File tf = ConfigStore.getLogoImageFile(ctx);
            String pngKey = (bf.exists() ? bf.lastModified() : 0L) + "_" + (tf.exists() ? tf.lastModified() : 0L);
            if (!pngKey.equals(lastPngKey)) {
                lastPngKey = pngKey;
                Bitmap bBmp = (bf.exists() && bf.length() > 0) ? BitmapFactory.decodeFile(bf.getAbsolutePath()) : null;
                Bitmap tBmp = (tf.exists() && tf.length() > 0) ? BitmapFactory.decodeFile(tf.getAbsolutePath()) : null;
                logoPngView.setBrandLogoBitmap(bBmp);
                logoPngView.setLogoBitmap(tBmp);
            }
            logoPngView.updateDualRgbConfig(
                    brandRgbOn, brandStyle, brandSpeed, brandGlow,
                    textRgbOn, textStyle, textSpeed, textGlow,
                    outlineOn, outlineSpeed, outlineGlow);
        } else {
            logoPngView.setVisibility(View.GONE);
            logoTextView.setVisibility(View.VISIBLE);
            boolean hideBrand = logoEnabled && sp.getBoolean(ConfigStore.KEY_LOGO_HIDE_BRAND, false);
            if (hideBrand != lastHideBrand) {
                lastHideBrand = hideBrand;
                logoTextView.setBrandDrawable(hideBrand ? null : stockBrandDrawable, hideBrand ? 0 : sdp(7));
            }
            String txt = (logoEnabled && liveLogoText != null && !liveLogoText.trim().isEmpty())
                    ? liveLogoText.trim()
                    : (logoEnabled ? sp.getString(ConfigStore.KEY_LOGO_TEXT, "").trim() : "");
            logoTextView.setText(txt.isEmpty() ? defaultModelSuffix : txt);
            logoTextView.updateDualConfig(
                    brandRgbOn, brandStyle, brandSpeed, brandGlow,
                    textRgbOn, textStyle, textSpeed, textGlow,
                    outlineOn, outlineSpeed, outlineGlow);
        }

        // 5. All 6 Custom Phone Specifications (instant 0ms per keystroke!)
        boolean specsOn = sp.getBoolean(ConfigStore.KEY_SPECS_ENABLED, false);
        tvCpuVal.setText(pickSpec(specsOn, liveCpu, sp.getString(ConfigStore.KEY_SPECS_CPU, ""), "Snapdragon\u00AE 8s Gen 3"));
        tvRamVal.setText(pickSpec(specsOn, liveRam, sp.getString(ConfigStore.KEY_SPECS_RAM, ""), "12 GB"));
        tvStorageVal.setText(pickSpec(specsOn, liveStorage, sp.getString(ConfigStore.KEY_SPECS_STORAGE, ""), "256 GB"));
        tvCompressVal.setText(pickSpec(specsOn, liveCompress, sp.getString(ConfigStore.KEY_SPECS_COMPRESS, ""), "16 GB"));
        tvChipVal.setText(pickSpec(specsOn, liveChip, sp.getString(ConfigStore.KEY_SPECS_CHIP, ""),
                AppStrings.tr(this.appLang, "Supercomputing Chip Q1", "Chip th\u1ec3 thao \u0111i\u1ec7n t\u1eed Q1")));
        tvBatteryVal.setText(pickSpec(specsOn, liveBattery, sp.getString(ConfigStore.KEY_SPECS_BATTERY, ""), "6000 mAh"));
    }

    private String pickSpec(boolean enabled, String liveVal, String prefVal, String stockFallback) {
        if (!enabled) return stockFallback;
        if (liveVal != null && !liveVal.trim().isEmpty()) return liveVal.trim();
        if (prefVal != null && !prefVal.trim().isEmpty()) return prefVal.trim();
        return stockFallback;
    }

    private void syncMediaSlot(SharedPreferences sp, boolean isCard) {
        Context ctx = getContext();
        boolean enabled = sp.getBoolean(isCard ? ConfigStore.KEY_CARD_ENABLED : ConfigStore.KEY_BG_ENABLED, true);
        File activeFile = ConfigStore.getActiveMediaFile(ctx, isCard);
        boolean hasFile = enabled && activeFile.exists() && activeFile.length() > 0;
        String type = ConfigStore.getMediaType(ctx, isCard);
        int rot = sp.getInt(isCard ? ConfigStore.KEY_CARD_ROTATION : ConfigStore.KEY_BG_ROTATION, 0);
        float zoom = sp.getFloat(isCard ? ConfigStore.KEY_CARD_ZOOM : ConfigStore.KEY_BG_ZOOM, 1.0f);
        float ox = sp.getFloat(isCard ? ConfigStore.KEY_CARD_OFFSET_X : ConfigStore.KEY_BG_OFFSET_X, 0.0f);
        float oy = sp.getFloat(isCard ? ConfigStore.KEY_CARD_OFFSET_Y : ConfigStore.KEY_BG_OFFSET_Y, 0.0f);

        String key = hasFile
                ? (type + "|" + activeFile.lastModified() + "|" + activeFile.length() + "|" + rot + "|" + zoom + "|" + ox + "|" + oy)
                : "NONE";

        String prevKey = isCard ? lastCardMediaKey : lastBgMediaKey;
        if (key.equals(prevKey)) {
            return;
        }
        if (isCard) {
            lastCardMediaKey = key;
        } else {
            lastBgMediaKey = key;
        }

        FrameLayout slot = isCard ? bannerMediaSlot : bgMediaSlot;
        releaseMediaSlot(isCard);
        slot.removeAllViews();

        if (!hasFile) {
            if (isCard) {
                bannerPlaceholder.setVisibility(View.VISIBLE);
            }
            return;
        }
        if (isCard) {
            bannerPlaceholder.setVisibility(View.GONE);
        }

        if (ConfigStore.MEDIA_IMAGE.equals(type)) {
            ImageSurfaceView iv = new ImageSurfaceView(ctx, activeFile, rot, zoom, ox, oy);
            slot.addView(iv, new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (isCard) activeCardImage = iv;
            else activeBgImage = iv;
        } else {
            // Live looping video preview (always muted inside editor preview)
            VideoSurfaceView vv = new VideoSurfaceView(ctx, activeFile, true, 0, rot, zoom, ox, oy);
            slot.addView(vv, new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (isCard) activeCardVideo = vv;
            else activeBgVideo = vv;
        }
    }

    private void releaseMediaSlot(boolean isCard) {
        if (isCard) {
            if (activeCardVideo != null) {
                activeCardVideo.releasePlayer();
                activeCardVideo = null;
            }
            if (activeCardImage != null) {
                activeCardImage.releaseImage();
                activeCardImage = null;
            }
        } else {
            if (activeBgVideo != null) {
                activeBgVideo.releasePlayer();
                activeBgVideo = null;
            }
            if (activeBgImage != null) {
                activeBgImage.releaseImage();
                activeBgImage = null;
            }
        }
    }

    public void setContentInsets(int extraTopPx, int extraBottomPx) {
        int side = sdp(14);
        fgContent.setPadding(side, sdp(10) + Math.max(0, extraTopPx), side, sdp(12) + Math.max(0, extraBottomPx));
    }

    public void releaseAllMedia() {
        releaseMediaSlot(true);
        releaseMediaSlot(false);
        lastCardMediaKey = "";
        lastBgMediaKey = "";
    }

    private int sdp(float dpVal) {
        return Math.max(1, Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dpVal * scaleFactor,
                getResources().getDisplayMetrics())));
    }
}
