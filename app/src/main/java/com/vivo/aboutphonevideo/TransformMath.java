package com.vivo.aboutphonevideo;

import android.graphics.Matrix;

/**
 * Shared exact center-crop + rotation + zoom + normalized pan math
 * used identically by VideoSurfaceView (TextureView), ImageSurfaceView (ImageView),
 * and MediaEditorDialog so preview matches About Phone pixel-for-pixel.
 */
public final class TransformMath {
    private TransformMath() {}

    public static int normalizeRotation(int deg) {
        int r = deg % 360;
        if (r < 0) r += 360;
        // Snap to 0, 90, 180, 270
        return ((r + 45) / 90 * 90) % 360;
    }

    public static float clampZoom(float z) {
        return Math.max(1.0f, Math.min(4.0f, z));
    }

    public static float clampOffset(float o) {
        return Math.max(-1.0f, Math.min(1.0f, o));
    }

    public static float[] computeMaxOffsets(int viewW, int viewH, int contentW, int contentH, int rotation, float zoom) {
        if (viewW <= 0 || viewH <= 0 || contentW <= 0 || contentH <= 0) {
            return new float[]{0f, 0f};
        }
        int rot = normalizeRotation(rotation);
        float effW = (rot == 90 || rot == 270) ? contentH : contentW;
        float effH = (rot == 90 || rot == 270) ? contentW : contentH;
        float baseScale = Math.max((float) viewW / effW, (float) viewH / effH);
        float totalScale = baseScale * clampZoom(zoom);
        float renderedW = effW * totalScale;
        float renderedH = effH * totalScale;
        float maxTx = Math.max(0f, (renderedW - viewW) / 2.0f);
        float maxTy = Math.max(0f, (renderedH - viewH) / 2.0f);
        return new float[]{maxTx, maxTy};
    }

    public static Matrix buildTextureMatrix(int viewW, int viewH, int videoW, int videoH,
                                            int rotation, float zoom, float offsetX, float offsetY) {
        Matrix m = new Matrix();
        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) {
            return m;
        }
        int rot = normalizeRotation(rotation);
        float effW = (rot == 90 || rot == 270) ? videoH : videoW;
        float effH = (rot == 90 || rot == 270) ? videoW : videoH;
        float baseScale = Math.max((float) viewW / effW, (float) viewH / effH);
        float totalScale = baseScale * clampZoom(zoom);
        float maxTx = Math.max(0f, (effW * totalScale - viewW) / 2.0f);
        float maxTy = Math.max(0f, (effH * totalScale - viewH) / 2.0f);
        float tx = clampOffset(offsetX) * maxTx;
        float ty = clampOffset(offsetY) * maxTy;

        float cx = viewW / 2.0f;
        float cy = viewH / 2.0f;
        m.postTranslate(-cx, -cy);
        m.postScale((float) videoW / (float) viewW, (float) videoH / (float) viewH);
        if (rot != 0) {
            m.postRotate(rot);
        }
        m.postScale(totalScale, totalScale);
        m.postTranslate(cx + tx, cy + ty);
        return m;
    }

    public static Matrix buildImageMatrix(int viewW, int viewH, int bmpW, int bmpH,
                                          int rotation, float zoom, float offsetX, float offsetY) {
        Matrix m = new Matrix();
        if (viewW <= 0 || viewH <= 0 || bmpW <= 0 || bmpH <= 0) {
            return m;
        }
        int rot = normalizeRotation(rotation);
        float effW = (rot == 90 || rot == 270) ? bmpH : bmpW;
        float effH = (rot == 90 || rot == 270) ? bmpW : bmpH;
        float baseScale = Math.max((float) viewW / effW, (float) viewH / effH);
        float totalScale = baseScale * clampZoom(zoom);
        float maxTx = Math.max(0f, (effW * totalScale - viewW) / 2.0f);
        float maxTy = Math.max(0f, (effH * totalScale - viewH) / 2.0f);
        float tx = clampOffset(offsetX) * maxTx;
        float ty = clampOffset(offsetY) * maxTy;

        float cx = viewW / 2.0f;
        float cy = viewH / 2.0f;
        m.postTranslate(-bmpW / 2.0f, -bmpH / 2.0f);
        if (rot != 0) {
            m.postRotate(rot);
        }
        m.postScale(totalScale, totalScale);
        m.postTranslate(cx + tx, cy + ty);
        return m;
    }
}
