package com.vivo.aboutphonevideo;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

/**
 * Flicker-free unified media host:
 * - VideoSurfaceView stays opaque (alpha=1f, setOpaque(true)) underneath so the GPU/HWC
 *   never toggles composition modes or flashes on TextureView alpha animations.
 * - First-frame poster (or solid dark cover) sits ON TOP, displays synchronously from RAM cache
 *   at Frame 0, and smoothly fades 1f -> 0f ONLY after >=2 genuine GPU video frames arrive.
 * - Uses View.INVISIBLE instead of removeView()/GONE after fade so ZERO requestLayout() occurs.
 */
public class MediaHostView extends FrameLayout {
    private static final int FALLBACK_DARK = Color.parseColor("#0B0F18");

    private VideoSurfaceView videoView;
    private ImageSurfaceView imageView;
    private ImageSurfaceView posterView;
    private View coverView;

    public MediaHostView(Context context, boolean isCard, Bundle cfg) {
        super(context);
        setBackgroundColor(FALLBACK_DARK);

        String typeKey = isCard ? ConfigStore.KEY_CARD_MEDIA_TYPE : ConfigStore.KEY_BG_MEDIA_TYPE;
        String rotKey = isCard ? ConfigStore.KEY_CARD_ROTATION : ConfigStore.KEY_BG_ROTATION;
        String zoomKey = isCard ? ConfigStore.KEY_CARD_ZOOM : ConfigStore.KEY_BG_ZOOM;
        String oxKey = isCard ? ConfigStore.KEY_CARD_OFFSET_X : ConfigStore.KEY_BG_OFFSET_X;
        String oyKey = isCard ? ConfigStore.KEY_CARD_OFFSET_Y : ConfigStore.KEY_BG_OFFSET_Y;

        String mediaType = cfg.getString(typeKey, ConfigStore.MEDIA_VIDEO);
        int rotation = cfg.getInt(rotKey, 0);
        float zoom = cfg.getFloat(zoomKey, 1.0f);
        float offsetX = cfg.getFloat(oxKey, 0.0f);
        float offsetY = cfg.getFloat(oyKey, 0.0f);

        LayoutParams lp = new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);

        if (ConfigStore.MEDIA_IMAGE.equals(mediaType)) {
            Uri uri = isCard ? MediaBridgeProvider.URI_CARD_IMAGE : MediaBridgeProvider.URI_BG_IMAGE;
            String key = isCard ? "card_img" : "bg_img";
            long ts = cfg.getLong(isCard ? "card_img_ts" : "bg_img_ts", 0L);
            this.imageView = new ImageSurfaceView(context, uri, rotation, zoom, offsetX, offsetY, false, true, key, ts);
            addView(this.imageView, lp);
        } else {
            // 1. Add opaque TextureView at bottom (index 0) - never alpha animated
            Uri uri = isCard ? MediaBridgeProvider.URI_CARD_VIDEO : MediaBridgeProvider.URI_BG_VIDEO;
            boolean muted = cfg.getBoolean(isCard ? ConfigStore.KEY_CARD_MUTED : ConfigStore.KEY_BG_MUTED, true);
            int volume = cfg.getInt(isCard ? ConfigStore.KEY_CARD_VOLUME : ConfigStore.KEY_BG_VOLUME, isCard ? 60 : 40);
            this.videoView = new VideoSurfaceView(context, uri, muted, volume, rotation, zoom, offsetX, offsetY);
            addView(this.videoView, lp);

            // 2. Add poster (or dark cover) ON TOP (index 1) so TextureView initialization is 100% hidden
            boolean hasPoster = cfg.getBoolean(isCard ? "card_has_poster" : "bg_has_poster", false);
            final View topCover;
            if (hasPoster) {
                Uri posterUri = isCard ? MediaBridgeProvider.URI_CARD_POSTER : MediaBridgeProvider.URI_BG_POSTER;
                String posterKey = isCard ? "card_poster" : "bg_poster";
                long posterTs = cfg.getLong(isCard ? "card_poster_ts" : "bg_poster_ts", 0L);
                this.posterView = new ImageSurfaceView(context, posterUri, rotation, zoom, offsetX, offsetY, true, false, posterKey, posterTs);
                this.posterView.setBackgroundColor(FALLBACK_DARK);
                addView(this.posterView, lp);
                topCover = this.posterView;
            } else {
                this.coverView = new View(context);
                this.coverView.setBackgroundColor(FALLBACK_DARK);
                addView(this.coverView, lp);
                topCover = this.coverView;
            }

            // 3. Fade out ONLY the lightweight static cover once >=2 real GPU frames have rendered
            this.videoView.setOnFirstFrameListener(() -> {
                if (topCover.getVisibility() != VISIBLE) return;
                topCover.animate()
                        .alpha(0.0f)
                        .setDuration(140L)
                        .setInterpolator(new DecelerateInterpolator())
                        .withEndAction(() -> topCover.setVisibility(INVISIBLE))
                        .start();
            });
        }
    }

    public void pausePlayback() {
        if (this.videoView != null) {
            this.videoView.pausePlayback();
        }
    }

    public void resumePlayback() {
        if (this.videoView != null) {
            this.videoView.resumePlayback();
        }
    }

    public void releasePlayer() {
        if (this.videoView != null) {
            this.videoView.releasePlayer();
            this.videoView = null;
        }
        if (this.imageView != null) {
            this.imageView.releaseImage();
            this.imageView = null;
        }
        if (this.posterView != null) {
            this.posterView.animate().cancel();
            this.posterView.releaseImage();
            this.posterView = null;
        }
        if (this.coverView != null) {
            this.coverView.animate().cancel();
            this.coverView = null;
        }
    }
}
