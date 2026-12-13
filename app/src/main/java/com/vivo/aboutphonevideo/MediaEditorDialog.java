package com.vivo.aboutphonevideo;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.Locale;

/**
 * Full-screen iOS Photos-style Crop (Zoom & Pan) + Rotate editor for both Images and Videos.
 */
public final class MediaEditorDialog {
    private MediaEditorDialog() {}

    public interface OnSavedListener {
        void onSaved();
    }

    public static void show(Activity activity, boolean isCard, String appLang, OnSavedListener onSaved) {
        SharedPreferences sp = ConfigStore.prefs(activity);
        String mediaType = ConfigStore.getMediaType(activity, isCard);
        File mediaFile = ConfigStore.getActiveMediaFile(activity, isCard);
        if (!mediaFile.exists() || mediaFile.length() <= 0) {
            return;
        }

        final int[] rotation = {sp.getInt(isCard ? ConfigStore.KEY_CARD_ROTATION : ConfigStore.KEY_BG_ROTATION, 0)};
        final float[] zoom = {TransformMath.clampZoom(sp.getFloat(isCard ? ConfigStore.KEY_CARD_ZOOM : ConfigStore.KEY_BG_ZOOM, 1.0f))};
        final float[] offsetX = {TransformMath.clampOffset(sp.getFloat(isCard ? ConfigStore.KEY_CARD_OFFSET_X : ConfigStore.KEY_BG_OFFSET_X, 0.0f))};
        final float[] offsetY = {TransformMath.clampOffset(sp.getFloat(isCard ? ConfigStore.KEY_CARD_OFFSET_Y : ConfigStore.KEY_BG_OFFSET_Y, 0.0f))};

        final Dialog dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(IosWidgets.COLOR_BG_GROUPED);
        RgbLogoEffect.disableVivoNightMode(root);

        // iOS Top Navigation Bar (Cancel | Title | Done) with safe status-bar inset
        final int initTop = getStatusBarHeight(activity);
        final LinearLayout navBar = new LinearLayout(activity);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setGravity(Gravity.CENTER_VERTICAL);
        navBar.setBackgroundColor(IosWidgets.COLOR_NAV_BAR);
        navBar.setPadding(dp(activity, 14), initTop + dp(activity, 10), dp(activity, 14), dp(activity, 12));

        TextView cancelBtn = new TextView(activity);
        cancelBtn.setText(AppStrings.tr(appLang, "Cancel", "H\u1ee7y"));
        cancelBtn.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        cancelBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        cancelBtn.setPadding(dp(activity, 6), dp(activity, 6), dp(activity, 6), dp(activity, 6));
        IosWidgets.attachTouchDim(cancelBtn);
        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        navBar.addView(cancelBtn);

        TextView title = new TextView(activity);
        title.setText(isCard
                ? AppStrings.tr(appLang, "Crop Card Media", "C\u1eaft & Xoay (Th\u1ebb)")
                : AppStrings.tr(appLang, "Crop Background", "C\u1eaft & Xoay (N\u1ec1n)"));
        title.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setGravity(Gravity.CENTER);
        navBar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView doneBtn = new TextView(activity);
        doneBtn.setText(AppStrings.tr(appLang, "Done", "Xong"));
        doneBtn.setTextColor(IosWidgets.COLOR_IOS_YELLOW);
        doneBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        doneBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        doneBtn.setPadding(dp(activity, 6), dp(activity, 6), dp(activity, 6), dp(activity, 6));
        IosWidgets.attachTouchDim(doneBtn);
        doneBtn.setOnClickListener(v -> {
            sp.edit()
                    .putInt(isCard ? ConfigStore.KEY_CARD_ROTATION : ConfigStore.KEY_BG_ROTATION, rotation[0])
                    .putFloat(isCard ? ConfigStore.KEY_CARD_ZOOM : ConfigStore.KEY_BG_ZOOM, zoom[0])
                    .putFloat(isCard ? ConfigStore.KEY_CARD_OFFSET_X : ConfigStore.KEY_BG_OFFSET_X, offsetX[0])
                    .putFloat(isCard ? ConfigStore.KEY_CARD_OFFSET_Y : ConfigStore.KEY_BG_OFFSET_Y, offsetY[0])
                    .apply();
            dialog.dismiss();
            if (onSaved != null) {
                onSaved.onSaved();
            }
        });
        navBar.addView(doneBtn);
        root.addView(navBar);
        root.addView(IosWidgets.createHairline(activity, 0));

        // Preview Stage Container
        FrameLayout stage = new FrameLayout(activity);
        int stagePad = dp(activity, 18);
        stage.setPadding(stagePad, dp(activity, 14), stagePad, dp(activity, 10));
        root.addView(stage, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        int availW = dm.widthPixels - stagePad * 2;
        int availH = (int) (dm.heightPixels * 0.54f);
        int cropW;
        int cropH;
        if (isCard) {
            float aspect = 1.55f;
            cropW = availW;
            cropH = Math.min(availH, Math.round(cropW / aspect));
            cropW = Math.round(cropH * aspect);
        } else {
            float screenAspect = (float) dm.widthPixels / Math.max(1, dm.heightPixels);
            cropH = availH;
            cropW = Math.min(availW, Math.round(cropH * screenAspect));
            cropH = Math.round(cropW / screenAspect);
        }

        final int cornerPx = isCard
                ? dp(activity, sp.getInt(ConfigStore.KEY_CARD_CORNER_DP, 18))
                : dp(activity, 20);

        FrameLayout cropFrame = new FrameLayout(activity);
        cropFrame.setBackgroundColor(0xFF141416);
        cropFrame.setClipToOutline(true);
        cropFrame.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerPx);
            }
        });

        final VideoSurfaceView videoPreview;
        final ImageSurfaceView imagePreview;
        if (ConfigStore.MEDIA_IMAGE.equals(mediaType)) {
            videoPreview = null;
            imagePreview = new ImageSurfaceView(activity, mediaFile, rotation[0], zoom[0], offsetX[0], offsetY[0]);
            cropFrame.addView(imagePreview, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            imagePreview = null;
            videoPreview = new VideoSurfaceView(activity, mediaFile, true, 0, rotation[0], zoom[0], offsetX[0], offsetY[0]);
            cropFrame.addView(videoPreview, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        cropFrame.addView(new IosCropGridOverlay(activity, cornerPx), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        stage.addView(cropFrame, new FrameLayout.LayoutParams(cropW, cropH, Gravity.CENTER));

        // Bottom iOS Control Sheet
        LinearLayout dock = new LinearLayout(activity);
        dock.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable dockBg = new GradientDrawable();
        dockBg.setCornerRadii(new float[]{
                dp(activity, 22), dp(activity, 22),
                dp(activity, 22), dp(activity, 22),
                0, 0, 0, 0
        });
        dockBg.setColor(IosWidgets.COLOR_CARD);
        dockBg.setStroke(Math.max(1, dp(activity, 1) / 2), IosWidgets.COLOR_CARD_STROKE);
        dock.setBackground(dockBg);
        dock.setPadding(dp(activity, 18), dp(activity, 14), dp(activity, 18), dp(activity, 26));

        // Hint + Live Badge Row
        LinearLayout metaRow = new LinearLayout(activity);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.setPadding(0, 0, 0, dp(activity, 10));

        TextView hint = new TextView(activity);
        hint.setText(AppStrings.tr(appLang,
                "Drag to pan \u2022 Pinch or slide to zoom",
                "K\u00e9o \u0111\u1ec3 c\u0103n ch\u1ec9nh \u2022 Ch\u1ee5m 2 ng\u00f3n \u0111\u1ec3 ph\u00f3ng to"));
        hint.setTextColor(IosWidgets.COLOR_LABEL_SECONDARY);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        metaRow.addView(hint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView infoBadge = new TextView(activity);
        infoBadge.setTextColor(IosWidgets.COLOR_IOS_YELLOW);
        infoBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        infoBadge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        infoBadge.setPadding(dp(activity, 10), dp(activity, 4), dp(activity, 10), dp(activity, 4));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(dp(activity, 10));
        badgeBg.setColor(0xFF2C2C2E);
        infoBadge.setBackground(badgeBg);
        metaRow.addView(infoBadge);
        dock.addView(metaRow);

        // iOS Zoom Slider Row
        LinearLayout zoomRow = new LinearLayout(activity);
        zoomRow.setOrientation(LinearLayout.HORIZONTAL);
        zoomRow.setGravity(Gravity.CENTER_VERTICAL);
        zoomRow.setPadding(0, 0, 0, dp(activity, 12));

        TextView zoomLbl = new TextView(activity);
        zoomLbl.setText(AppStrings.tr(appLang, "Zoom", "Thu ph\u00f3ng"));
        zoomLbl.setTextColor(IosWidgets.COLOR_LABEL_PRIMARY);
        zoomLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        zoomRow.addView(zoomLbl);

        IosWidgets.IosSlider zoomSlider = new IosWidgets.IosSlider(activity);
        zoomSlider.setRange(0, 300); // 1.00x .. 4.00x
        zoomSlider.setValue(Math.round((zoom[0] - 1.0f) * 100f));
        zoomSlider.setAccentColor(IosWidgets.COLOR_IOS_YELLOW);
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sbLp.leftMargin = dp(activity, 12);
        zoomRow.addView(zoomSlider, sbLp);
        dock.addView(zoomRow);

        Runnable applyToPreview = () -> {
            rotation[0] = TransformMath.normalizeRotation(rotation[0]);
            zoom[0] = TransformMath.clampZoom(zoom[0]);
            offsetX[0] = TransformMath.clampOffset(offsetX[0]);
            offsetY[0] = TransformMath.clampOffset(offsetY[0]);
            if (videoPreview != null) {
                videoPreview.setTransformParams(rotation[0], zoom[0], offsetX[0], offsetY[0]);
            }
            if (imagePreview != null) {
                imagePreview.setTransformParams(rotation[0], zoom[0], offsetX[0], offsetY[0]);
            }
            infoBadge.setText(String.format(Locale.US, "%d\u00B0  \u2022  %.2fx", rotation[0], zoom[0]));
        };
        applyToPreview.run();

        final boolean[] updatingSlider = {false};
        zoomSlider.setOnValueChangeListener((progress, fromUser) -> {
            if (!fromUser || updatingSlider[0]) return;
            zoom[0] = 1.0f + (progress / 100.0f);
            applyToPreview.run();
        });

        // Touch gestures (1-finger drag + 2-finger pinch zoom)
        ScaleGestureDetector scaleDetector = new ScaleGestureDetector(activity, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                zoom[0] = TransformMath.clampZoom(zoom[0] * detector.getScaleFactor());
                updatingSlider[0] = true;
                zoomSlider.setValue(Math.round((zoom[0] - 1.0f) * 100f));
                updatingSlider[0] = false;
                applyToPreview.run();
                return true;
            }
        });

        final float[] lastTouch = {0f, 0f};
        final boolean[] dragging = {false};
        cropFrame.setOnTouchListener((v, event) -> {
            scaleDetector.onTouchEvent(event);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastTouch[0] = event.getX();
                    lastTouch[1] = event.getY();
                    dragging[0] = true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (dragging[0] && !scaleDetector.isInProgress() && event.getPointerCount() == 1) {
                        float dx = event.getX() - lastTouch[0];
                        float dy = event.getY() - lastTouch[1];
                        lastTouch[0] = event.getX();
                        lastTouch[1] = event.getY();

                        int cw = (videoPreview != null) ? videoPreview.getContentWidth() : imagePreview.getContentWidth();
                        int ch = (videoPreview != null) ? videoPreview.getContentHeight() : imagePreview.getContentHeight();
                        float[] maxOff = TransformMath.computeMaxOffsets(v.getWidth(), v.getHeight(), cw, ch, rotation[0], zoom[0]);
                        if (maxOff[0] > 1f) {
                            offsetX[0] = TransformMath.clampOffset(offsetX[0] + dx / maxOff[0]);
                        } else {
                            offsetX[0] = 0f;
                        }
                        if (maxOff[1] > 1f) {
                            offsetY[0] = TransformMath.clampOffset(offsetY[0] + dy / maxOff[1]);
                        } else {
                            offsetY[0] = 0f;
                        }
                        applyToPreview.run();
                    }
                    break;
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging[0] = false;
                    break;
            }
            return true;
        });

        // Rotate & Reset row
        LinearLayout toolRow = new LinearLayout(activity);
        toolRow.setOrientation(LinearLayout.HORIZONTAL);
        toolRow.setGravity(Gravity.CENTER);

        toolRow.addView(IosWidgets.createIosButton(activity, AppStrings.tr(appLang, "\u27F2 -90\u00B0", "\u27F2 Xoay tr\u00e1i"),
                IosWidgets.COLOR_CARD_ELEVATED, IosWidgets.COLOR_LABEL_PRIMARY, v -> {
                    rotation[0] = TransformMath.normalizeRotation(rotation[0] - 90);
                    applyToPreview.run();
                }), weightedLp(activity));

        toolRow.addView(IosWidgets.createIosButton(activity, AppStrings.tr(appLang, "\u27F3 +90\u00B0", "\u27F3 Xoay ph\u1ea3i"),
                IosWidgets.COLOR_CARD_ELEVATED, IosWidgets.COLOR_LABEL_PRIMARY, v -> {
                    rotation[0] = TransformMath.normalizeRotation(rotation[0] + 90);
                    applyToPreview.run();
                }), weightedLp(activity));

        toolRow.addView(IosWidgets.createIosButton(activity, AppStrings.tr(appLang, "Reset", "\u0110\u1eb7t l\u1ea1i"),
                0x28FF453A, IosWidgets.COLOR_IOS_RED, v -> {
                    rotation[0] = 0;
                    zoom[0] = 1.0f;
                    offsetX[0] = 0.0f;
                    offsetY[0] = 0.0f;
                    updatingSlider[0] = true;
                    zoomSlider.setValue(0);
                    updatingSlider[0] = false;
                    applyToPreview.run();
                }), weightedLp(activity));

        dock.addView(toolRow);
        root.addView(dock);

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sysTop = insets.getInsets(
                        WindowInsets.Type.statusBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets sysBot = insets.getInsets(WindowInsets.Type.navigationBars());
                top = sysTop.top > 0 ? sysTop.top : initTop;
                bottom = Math.max(dp(activity, 16), sysBot.bottom);
            } else {
                top = Math.max(initTop, insets.getSystemWindowInsetTop());
                bottom = Math.max(dp(activity, 16), insets.getSystemWindowInsetBottom());
            }
            navBar.setPadding(dp(activity, 14), top + dp(activity, 8), dp(activity, 14), dp(activity, 12));
            dock.setPadding(dp(activity, 18), dp(activity, 14), dp(activity, 18), bottom + dp(activity, 14));
            return insets;
        });
        root.requestApplyInsets();

        dialog.setOnDismissListener(d -> {
            if (videoPreview != null) {
                videoPreview.releasePlayer();
            }
            if (imagePreview != null) {
                imagePreview.releaseImage();
            }
        });

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(new ColorDrawable(IosWidgets.COLOR_BG_GROUPED));
            w.setStatusBarColor(IosWidgets.COLOR_NAV_BAR);
            w.setNavigationBarColor(IosWidgets.COLOR_CARD);
        }
        dialog.show();
    }

    private static LinearLayout.LayoutParams weightedLp(Activity a) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        int m = dp(a, 4);
        lp.setMargins(m, 0, m, 0);
        return lp;
    }

    private static int dp(Activity a, int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, a.getResources().getDisplayMetrics());
    }

    private static int getStatusBarHeight(Activity a) {
        int resId = a.getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resId > 0) {
            int h = a.getResources().getDimensionPixelSize(resId);
            if (h > 0) return h;
        }
        return dp(a, 36);
    }

    private static final class IosCropGridOverlay extends View {
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bracketPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float cornerPx;
        private final float bracketLen;

        IosCropGridOverlay(Activity a, float cornerPx) {
            super(a);
            this.cornerPx = cornerPx;
            this.bracketLen = dp(a, 22);
            gridPaint.setColor(0x58FFFFFF);
            gridPaint.setStrokeWidth(Math.max(1f, dp(a, 1) * 0.7f));
            borderPaint.setColor(0x99FFFFFF);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(a, 1));
            bracketPaint.setColor(0xFFFFFFFF);
            bracketPaint.setStyle(Paint.Style.STROKE);
            bracketPaint.setStrokeWidth(dp(a, 3));
            bracketPaint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            c.drawLine(w / 3f, 0, w / 3f, h, gridPaint);
            c.drawLine(w * 2f / 3f, 0, w * 2f / 3f, h, gridPaint);
            c.drawLine(0, h / 3f, w, h / 3f, gridPaint);
            c.drawLine(0, h * 2f / 3f, w, h * 2f / 3f, gridPaint);
            c.drawRoundRect(1, 1, w - 1, h - 1, cornerPx, cornerPx, borderPaint);

            // Signature iOS Photos white corner L-brackets
            float ins = 3f;
            c.drawLine(ins, ins + bracketLen, ins, ins, bracketPaint);
            c.drawLine(ins, ins, ins + bracketLen, ins, bracketPaint);

            c.drawLine(w - ins - bracketLen, ins, w - ins, ins, bracketPaint);
            c.drawLine(w - ins, ins, w - ins, ins + bracketLen, bracketPaint);

            c.drawLine(ins, h - ins - bracketLen, ins, h - ins, bracketPaint);
            c.drawLine(ins, h - ins, ins + bracketLen, h - ins, bracketPaint);

            c.drawLine(w - ins - bracketLen, h - ins, w - ins, h - ins, bracketPaint);
            c.drawLine(w - ins, h - ins, w - ins, h - ins - bracketLen, bracketPaint);
        }
    }
}
