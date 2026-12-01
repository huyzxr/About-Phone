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
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;
import java.util.Locale;

/**
 * Full-screen Liquid Glass Crop (Zoom & Pan) + Rotate editor for both Images and Videos.
 */
public final class MediaEditorDialog {
    private MediaEditorDialog() {}

    public interface OnSavedListener {
        void onSaved();
    }

    public static void show(Activity activity, boolean isCard, boolean isVi, OnSavedListener onSaved) {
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
        root.setBackgroundColor(Color.parseColor("#0A0F1F"));
        int pad = dp(activity, 18);
        root.setPadding(pad, dp(activity, 28), pad, dp(activity, 24));

        // Header
        TextView title = new TextView(activity);
        title.setText(isVi
                ? (isCard ? "Cắt & Xoay — Ảnh/Video thẻ" : "Cắt & Xoay — Ảnh/Video nền")
                : (isCard ? "Crop & Rotate — Card Media" : "Crop & Rotate — Background Media"));
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        root.addView(title);

        TextView hint = new TextView(activity);
        hint.setText(isVi
                ? "Kéo để căn vị trí • Chụm 2 ngón hoặc dùng thanh trượt để phóng to"
                : "Drag to pan • Pinch or use slider to zoom • Tap buttons to rotate");
        hint.setTextColor(Color.parseColor("#9FB0CF"));
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        hint.setPadding(0, dp(activity, 4), 0, dp(activity, 14));
        root.addView(hint);

        // Preview Stage Container
        FrameLayout stage = new FrameLayout(activity);
        LinearLayout.LayoutParams stageLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(stage, stageLp);

        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        int availW = dm.widthPixels - pad * 2;
        int availH = (int) (dm.heightPixels * 0.50f);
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
        cropFrame.setBackgroundColor(Color.parseColor("#11182B"));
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

        // Subtle Rule-of-Thirds grid + border overlay
        cropFrame.addView(new CropGridOverlay(activity, cornerPx), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams cropLp = new FrameLayout.LayoutParams(cropW, cropH, Gravity.CENTER);
        stage.addView(cropFrame, cropLp);

        // Live Info Badge
        TextView infoBadge = new TextView(activity);
        infoBadge.setTextColor(Color.parseColor("#8CF0B6"));
        infoBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        infoBadge.setGravity(Gravity.CENTER);
        infoBadge.setPadding(0, dp(activity, 10), 0, dp(activity, 6));
        root.addView(infoBadge);

        // Zoom Slider
        LinearLayout zoomRow = new LinearLayout(activity);
        zoomRow.setOrientation(LinearLayout.HORIZONTAL);
        zoomRow.setGravity(Gravity.CENTER_VERTICAL);
        zoomRow.setPadding(0, dp(activity, 4), 0, dp(activity, 10));

        TextView zoomLbl = new TextView(activity);
        zoomLbl.setText(isVi ? "Thu phóng" : "Zoom");
        zoomLbl.setTextColor(Color.parseColor("#D9E4FA"));
        zoomLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        zoomRow.addView(zoomLbl);

        SeekBar zoomSeek = new SeekBar(activity);
        zoomSeek.setMax(300); // 1.00x .. 4.00x
        zoomSeek.setProgress(Math.round((zoom[0] - 1.0f) * 100f));
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sbLp.leftMargin = dp(activity, 10);
        zoomRow.addView(zoomSeek, sbLp);
        root.addView(zoomRow);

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
        zoomSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingSlider[0]) return;
                zoom[0] = 1.0f + (progress / 100.0f);
                applyToPreview.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // Touch gestures (1-finger drag + 2-finger pinch zoom)
        ScaleGestureDetector scaleDetector = new ScaleGestureDetector(activity, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                zoom[0] = TransformMath.clampZoom(zoom[0] * detector.getScaleFactor());
                updatingSlider[0] = true;
                zoomSeek.setProgress(Math.round((zoom[0] - 1.0f) * 100f));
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
                    dragging[0] = false;
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging[0] = false;
                    break;
            }
            return true;
        });

        // Rotate & Reset controls row
        LinearLayout toolRow = new LinearLayout(activity);
        toolRow.setOrientation(LinearLayout.HORIZONTAL);
        toolRow.setGravity(Gravity.CENTER);
        toolRow.setPadding(0, dp(activity, 4), 0, dp(activity, 14));

        toolRow.addView(makeBtn(activity, isVi ? "⟲ Xoay trái" : "⟲ -90°", "#2A395F", v -> {
            rotation[0] = TransformMath.normalizeRotation(rotation[0] - 90);
            applyToPreview.run();
        }), weightedLp(activity));

        toolRow.addView(makeBtn(activity, isVi ? "⟳ Xoay phải" : "⟳ +90°", "#2A395F", v -> {
            rotation[0] = TransformMath.normalizeRotation(rotation[0] + 90);
            applyToPreview.run();
        }), weightedLp(activity));

        toolRow.addView(makeBtn(activity, isVi ? "Đặt lại" : "Reset", "#33FFFFFF", v -> {
            rotation[0] = 0;
            zoom[0] = 1.0f;
            offsetX[0] = 0.0f;
            offsetY[0] = 0.0f;
            updatingSlider[0] = true;
            zoomSeek.setProgress(0);
            updatingSlider[0] = false;
            applyToPreview.run();
        }), weightedLp(activity));

        root.addView(toolRow);

        // Bottom Cancel / Save row
        LinearLayout bottomRow = new LinearLayout(activity);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);

        bottomRow.addView(makeBtn(activity, isVi ? "Hủy" : "Cancel", "#33FFFFFF", v -> dialog.dismiss()), weightedLp(activity));
        bottomRow.addView(makeBtn(activity, isVi ? "Lưu thay đổi" : "Save", "#4E8CFF", v -> {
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
        }), weightedLp(activity));
        root.addView(bottomRow);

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
            w.setBackgroundDrawable(new ColorDrawable(Color.parseColor("#0A0F1F")));
        }
        dialog.show();
    }

    private static LinearLayout.LayoutParams weightedLp(Activity a) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        int m = dp(a, 5);
        lp.setMargins(m, 0, m, 0);
        return lp;
    }

    private static Button makeBtn(Activity a, String label, String hex, View.OnClickListener l) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        b.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(a, 20));
        gd.setColor(Color.parseColor(hex));
        b.setBackground(gd);
        b.setOnClickListener(l);
        return b;
    }

    private static int dp(Activity a, int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, a.getResources().getDisplayMetrics());
    }

    private static final class CropGridOverlay extends View {
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float cornerPx;

        CropGridOverlay(Activity a, float cornerPx) {
            super(a);
            this.cornerPx = cornerPx;
            gridPaint.setColor(Color.argb(95, 255, 255, 255));
            gridPaint.setStrokeWidth(dp(a, 1));
            borderPaint.setColor(Color.argb(190, 140, 240, 182));
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(a, 2));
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
        }
    }
}
