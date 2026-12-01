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
import java.io.FileNotFoundException;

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

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) throws FileNotFoundException {
        startPlayback(st);
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureSizeChanged(SurfaceTexture st, int width, int height) {
        updateCenterCropTransform(width, height);
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        releasePlayer();
        return true;
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureUpdated(SurfaceTexture st) {
    }

    public void pausePlayback() {
        try {
            if (this.mediaPlayer != null && this.prepared && this.mediaPlayer.isPlaying()) {
                this.mediaPlayer.pause();
            }
        } catch (Throwable th) {
        }
    }

    public void resumePlayback() {
        try {
            if (this.mediaPlayer != null && this.prepared && !this.mediaPlayer.isPlaying()) {
                this.mediaPlayer.start();
            }
        } catch (Throwable th) {
        }
    }

    public void releasePlayer() {
        this.prepared = false;
        if (this.mediaPlayer != null) {
            try {
                this.mediaPlayer.stop();
            } catch (Throwable th) {
            }
            try {
                this.mediaPlayer.release();
            } catch (Throwable th2) {
            }
            this.mediaPlayer = null;
        }
        if (this.surface != null) {
            try {
                this.surface.release();
            } catch (Throwable th3) {
            }
            this.surface = null;
        }
    }

    private void startPlayback(SurfaceTexture st) throws FileNotFoundException {
        releasePlayer();
        AssetFileDescriptor afd = null;
        try {
            try {
                afd = getContext().getContentResolver().openAssetFileDescriptor(this.videoUri, "r");
                if (afd == null) {
                    if (afd != null) {
                        try {
                            afd.close();
                            return;
                        } catch (Throwable th) {
                            return;
                        }
                    }
                    return;
                }
                MediaPlayer mp = new MediaPlayer();
                mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(1).setContentType(3).build());
                mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                this.surface = new Surface(st);
                mp.setSurface(this.surface);
                mp.setLooping(true);
                float vol = this.muted ? 0.0f : this.volume;
                mp.setVolume(vol, vol);
                mp.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() { // from class: com.vivo.aboutphonevideo.VideoSurfaceView$$ExternalSyntheticLambda0
                    @Override // android.media.MediaPlayer.OnVideoSizeChangedListener
                    public final void onVideoSizeChanged(MediaPlayer mediaPlayer, int i, int i2) {
                        this.f$0.lambda$startPlayback$0(mediaPlayer, i, i2);
                    }
                });
                mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { // from class: com.vivo.aboutphonevideo.VideoSurfaceView$$ExternalSyntheticLambda1
                    @Override // android.media.MediaPlayer.OnPreparedListener
                    public final void onPrepared(MediaPlayer mediaPlayer) {
                        this.f$0.lambda$startPlayback$1(mediaPlayer);
                    }
                });
                mp.setOnErrorListener(new MediaPlayer.OnErrorListener() { // from class: com.vivo.aboutphonevideo.VideoSurfaceView$$ExternalSyntheticLambda2
                    @Override // android.media.MediaPlayer.OnErrorListener
                    public final boolean onError(MediaPlayer mediaPlayer, int i, int i2) {
                        return VideoSurfaceView.lambda$startPlayback$2(mediaPlayer, i, i2);
                    }
                });
                mp.prepareAsync();
                this.mediaPlayer = mp;
                if (afd != null) {
                    afd.close();
                }
            } catch (Throwable t) {
                try {
                    XposedBridge.log("[AboutPhoneVideo] Playback error (" + this.videoUri + "): " + t.getMessage());
                    releasePlayer();
                    if (afd != null) {
                        afd.close();
                    }
                } catch (Throwable th2) {
                    if (afd != null) {
                        try {
                            afd.close();
                        } catch (Throwable th3) {
                        }
                    }
                    throw th2;
                }
            }
        } catch (Throwable th4) {
        }
    }

    public /* synthetic */ void lambda$startPlayback$0(MediaPlayer player, int w, int h) {
        this.videoWidth = w;
        this.videoHeight = h;
        updateCenterCropTransform(getWidth(), getHeight());
    }

    public /* synthetic */ void lambda$startPlayback$1(MediaPlayer player) {
        this.prepared = true;
        this.videoWidth = player.getVideoWidth();
        this.videoHeight = player.getVideoHeight();
        updateCenterCropTransform(getWidth(), getHeight());
        try {
            player.start();
        } catch (Throwable th) {
        }
    }

    static /* synthetic */ boolean lambda$startPlayback$2(MediaPlayer player, int what, int extra) {
        return true;
    }

    private void updateCenterCropTransform(int viewW, int viewH) {
        if (viewW <= 0 || viewH <= 0 || this.videoWidth <= 0 || this.videoHeight <= 0) {
            return;
        }
        float viewRatio = viewW / viewH;
        float videoRatio = this.videoWidth / this.videoHeight;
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

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        releasePlayer();
        super.onDetachedFromWindow();
    }
}
