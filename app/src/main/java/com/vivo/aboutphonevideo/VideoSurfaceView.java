package com.vivo.aboutphonevideo;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.SurfaceTexture;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Surface;
import android.view.TextureView;

import de.robv.android.xposed.XposedBridge;

import java.io.File;

public class VideoSurfaceView extends TextureView implements TextureView.SurfaceTextureListener {
    private MediaPlayer mediaPlayer;
    private final boolean muted;
    private boolean prepared;
    private Surface surface;
    private int videoHeight;
    private int videoWidth;
    private final Uri videoUri;
    private final File videoFile;
    private final float volume;

    private int rotation;
    private float zoom;
    private float offsetX;
    private float offsetY;

    public VideoSurfaceView(Context context, Uri videoUri, boolean muted, int volumePercent) {
        this(context, videoUri, null, muted, volumePercent, 0, 1.0f, 0.0f, 0.0f);
    }

    public VideoSurfaceView(Context context, Uri videoUri, boolean muted, int volumePercent,
                            int rotation, float zoom, float offsetX, float offsetY) {
        this(context, videoUri, null, muted, volumePercent, rotation, zoom, offsetX, offsetY);
    }

    public VideoSurfaceView(Context context, File videoFile, boolean muted, int volumePercent,
                            int rotation, float zoom, float offsetX, float offsetY) {
        this(context, null, videoFile, muted, volumePercent, rotation, zoom, offsetX, offsetY);
    }

    private VideoSurfaceView(Context context, Uri videoUri, File videoFile, boolean muted, int volumePercent,
                             int rotation, float zoom, float offsetX, float offsetY) {
        super(context);
        this.videoWidth = 0;
        this.videoHeight = 0;
        this.prepared = false;
        this.videoUri = videoUri;
        this.videoFile = videoFile;
        this.muted = muted;
        this.volume = Math.max(0.0f, Math.min(1.0f, volumePercent / 100.0f));
        this.rotation = TransformMath.normalizeRotation(rotation);
        this.zoom = TransformMath.clampZoom(zoom);
        this.offsetX = TransformMath.clampOffset(offsetX);
        this.offsetY = TransformMath.clampOffset(offsetY);
        setOpaque(false);
        setSurfaceTextureListener(this);
    }

    public void setTransformParams(int rotation, float zoom, float offsetX, float offsetY) {
        this.rotation = TransformMath.normalizeRotation(rotation);
        this.zoom = TransformMath.clampZoom(zoom);
        this.offsetX = TransformMath.clampOffset(offsetX);
        this.offsetY = TransformMath.clampOffset(offsetY);
        updateCenterCropTransform(getWidth(), getHeight());
    }

    public int getContentWidth() {
        return this.videoWidth;
    }

    public int getContentHeight() {
        return this.videoHeight;
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) {
        startPlayback(st);
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture st, int width, int height) {
        updateCenterCropTransform(width, height);
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        releasePlayer();
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture st) {
    }

    public void pausePlayback() {
        try {
            if (this.mediaPlayer != null && this.prepared && this.mediaPlayer.isPlaying()) {
                this.mediaPlayer.pause();
            }
        } catch (Throwable ignored) {
        }
    }

    public void resumePlayback() {
        try {
            if (this.mediaPlayer != null && this.prepared && !this.mediaPlayer.isPlaying()) {
                this.mediaPlayer.start();
            }
        } catch (Throwable ignored) {
        }
    }

    public void releasePlayer() {
        this.prepared = false;
        if (this.mediaPlayer != null) {
            try {
                this.mediaPlayer.stop();
            } catch (Throwable ignored) {
            }
            try {
                this.mediaPlayer.release();
            } catch (Throwable ignored) {
            }
            this.mediaPlayer = null;
        }
        if (this.surface != null) {
            try {
                this.surface.release();
            } catch (Throwable ignored) {
            }
            this.surface = null;
        }
    }

    private void startPlayback(SurfaceTexture st) {
        releasePlayer();
        AssetFileDescriptor afd = null;
        try {
            MediaPlayer mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build());
            if (this.videoFile != null) {
                mp.setDataSource(this.videoFile.getAbsolutePath());
            } else if (this.videoUri != null) {
                afd = getContext().getContentResolver().openAssetFileDescriptor(this.videoUri, "r");
                if (afd == null) {
                    mp.release();
                    return;
                }
                mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            } else {
                mp.release();
                return;
            }
            this.surface = new Surface(st);
            mp.setSurface(this.surface);
            mp.setLooping(true);
            float vol = this.muted ? 0.0f : this.volume;
            mp.setVolume(vol, vol);
            mp.setOnVideoSizeChangedListener((player, w, h) -> {
                this.videoWidth = w;
                this.videoHeight = h;
                updateCenterCropTransform(getWidth(), getHeight());
            });
            mp.setOnPreparedListener(player -> {
                this.prepared = true;
                this.videoWidth = player.getVideoWidth();
                this.videoHeight = player.getVideoHeight();
                updateCenterCropTransform(getWidth(), getHeight());
                try {
                    player.start();
                } catch (Throwable ignored) {
                }
            });
            mp.setOnErrorListener((player, what, extra) -> true);
            mp.prepareAsync();
            this.mediaPlayer = mp;
        } catch (Throwable t) {
            try {
                XposedBridge.log("[AboutPhoneVideo] Playback error: " + t.getMessage());
            } catch (Throwable ignored) {
            }
            releasePlayer();
        } finally {
            if (afd != null) {
                try {
                    afd.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private void updateCenterCropTransform(int viewW, int viewH) {
        if (viewW <= 0 || viewH <= 0 || this.videoWidth <= 0 || this.videoHeight <= 0) {
            return;
        }
        setTransform(TransformMath.buildTextureMatrix(
                viewW, viewH, this.videoWidth, this.videoHeight,
                this.rotation, this.zoom, this.offsetX, this.offsetY));
    }

    @Override
    protected void onDetachedFromWindow() {
        releasePlayer();
        super.onDetachedFromWindow();
    }
}
