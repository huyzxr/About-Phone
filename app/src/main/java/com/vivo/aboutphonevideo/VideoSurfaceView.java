package com.vivo.aboutphonevideo;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Surface;
import android.view.TextureView;

import de.robv.android.xposed.XposedBridge;

public class VideoSurfaceView extends TextureView implements TextureView.SurfaceTextureListener {
    private MediaPlayer mediaPlayer;
    private final boolean muted;
    private boolean prepared;
    private Surface surface;
    private int videoHeight;
    private final Uri videoUri;
    private int videoWidth;
    private final float volume;

    public VideoSurfaceView(Context context, Uri videoUri, boolean muted, int volumePercent) {
        super(context);
        this.videoWidth = 0;
        this.videoHeight = 0;
        this.prepared = false;
        this.videoUri = videoUri;
        this.muted = muted;
        this.volume = Math.max(0.0f, Math.min(1.0f, volumePercent / 100.0f));
        setOpaque(false);
        setSurfaceTextureListener(this);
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
            afd = getContext().getContentResolver().openAssetFileDescriptor(this.videoUri, "r");
            if (afd == null) {
                return;
            }
            MediaPlayer mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build());
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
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
            XposedBridge.log("[AboutPhoneVideo-OS5] Playback error (" + this.videoUri + "): " + t.getMessage());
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
        float viewRatio = (float) viewW / (float) viewH;
        float videoRatio = (float) this.videoWidth / (float) this.videoHeight;
        float scaleX = 1.0f;
        float scaleY = 1.0f;
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio;
        } else {
            scaleY = viewRatio / videoRatio;
        }
        Matrix matrix = new Matrix();
        matrix.setScale(scaleX, scaleY, viewW / 2.0f, viewH / 2.0f);
        setTransform(matrix);
    }

    @Override
    protected void onDetachedFromWindow() {
        releasePlayer();
        super.onDetachedFromWindow();
    }
}
