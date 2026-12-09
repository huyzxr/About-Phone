package com.vivo.aboutphonevideo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;

import de.robv.android.xposed.XposedBridge;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight config + poster/image RAM cache and shared background executor
 * so Activity transitions never stall on IPC or disk decode and display frame 0 instantly.
 */
public final class ConfigCache {
    private static final long CACHE_TTL_MS = 15000L;
    private static final ExecutorService IO_EXEC = Executors.newCachedThreadPool();

    private static volatile Bundle cachedCfg;
    private static volatile long cachedAtMs;

    private static final class CachedBmp {
        final long ts;
        final Bitmap bmp;

        CachedBmp(long ts, Bitmap bmp) {
            this.ts = ts;
            this.bmp = bmp;
        }
    }

    private static final Object BMP_LOCK = new Object();
    private static final Map<String, CachedBmp> BMP_CACHE = new HashMap<>();

    private ConfigCache() {}

    public static ExecutorService executor() {
        return IO_EXEC;
    }

    public static Bundle getFast(Context context, String osTag) {
        long now = SystemClock.uptimeMillis();
        Bundle cur = cachedCfg;
        if (cur != null && (now - cachedAtMs) < CACHE_TTL_MS) {
            return cur;
        }
        return refreshSync(context, osTag);
    }

    public static void prewarmAsync(Context context, String osTag) {
        if (context == null) return;
        final Context appCtx = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        IO_EXEC.execute(() -> {
            Bundle b = refreshSync(appCtx, osTag);
            if (b != null) {
                prewarmBitmaps(appCtx, b);
            }
        });
    }

    /**
     * Returns cached config immediately (0ms, never blocks UI thread) and refreshes asynchronously
     * in the background. Invokes {@code onReadyOnWorker} on IO thread once fresh config arrives.
     */
    public static Bundle getCachedOnly() {
        return cachedCfg;
    }

    public static Bundle getInstantAndRefreshAsync(Context context, String osTag, Runnable onRefreshed) {
        Bundle cur = cachedCfg;
        if (context != null) {
            final Context appCtx = context.getApplicationContext() != null ? context.getApplicationContext() : context;
            IO_EXEC.execute(() -> {
                Bundle fresh = refreshSync(appCtx, osTag);
                if (fresh != null && onRefreshed != null) {
                    onRefreshed.run();
                }
            });
        }
        return cur;
    }

    public static void invalidate() {
        cachedAtMs = 0L;
    }

    public static Bitmap getCachedBitmap(String key, long ts) {
        if (key == null || ts <= 0L) return null;
        synchronized (BMP_LOCK) {
            CachedBmp entry = BMP_CACHE.get(key);
            if (entry != null && entry.ts == ts && entry.bmp != null && !entry.bmp.isRecycled()) {
                return entry.bmp;
            }
        }
        return null;
    }

    public static void putCachedBitmap(String key, long ts, Bitmap bmp) {
        if (key == null || ts <= 0L || bmp == null || bmp.isRecycled()) return;
        synchronized (BMP_LOCK) {
            BMP_CACHE.put(key, new CachedBmp(ts, bmp));
        }
    }

    public static Bitmap decodeUriScaled(Context ctx, Uri uri, boolean fastPoster) {
        if (ctx == null || uri == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                BitmapFactory.decodeStream(in, null, bounds);
            }
            int maxDim = fastPoster ? 1080 : 2160;
            int sample = 1;
            int w = bounds.outWidth;
            int h = bounds.outHeight;
            while (w / sample > maxDim || h / sample > maxDim) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            if (fastPoster) {
                opts.inPreferredConfig = Bitmap.Config.RGB_565;
            }
            try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                return BitmapFactory.decodeStream(in, null, opts);
            }
        } catch (Throwable t) {
            try {
                XposedBridge.log("[AboutPhoneVideo] Decode error: " + t.getMessage());
            } catch (Throwable ignored) {
            }
            return null;
        }
    }

    private static void prewarmBitmaps(Context ctx, Bundle b) {
        if (b.getBoolean(ConfigStore.KEY_CARD_ENABLED, true) && b.getBoolean("card_has_media", false)) {
            String type = b.getString(ConfigStore.KEY_CARD_MEDIA_TYPE, ConfigStore.MEDIA_VIDEO);
            if (ConfigStore.MEDIA_IMAGE.equals(type)) {
                prewarmSingle(ctx, "card_img", b.getLong("card_img_ts", 0L), MediaBridgeProvider.URI_CARD_IMAGE, false);
            } else if (b.getBoolean("card_has_poster", false)) {
                prewarmSingle(ctx, "card_poster", b.getLong("card_poster_ts", 0L), MediaBridgeProvider.URI_CARD_POSTER, true);
            }
        }
        if (b.getBoolean(ConfigStore.KEY_BG_ENABLED, true) && b.getBoolean("bg_has_media", false)) {
            String type = b.getString(ConfigStore.KEY_BG_MEDIA_TYPE, ConfigStore.MEDIA_VIDEO);
            if (ConfigStore.MEDIA_IMAGE.equals(type)) {
                prewarmSingle(ctx, "bg_img", b.getLong("bg_img_ts", 0L), MediaBridgeProvider.URI_BG_IMAGE, false);
            } else if (b.getBoolean("bg_has_poster", false)) {
                prewarmSingle(ctx, "bg_poster", b.getLong("bg_poster_ts", 0L), MediaBridgeProvider.URI_BG_POSTER, true);
            }
        }
        if (b.getBoolean(ConfigStore.KEY_LOGO_ENABLED, false)
                && ConfigStore.LOGO_MODE_IMAGE.equals(b.getString(ConfigStore.KEY_LOGO_MODE, ConfigStore.LOGO_MODE_TEXT))
                && b.getBoolean("logo_has_image", false)) {
            prewarmSingle(ctx, "logo_img", b.getLong("logo_img_ts", 0L), MediaBridgeProvider.URI_LOGO_IMAGE, false);
        }
    }

    private static void prewarmSingle(Context ctx, String key, long ts, Uri uri, boolean fastPoster) {
        if (ts <= 0L || getCachedBitmap(key, ts) != null) return;
        Bitmap bmp = decodeUriScaled(ctx, uri, fastPoster);
        if (bmp != null) {
            putCachedBitmap(key, ts, bmp);
        }
    }

    private static Bundle refreshSync(Context context, String osTag) {
        try {
            Bundle b = context.getContentResolver().call(
                    MediaBridgeProvider.URI_CONFIG,
                    MediaBridgeProvider.METHOD_GET_CONFIG,
                    osTag,
                    null);
            if (b != null) {
                cachedCfg = b;
                cachedAtMs = SystemClock.uptimeMillis();
            }
            return b;
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] Config IPC error: " + t.getMessage());
            return cachedCfg;
        }
    }
}
