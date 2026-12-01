package com.vivo.aboutphonevideo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;

import de.robv.android.xposed.XposedBridge;

import java.io.File;
import java.io.InputStream;

public class ImageSurfaceView extends ImageView {
    private final Uri imageUri;
    private final File imageFile;
    private Bitmap bitmap;
    private int bmpWidth;
    private int bmpHeight;
    private volatile boolean released = false;

    private int rotation;
    private float zoom;
    private float offsetX;
    private float offsetY;

    public ImageSurfaceView(Context context, Uri imageUri, int rotation, float zoom, float offsetX, float offsetY) {
        this(context, imageUri, null, rotation, zoom, offsetX, offsetY);
    }

    public ImageSurfaceView(Context context, File imageFile, int rotation, float zoom, float offsetX, float offsetY) {
        this(context, null, imageFile, rotation, zoom, offsetX, offsetY);
    }

    private ImageSurfaceView(Context context, Uri imageUri, File imageFile,
                             int rotation, float zoom, float offsetX, float offsetY) {
        super(context);
        this.imageUri = imageUri;
        this.imageFile = imageFile;
        this.rotation = TransformMath.normalizeRotation(rotation);
        this.zoom = TransformMath.clampZoom(zoom);
        this.offsetX = TransformMath.clampOffset(offsetX);
        this.offsetY = TransformMath.clampOffset(offsetY);
        setScaleType(ScaleType.MATRIX);
        loadImageAsync();
    }

    public void setTransformParams(int rotation, float zoom, float offsetX, float offsetY) {
        this.rotation = TransformMath.normalizeRotation(rotation);
        this.zoom = TransformMath.clampZoom(zoom);
        this.offsetX = TransformMath.clampOffset(offsetX);
        this.offsetY = TransformMath.clampOffset(offsetY);
        applyMatrix();
    }

    public int getContentWidth() {
        return this.bmpWidth;
    }

    public int getContentHeight() {
        return this.bmpHeight;
    }

    private void loadImageAsync() {
        new Thread(() -> {
            Bitmap decoded = decodeScaledBitmap();
            if (decoded == null) {
                return;
            }
            if (this.released) {
                decoded.recycle();
                return;
            }
            post(() -> {
                if (this.released) {
                    decoded.recycle();
                    return;
                }
                this.bitmap = decoded;
                this.bmpWidth = decoded.getWidth();
                this.bmpHeight = decoded.getHeight();
                setImageBitmap(decoded);
                applyMatrix();
            });
        }).start();
    }

    private Bitmap decodeScaledBitmap() {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            if (this.imageFile != null) {
                BitmapFactory.decodeFile(this.imageFile.getAbsolutePath(), bounds);
            } else if (this.imageUri != null) {
                try (InputStream in = getContext().getContentResolver().openInputStream(this.imageUri)) {
                    if (in == null) return null;
                    BitmapFactory.decodeStream(in, null, bounds);
                }
            }
            int maxDim = 2160;
            int sample = 1;
            int w = bounds.outWidth;
            int h = bounds.outHeight;
            while (w / sample > maxDim || h / sample > maxDim) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            if (this.imageFile != null) {
                return BitmapFactory.decodeFile(this.imageFile.getAbsolutePath(), opts);
            } else if (this.imageUri != null) {
                try (InputStream in = getContext().getContentResolver().openInputStream(this.imageUri)) {
                    if (in == null) return null;
                    return BitmapFactory.decodeStream(in, null, opts);
                }
            }
        } catch (Throwable t) {
            try {
                XposedBridge.log("[AboutPhoneVideo] Image load error: " + t.getMessage());
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private void applyMatrix() {
        int viewW = getWidth();
        int viewH = getHeight();
        if (viewW <= 0 || viewH <= 0 || this.bmpWidth <= 0 || this.bmpHeight <= 0) {
            return;
        }
        setImageMatrix(TransformMath.buildImageMatrix(
                viewW, viewH, this.bmpWidth, this.bmpHeight,
                this.rotation, this.zoom, this.offsetX, this.offsetY));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        applyMatrix();
    }

    public void releaseImage() {
        this.released = true;
        setImageDrawable(null);
        if (this.bitmap != null) {
            if (!this.bitmap.isRecycled()) {
                this.bitmap.recycle();
            }
            this.bitmap = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        releaseImage();
        super.onDetachedFromWindow();
    }
}
