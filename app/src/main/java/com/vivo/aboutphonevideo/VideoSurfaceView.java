package com.vivo.aboutphonevideo;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.SurfaceTexture;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Looper;
import android.view.Surface;
import android.view.TextureView;

import de.robv.android.xposed.XposedBridge;

import java.io.File;

public class VideoSurfaceView extends TextureView implements TextureView.SurfaceTextureListener {
    public interface OnFirstFrameListener {
        void onFirstFrame();
    }

    private final Object playerLock = new Object();
    private MediaPlayer mediaPlayer;
    private Surface surface;
    private final boolean muted;
    private volatile boolean prepared;
    private volatile boolean started;
    private volatile int playGen = 0;
    private volatile boolean firstFrameNotified = false;
    private int renderedFrames = 0;

    private int videoHeight;
    private int videoWidth;
    private final Uri videoUri;
    private final File videoFile;
    private final float volume;

    private int rotation;
    private float zoom;
    private float offsetX;
    private float offsetY;
    private OnFirstFrameListener firstFrameListener;

    private int lastViewW = -1;
    private int lastViewH = -1;
    private int lastVidW = -1;
    private int lastVidH = -1;
    private int lastRot = -1;
    private float lastZoom = -1f;
    private float lastOx = -99f;
    private float lastOy = -99f;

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
        this.started = false;
        this.videoUri = videoUri;
        this.videoFile = videoFile;
        this.muted = muted;
        this.volume = Math.max(0.0f, Math.min(1.0f, volumePercent / 100.0f));
        this.rotation = TransformMath.normalizeRotation(rotation);
        this.zoom = TransformMath.clampZoom(zoom);
        this.offsetX = TransformMath.clampOffset(offsetX);
        this.offsetY = TransformMath.clampOffset(offsetY);
        // Keep TextureView opaque and never alpha-animated to avoid GPU/HWC composition flickers
        setOpaque(true);
        setSurfaceTextureListener(this);
    }

    public void setOnFirstFrameListener(OnFirstFrameListener listener) {
        this.firstFrameListener = listener;
        if (this.firstFrameNotified && listener != null) {
            post(listener::onFirstFrame);
        }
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
        startPlaybackAsync(st);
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
        // Wait until the GPU has genuinely received 2 decoded frames after start()
        // so the poster/cover never fades out over a black or uncropped buffer.
        if (this.prepared && this.started && !this.firstFrameNotified) {
            this.renderedFrames++;
            if (this.renderedFrames >= 2) {
                notifyFirstFrameOnce();
            }
        }
    }

    public void pausePlayback() {
        synchronized (playerLock) {
            try {
                if (this.mediaPlayer != null && this.prepared && this.mediaPlayer.isPlaying()) {
                    this.mediaPlayer.pause();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public void resumePlayback() {
        synchronized (playerLock) {
            try {
                if (this.mediaPlayer != null && this.prepared && !this.mediaPlayer.isPlaying()) {
                    this.mediaPlayer.start();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public void releasePlayer() {
        this.playGen++;
        this.prepared = false;
        this.started = false;
        this.firstFrameNotified = false;
        this.renderedFrames = 0;
        final MediaPlayer mpToRelease;
        final Surface surfToRelease;
        synchronized (playerLock) {
            mpToRelease = this.mediaPlayer;
            this.mediaPlayer = null;
            surfToRelease = this.surface;
            this.surface = null;
        }
        if (mpToRelease != null || surfToRelease != null) {
            ConfigCache.executor().execute(() -> {
                if (mpToRelease != null) {
                    try {
                        mpToRelease.stop();
                    } catch (Throwable ignored) {
                    }
                    try {
                        mpToRelease.release();
                    } catch (Throwable ignored) {
                    }
                }
                if (surfToRelease != null) {
                    try {
                        surfToRelease.release();
                    } catch (Throwable ignored) {
                    }
                }
            });
        }
    }

    private void notifyFirstFrameOnce() {
        if (this.firstFrameNotified) {
            return;
        }
        this.firstFrameNotified = true;
        final OnFirstFrameListener l = this.firstFrameListener;
        if (l != null) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                l.onFirstFrame();
            } else {
                post(l::onFirstFrame);
            }
        }
    }

    private void startPlaybackAsync(SurfaceTexture st) {
        releasePlayer();
        final int gen = ++this.playGen;
        final Surface newSurface = new Surface(st);
        final Context ctx = getContext().getApplicationContext() != null
                ? getContext().getApplicationContext()
                : getContext();

        synchronized (playerLock) {
            this.surface = newSurface;
        }

        // Run IPC openAssetFileDescriptor + MediaPlayer creation + setDataSource off the UI thread
        ConfigCache.executor().execute(() -> {
            if (gen != this.playGen) {
                try {
                    newSurface.release();
                } catch (Throwable ignored) {
                }
                return;
            }
            AssetFileDescriptor afd = null;
            MediaPlayer mp = null;
            try {
                mp = new MediaPlayer();
                mp.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build());

                if (this.videoFile != null) {
                    mp.setDataSource(this.videoFile.getAbsolutePath());
                } else if (this.videoUri != null) {
                    afd = ctx.getContentResolver().openAssetFileDescriptor(this.videoUri, "r");
                    if (afd == null) {
                        mp.release();
                        return;
                    }
                    mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                } else {
                    mp.release();
                    return;
                }

                if (gen != this.playGen) {
                    mp.release();
                    return;
                }

                mp.setSurface(newSurface);
                mp.setLooping(true);
                float vol = this.muted ? 0.0f : this.volume;
                mp.setVolume(vol, vol);

                mp.setOnVideoSizeChangedListener((player, w, h) -> {
                    if (gen != this.playGen) return;
                    this.videoWidth = w;
                    this.videoHeight = h;
                    if (Looper.myLooper() == Looper.getMainLooper()) {
                        updateCenterCropTransform(getWidth(), getHeight());
                    } else {
                        post(() -> updateCenterCropTransform(getWidth(), getHeight()));
                    }
                });

                mp.setOnPreparedListener(player -> {
                    if (gen != this.playGen) return;
                    this.prepared = true;
                    this.renderedFrames = 0;
                    this.videoWidth = player.getVideoWidth();
                    this.videoHeight = player.getVideoHeight();
                    if (Looper.myLooper() == Looper.getMainLooper()) {
                        updateCenterCropTransform(getWidth(), getHeight());
                    } else {
                        post(() -> updateCenterCropTransform(getWidth(), getHeight()));
                    }
                    try {
                        player.start();
                        this.started = true;
                    } catch (Throwable ignored) {
                    }
                    // Safety fallback only for single-frame/unusual videos
                    postDelayed(() -> {
                        if (gen == this.playGen && !this.firstFrameNotified) {
                            notifyFirstFrameOnce();
                        }
                    }, 400L);
                });

                mp.setOnErrorListener((player, what, extra) -> true);

                synchronized (playerLock) {
                    if (gen != this.playGen) {
                        mp.release();
                        return;
                    }
                    this.mediaPlayer = mp;
                }

                mp.prepareAsync();
            } catch (Throwable t) {
                try {
                    XposedBridge.log("[AboutPhoneVideo] Playback error: " + t.getMessage());
                } catch (Throwable ignored) {
                }
                if (mp != null) {
                    try {
                        mp.release();
                    } catch (Throwable ignored) {
                    }
                }
            } finally {
                if (afd != null) {
                    try {
                        afd.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
    }

    private void updateCenterCropTransform(int viewW, int viewH) {
        if (viewW <= 0 || viewH <= 0 || this.videoWidth <= 0 || this.videoHeight <= 0) {
            return;
        }
        if (viewW == lastViewW && viewH == lastViewH
                && this.videoWidth == lastVidW && this.videoHeight == lastVidH
                && this.rotation == lastRot && this.zoom == lastZoom
                && this.offsetX == lastOx && this.offsetY == lastOy) {
            return;
        }
        lastViewW = viewW;
        lastViewH = viewH;
        lastVidW = this.videoWidth;
        lastVidH = this.videoHeight;
        lastRot = this.rotation;
        lastZoom = this.zoom;
        lastOx = this.offsetX;
        lastOy = this.offsetY;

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
