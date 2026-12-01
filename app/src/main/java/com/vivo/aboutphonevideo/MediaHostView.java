package com.vivo.aboutphonevideo;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * Unified media host supporting both looping VideoSurfaceView and ImageSurfaceView
 * with exact rotation, zoom, and pan transforms.
 */
public class MediaHostView extends FrameLayout {
    private VideoSurfaceView videoView;
    private ImageSurfaceView imageView;

    public MediaHostView(Context context, boolean isCard, Bundle cfg) {
        super(context);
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
            this.imageView = new ImageSurfaceView(context, uri, rotation, zoom, offsetX, offsetY);
            addView(this.imageView, lp);
        } else {
            Uri uri = isCard ? MediaBridgeProvider.URI_CARD_VIDEO : MediaBridgeProvider.URI_BG_VIDEO;
            boolean muted = cfg.getBoolean(isCard ? ConfigStore.KEY_CARD_MUTED : ConfigStore.KEY_BG_MUTED, true);
            int volume = cfg.getInt(isCard ? ConfigStore.KEY_CARD_VOLUME : ConfigStore.KEY_BG_VOLUME, isCard ? 60 : 40);
            this.videoView = new VideoSurfaceView(context, uri, muted, volume, rotation, zoom, offsetX, offsetY);
            addView(this.videoView, lp);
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
    }
}
