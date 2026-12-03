package com.vivo.aboutphonevideo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;

import de.robv.android.xposed.XposedBridge;

import java.io.File;

public class ImageSurfaceView extends ImageView {
    private final Uri imageUri;
    private final File imageFile;
    private final boolean fastPoster;
    private final boolean fadeInOnLoad;
    private final String cacheKey;
    private final long cacheTs;

    private Bitmap bitmap;
    private boolean ownsBitmap;
    private int bmpWidth;
    private int bmpHeight;
    private volatile boolean released = false;

    private int rotation;
    private float zoom;
    private float offsetX;
    private float offsetY;

    public ImageSurfaceView(Context context, Uri imageUri, int rotation, float zoom, float offsetX, float offsetY) {
        this(context, imageUri, null, rotation, zoom, offsetX, offsetY, false, true, null, 0L);
    }

    public ImageSurfaceView(Context context, Uri imageUri, int rotation, float zoom, float offsetX, float offsetY,
                            boolean fastPoster, boolean fadeInOnLoad, String cacheKey, long cacheTs) {
        this(context, imageUri, null, rotation, zoom, offsetX, offsetY, fastPoster, fadeInOnLoad, cacheKey, cacheTs);
    }

    public ImageSurfaceView(Context context, File imageFile, int rotation, float zoom, float offsetX, float offsetY) {
        this(context, null, imageFile, rotation, zoom, offsetX, offsetY, false, false, null, 0L);
    }

    private ImageSurfaceView(Context context, Uri imageUri, File imageFile,
                             int rotation, float zoom, float offsetX, float offsetY,
                             boolean fastPoster, boolean fadeInOnLoad,
                             String cacheKey, long cacheTs) {
        super(context);
        this.imageUri = imageUri;
        this.imageFile = imageFile;
        this.fastPoster = fastPoster;
        this.fadeInOnLoad = fadeInOnLoad;
        this.cacheKey = cacheKey;
        this.cacheTs = cacheTs;
        this.rotation = TransformMath.normalizeRotation(rotation);
        this.zoom = TransformMath.clampZoom(zoom);
        this.offsetX = TransformMath.clampOffset(offsetX);
        this.offsetY = TransformMath.clampOffset(offsetY);
        setScaleType(ScaleType.MATRIX);

        Bitmap cached = ConfigCache.getCachedBitmap(cacheKey, cacheTs);
        if (cached != null) {
            this.bitmap = cached;
            this.ownsBitmap = false;
            this.bmpWidth = cached.getWidth();
            this.bmpHeight = cached.getHeight();
            setImageBitmap(cached);
            setAlpha(1.0f);
            applyMatrix();
            return;
        }

        if (fadeInOnLoad) {
            setAlpha(0.0f);
        }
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
        final Context ctx = getContext().getApplicationContext() != null
                ? getContext().getApplicationContext()
                : getContext();
        ConfigCache.executor().execute(() -> {
            Bitmap decoded = decodeScaledBitmap(ctx);
            if (decoded == null) {
                return;
            }
            boolean cachedInStore = false;
            if (this.cacheKey != null && this.cacheTs > 0L) {
                ConfigCache.putCachedBitmap(this.cacheKey, this.cacheTs, decoded);
                cachedInStore = true;
            }
            if (this.released) {
                if (!cachedInStore) {
                    decoded.recycle();
                }
                return;
            }
            final boolean isOwned = !cachedInStore;
            post(() -> {
                if (this.released) {
                    if (isOwned) {
                        decoded.recycle();
                    }
                    return;
                }
                this.bitmap = decoded;
                this.ownsBitmap = isOwned;
                this.bmpWidth = decoded.getWidth();
                this.bmpHeight = decoded.getHeight();
                setImageBitmap(decoded);
                applyMatrix();
                if (this.fadeInOnLoad) {
                    animate().alpha(1.0f)
                            .setDuration(this.fastPoster ? 120L : 180L)
                            .setInterpolator(new DecelerateInterpolator())
                            .start();
                }
            });
        });
    }

    private Bitmap decodeScaledBitmap(Context ctx) {
        try {
            if (this.imageFile != null) {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(this.imageFile.getAbsolutePath(), bounds);
                int maxDim = this.fastPoster ? 1080 : 2160;
                int sample = 1;
                int w = bounds.outWidth;
                int h = bounds.outHeight;
                while (w / sample > maxDim || h / sample > maxDim) {
                    sample *= 2;
                }
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = sample;
                if (this.fastPoster) {
                    opts.inPreferredConfig = Bitmap.Config.RGB_565;
                }
                return BitmapFactory.decodeFile(this.imageFile.getAbsolutePath(), opts);
            }
            if (this.imageUri != null) {
                return ConfigCache.decodeUriScaled(ctx, this.imageUri, this.fastPoster);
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
        animate().cancel();
        setImageDrawable(null);
        if (this.bitmap != null) {
            if (this.ownsBitmap && !this.bitmap.isRecycled()) {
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
