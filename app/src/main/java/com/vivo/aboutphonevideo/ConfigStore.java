package com.vivo.aboutphonevideo;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import java.io.File;

public final class ConfigStore {
    public static final String PREFS_NAME = "about_phone_video_prefs";

    public static final String FILE_CARD_VIDEO = "card_video.mp4";
    public static final String FILE_CARD_IMAGE = "card_image.jpg";
    public static final String FILE_CARD_POSTER = "card_poster.jpg";
    public static final String FILE_BG_VIDEO = "bg_video.mp4";
    public static final String FILE_BG_IMAGE = "bg_image.jpg";
    public static final String FILE_BG_POSTER = "bg_poster.jpg";

    public static final String MEDIA_VIDEO = "video";
    public static final String MEDIA_IMAGE = "image";

    public static final String KEY_CARD_ENABLED = "card_enabled";
    public static final String KEY_CARD_MUTED = "card_muted";
    public static final String KEY_CARD_VOLUME = "card_volume";
    public static final String KEY_CARD_CORNER_DP = "card_corner_dp";
    public static final String KEY_CARD_MEDIA_TYPE = "card_media_type";
    public static final String KEY_CARD_ROTATION = "card_rotation";
    public static final String KEY_CARD_ZOOM = "card_zoom";
    public static final String KEY_CARD_OFFSET_X = "card_offset_x";
    public static final String KEY_CARD_OFFSET_Y = "card_offset_y";

    public static final String KEY_BG_ENABLED = "bg_enabled";
    public static final String KEY_BG_MUTED = "bg_muted";
    public static final String KEY_BG_VOLUME = "bg_volume";
    public static final String KEY_BG_DIM_ALPHA = "bg_dim_alpha";
    public static final String KEY_BG_CARD_ALPHA = "bg_card_alpha";
    public static final String KEY_BG_MEDIA_TYPE = "bg_media_type";
    public static final String KEY_BG_ROTATION = "bg_rotation";
    public static final String KEY_BG_ZOOM = "bg_zoom";
    public static final String KEY_BG_OFFSET_X = "bg_offset_x";
    public static final String KEY_BG_OFFSET_Y = "bg_offset_y";

    private ConfigStore() {}

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static File getCardVideoFile(Context context) {
        return new File(context.getFilesDir(), FILE_CARD_VIDEO);
    }

    public static File getCardImageFile(Context context) {
        return new File(context.getFilesDir(), FILE_CARD_IMAGE);
    }

    public static File getCardPosterFile(Context context) {
        return new File(context.getFilesDir(), FILE_CARD_POSTER);
    }

    public static File getBgVideoFile(Context context) {
        return new File(context.getFilesDir(), FILE_BG_VIDEO);
    }

    public static File getBgImageFile(Context context) {
        return new File(context.getFilesDir(), FILE_BG_IMAGE);
    }

    public static File getBgPosterFile(Context context) {
        return new File(context.getFilesDir(), FILE_BG_POSTER);
    }

    public static String getMediaType(Context context, boolean isCard) {
        SharedPreferences sp = prefs(context);
        String key = isCard ? KEY_CARD_MEDIA_TYPE : KEY_BG_MEDIA_TYPE;
        String stored = sp.getString(key, null);
        if (MEDIA_IMAGE.equals(stored) || MEDIA_VIDEO.equals(stored)) {
            return stored;
        }
        File img = isCard ? getCardImageFile(context) : getBgImageFile(context);
        if (img.exists() && img.length() > 0) {
            return MEDIA_IMAGE;
        }
        return MEDIA_VIDEO;
    }

    public static File getActiveMediaFile(Context context, boolean isCard) {
        String type = getMediaType(context, isCard);
        if (MEDIA_IMAGE.equals(type)) {
            return isCard ? getCardImageFile(context) : getBgImageFile(context);
        }
        return isCard ? getCardVideoFile(context) : getBgVideoFile(context);
    }

    public static boolean hasCardMedia(Context context) {
        File f = getActiveMediaFile(context, true);
        return f.exists() && f.length() > 0;
    }

    public static boolean hasBgMedia(Context context) {
        File f = getActiveMediaFile(context, false);
        return f.exists() && f.length() > 0;
    }

    public static boolean hasCardPoster(Context context) {
        File f = getCardPosterFile(context);
        return f.exists() && f.length() > 0;
    }

    public static boolean hasBgPoster(Context context) {
        File f = getBgPosterFile(context);
        return f.exists() && f.length() > 0;
    }

    public static boolean hasCardVideo(Context context) {
        File f = getCardVideoFile(context);
        return f.exists() && f.length() > 0;
    }

    public static boolean hasBgVideo(Context context) {
        File f = getBgVideoFile(context);
        return f.exists() && f.length() > 0;
    }

    public static void resetTransform(SharedPreferences sp, boolean isCard) {
        sp.edit()
                .putInt(isCard ? KEY_CARD_ROTATION : KEY_BG_ROTATION, 0)
                .putFloat(isCard ? KEY_CARD_ZOOM : KEY_BG_ZOOM, 1.0f)
                .putFloat(isCard ? KEY_CARD_OFFSET_X : KEY_BG_OFFSET_X, 0.0f)
                .putFloat(isCard ? KEY_CARD_OFFSET_Y : KEY_BG_OFFSET_Y, 0.0f)
                .apply();
    }

    public static Bundle toBundle(Context context) {
        SharedPreferences sp = prefs(context);
        Bundle b = new Bundle();

        String cardType = getMediaType(context, true);
        boolean cardHas = hasCardMedia(context);
        b.putBoolean(KEY_CARD_ENABLED, sp.getBoolean(KEY_CARD_ENABLED, true));
        b.putBoolean("card_has_video", cardHas);
        b.putBoolean("card_has_media", cardHas);
        b.putBoolean("card_has_poster", hasCardPoster(context));
        b.putLong("card_poster_ts", getCardPosterFile(context).lastModified());
        b.putLong("card_img_ts", getCardImageFile(context).lastModified());
        b.putString(KEY_CARD_MEDIA_TYPE, cardType);
        b.putBoolean(KEY_CARD_MUTED, sp.getBoolean(KEY_CARD_MUTED, true));
        b.putInt(KEY_CARD_VOLUME, sp.getInt(KEY_CARD_VOLUME, 60));
        b.putInt(KEY_CARD_CORNER_DP, sp.getInt(KEY_CARD_CORNER_DP, 18));
        b.putInt(KEY_CARD_ROTATION, sp.getInt(KEY_CARD_ROTATION, 0));
        b.putFloat(KEY_CARD_ZOOM, sp.getFloat(KEY_CARD_ZOOM, 1.0f));
        b.putFloat(KEY_CARD_OFFSET_X, sp.getFloat(KEY_CARD_OFFSET_X, 0.0f));
        b.putFloat(KEY_CARD_OFFSET_Y, sp.getFloat(KEY_CARD_OFFSET_Y, 0.0f));

        String bgType = getMediaType(context, false);
        boolean bgHas = hasBgMedia(context);
        b.putBoolean(KEY_BG_ENABLED, sp.getBoolean(KEY_BG_ENABLED, true));
        b.putBoolean("bg_has_video", bgHas);
        b.putBoolean("bg_has_media", bgHas);
        b.putBoolean("bg_has_poster", hasBgPoster(context));
        b.putLong("bg_poster_ts", getBgPosterFile(context).lastModified());
        b.putLong("bg_img_ts", getBgImageFile(context).lastModified());
        b.putString(KEY_BG_MEDIA_TYPE, bgType);
        b.putBoolean(KEY_BG_MUTED, sp.getBoolean(KEY_BG_MUTED, true));
        b.putInt(KEY_BG_VOLUME, sp.getInt(KEY_BG_VOLUME, 40));
        b.putInt(KEY_BG_DIM_ALPHA, sp.getInt(KEY_BG_DIM_ALPHA, 35));
        b.putInt(KEY_BG_CARD_ALPHA, sp.getInt(KEY_BG_CARD_ALPHA, 75));
        b.putInt(KEY_BG_ROTATION, sp.getInt(KEY_BG_ROTATION, 0));
        b.putFloat(KEY_BG_ZOOM, sp.getFloat(KEY_BG_ZOOM, 1.0f));
        b.putFloat(KEY_BG_OFFSET_X, sp.getFloat(KEY_BG_OFFSET_X, 0.0f));
        b.putFloat(KEY_BG_OFFSET_Y, sp.getFloat(KEY_BG_OFFSET_Y, 0.0f));

        return b;
    }
}
