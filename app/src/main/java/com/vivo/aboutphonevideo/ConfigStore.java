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
    public static final String FILE_LOGO_IMAGE = "logo_image.png";
    public static final String FILE_LOGO_BRAND_IMAGE = "logo_brand_image.png";

    public static final String MEDIA_VIDEO = "video";
    public static final String MEDIA_IMAGE = "image";
    public static final String LOGO_MODE_TEXT = "text";
    public static final String LOGO_MODE_IMAGE = "image";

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

    public static final String KEY_SPECS_ENABLED = "specs_enabled";
    public static final String KEY_SPECS_CPU = "specs_cpu";
    public static final String KEY_SPECS_RAM = "specs_ram";
    public static final String KEY_SPECS_STORAGE = "specs_storage";
    public static final String KEY_SPECS_COMPRESS = "specs_compress";
    public static final String KEY_SPECS_CHIP = "specs_chip";
    public static final String KEY_SPECS_BATTERY = "specs_battery";

    public static final String KEY_LOGO_ENABLED = "logo_enabled";
    public static final String KEY_LOGO_MODE = "logo_mode";
    public static final String KEY_LOGO_TEXT = "logo_text";
    public static final String KEY_LOGO_HIDE_BRAND = "logo_hide_brand";
    public static final String KEY_LOGO_HEIGHT_DP = "logo_height_dp";
    public static final String KEY_LOGO_RGB_ENABLED = "logo_rgb_enabled";
    public static final String KEY_LOGO_RGB_STYLE = "logo_rgb_style";
    public static final String KEY_LOGO_RGB_SPEED = "logo_rgb_speed";
    public static final String KEY_LOGO_RGB_GLOW = "logo_rgb_glow";
    public static final String KEY_BRAND_RGB_ENABLED = "brand_rgb_enabled";
    public static final String KEY_BRAND_RGB_STYLE = "brand_rgb_style";
    public static final String KEY_BRAND_RGB_SPEED = "brand_rgb_speed";
    public static final String KEY_BRAND_RGB_GLOW = "brand_rgb_glow";
    public static final String KEY_TEXT_RGB_ENABLED = "text_rgb_enabled";
    public static final String KEY_TEXT_RGB_STYLE = "text_rgb_style";
    public static final String KEY_TEXT_RGB_SPEED = "text_rgb_speed";
    public static final String KEY_TEXT_RGB_GLOW = "text_rgb_glow";
    public static final String KEY_LOGO_WHITE_OUTLINE = "logo_white_outline";
    public static final String KEY_LOGO_OUTLINE_SPEED = "logo_outline_speed";
    public static final String KEY_LOGO_OUTLINE_GLOW = "logo_outline_glow";

    public static final String KEY_ACC_RGB_ENABLED = "acc_rgb_enabled";
    public static final String KEY_ACC_BG_ENABLED = "acc_bg_enabled";
    public static final String KEY_ACC_BG_STYLE = "acc_bg_style";
    public static final String KEY_ACC_BG_SPEED = "acc_bg_speed";
    public static final String KEY_ACC_BG_ALPHA = "acc_bg_alpha";

    public static final String KEY_ACC_BORDER_ENABLED = "acc_border_enabled";
    public static final String KEY_ACC_BORDER_STYLE = "acc_border_style";
    public static final String KEY_ACC_BORDER_SPEED = "acc_border_speed";
    public static final String KEY_ACC_BORDER_GLOW = "acc_border_glow";

    public static final String KEY_ACC_NAME_ENABLED = "acc_name_enabled";
    public static final String KEY_ACC_NAME_STYLE = "acc_name_style";
    public static final String KEY_ACC_NAME_SPEED = "acc_name_speed";
    public static final String KEY_ACC_NAME_GLOW = "acc_name_glow";

    public static final String KEY_BBK_BG_ENABLED = "bbk_bg_enabled";
    public static final String KEY_BBK_BG_MODE = "bbk_bg_mode"; // 0 = Solid Color, 1 = Animated RGB
    public static final String KEY_BBK_BG_COLOR = "bbk_bg_color";
    public static final String KEY_BBK_BG_RGB_STYLE = "bbk_bg_rgb_style";
    public static final String KEY_BBK_BG_RGB_SPEED = "bbk_bg_rgb_speed";
    public static final String KEY_BBK_BG_RGB_ALPHA = "bbk_bg_rgb_alpha";
    public static final String KEY_BBK_BG_CARD_ALPHA = "bbk_bg_card_alpha";
    public static final String KEY_BBK_BG_CARD_BLUR_ENABLED = "bbk_bg_card_blur_enabled";
    public static final String KEY_BBK_BG_CARD_BLUR = "bbk_bg_card_blur";

    public static final String KEY_BBK_NAME_RGB_ENABLED = "bbk_name_rgb_enabled";
    public static final String KEY_BBK_NAME_RGB_STYLE = "bbk_name_rgb_style";
    public static final String KEY_BBK_NAME_RGB_SPEED = "bbk_name_rgb_speed";
    public static final String KEY_BBK_NAME_RGB_GLOW = "bbk_name_rgb_glow";

    public static final String KEY_BBK_CARD_BORDER_ENABLED = "bbk_card_border_enabled";
    public static final String KEY_BBK_CARD_BORDER_STYLE = "bbk_card_border_style";
    public static final String KEY_BBK_CARD_BORDER_SPEED = "bbk_card_border_speed";
    public static final String KEY_BBK_CARD_BORDER_GLOW = "bbk_card_border_glow";

    public static final String KEY_BAT_HEALTH_ENABLED = "bat_health_enabled";
    public static final String KEY_BAT_HEALTH_PERCENT = "bat_health_percent";

    public static final int BBK_BG_MODE_SOLID = 0;
    public static final int BBK_BG_MODE_RGB = 1;
    public static final int DEFAULT_BBK_BG_COLOR = 0xFF131B36;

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

    public static File getLogoImageFile(Context context) {
        return new File(context.getFilesDir(), FILE_LOGO_IMAGE);
    }

    public static File getLogoBrandImageFile(Context context) {
        return new File(context.getFilesDir(), FILE_LOGO_BRAND_IMAGE);
    }

    public static boolean hasLogoImage(Context context) {
        File f = getLogoImageFile(context);
        return f.exists() && f.length() > 0;
    }

    public static boolean hasLogoBrandImage(Context context) {
        File f = getLogoBrandImageFile(context);
        return f.exists() && f.length() > 0;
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

        b.putBoolean(KEY_SPECS_ENABLED, sp.getBoolean(KEY_SPECS_ENABLED, false));
        b.putString(KEY_SPECS_CPU, sp.getString(KEY_SPECS_CPU, ""));
        b.putString(KEY_SPECS_RAM, sp.getString(KEY_SPECS_RAM, ""));
        b.putString(KEY_SPECS_STORAGE, sp.getString(KEY_SPECS_STORAGE, ""));
        b.putString(KEY_SPECS_COMPRESS, sp.getString(KEY_SPECS_COMPRESS, ""));
        b.putString(KEY_SPECS_CHIP, sp.getString(KEY_SPECS_CHIP, ""));
        b.putString(KEY_SPECS_BATTERY, sp.getString(KEY_SPECS_BATTERY, ""));

        b.putBoolean(KEY_LOGO_ENABLED, sp.getBoolean(KEY_LOGO_ENABLED, false));
        b.putString(KEY_LOGO_MODE, sp.getString(KEY_LOGO_MODE, LOGO_MODE_TEXT));
        b.putString(KEY_LOGO_TEXT, sp.getString(KEY_LOGO_TEXT, ""));
        b.putBoolean(KEY_LOGO_HIDE_BRAND, sp.getBoolean(KEY_LOGO_HIDE_BRAND, false));
        b.putInt(KEY_LOGO_HEIGHT_DP, sp.getInt(KEY_LOGO_HEIGHT_DP, 44));
        boolean legacyRgbOn = sp.getBoolean(KEY_LOGO_RGB_ENABLED, false);
        int legacyRgbStyle = sp.getInt(KEY_LOGO_RGB_STYLE, 0);
        int legacyRgbSpeed = sp.getInt(KEY_LOGO_RGB_SPEED, 5);
        int legacyRgbGlow = sp.getInt(KEY_LOGO_RGB_GLOW, 65);

        b.putBoolean(KEY_LOGO_RGB_ENABLED, legacyRgbOn);
        b.putInt(KEY_LOGO_RGB_STYLE, legacyRgbStyle);
        b.putInt(KEY_LOGO_RGB_SPEED, legacyRgbSpeed);
        b.putInt(KEY_LOGO_RGB_GLOW, legacyRgbGlow);

        b.putBoolean(KEY_BRAND_RGB_ENABLED, sp.getBoolean(KEY_BRAND_RGB_ENABLED, legacyRgbOn));
        b.putInt(KEY_BRAND_RGB_STYLE, sp.getInt(KEY_BRAND_RGB_STYLE, legacyRgbStyle));
        b.putInt(KEY_BRAND_RGB_SPEED, sp.getInt(KEY_BRAND_RGB_SPEED, legacyRgbSpeed));
        b.putInt(KEY_BRAND_RGB_GLOW, sp.getInt(KEY_BRAND_RGB_GLOW, legacyRgbGlow));

        b.putBoolean(KEY_TEXT_RGB_ENABLED, sp.getBoolean(KEY_TEXT_RGB_ENABLED, legacyRgbOn));
        b.putInt(KEY_TEXT_RGB_STYLE, sp.getInt(KEY_TEXT_RGB_STYLE, legacyRgbStyle));
        b.putInt(KEY_TEXT_RGB_SPEED, sp.getInt(KEY_TEXT_RGB_SPEED, legacyRgbSpeed));
        b.putInt(KEY_TEXT_RGB_GLOW, sp.getInt(KEY_TEXT_RGB_GLOW, legacyRgbGlow));

        b.putBoolean(KEY_LOGO_WHITE_OUTLINE, sp.getBoolean(KEY_LOGO_WHITE_OUTLINE, false));
        b.putInt(KEY_LOGO_OUTLINE_SPEED, sp.getInt(KEY_LOGO_OUTLINE_SPEED, legacyRgbSpeed));
        b.putInt(KEY_LOGO_OUTLINE_GLOW, sp.getInt(KEY_LOGO_OUTLINE_GLOW, sp.getInt(KEY_LOGO_RGB_GLOW, 70)));
        b.putBoolean("logo_has_image", hasLogoImage(context));
        b.putLong("logo_img_ts", getLogoImageFile(context).lastModified());
        b.putBoolean("logo_has_brand_image", hasLogoBrandImage(context));
        b.putLong("logo_brand_img_ts", getLogoBrandImageFile(context).lastModified());

        b.putBoolean(KEY_ACC_RGB_ENABLED, sp.getBoolean(KEY_ACC_RGB_ENABLED, false));
        b.putBoolean(KEY_ACC_BG_ENABLED, sp.getBoolean(KEY_ACC_BG_ENABLED, false));
        b.putInt(KEY_ACC_BG_STYLE, sp.getInt(KEY_ACC_BG_STYLE, 0));
        b.putInt(KEY_ACC_BG_SPEED, sp.getInt(KEY_ACC_BG_SPEED, 5));
        b.putInt(KEY_ACC_BG_ALPHA, sp.getInt(KEY_ACC_BG_ALPHA, 55));

        b.putBoolean(KEY_ACC_BORDER_ENABLED, sp.getBoolean(KEY_ACC_BORDER_ENABLED, true));
        b.putInt(KEY_ACC_BORDER_STYLE, sp.getInt(KEY_ACC_BORDER_STYLE, 0));
        b.putInt(KEY_ACC_BORDER_SPEED, sp.getInt(KEY_ACC_BORDER_SPEED, 5));
        b.putInt(KEY_ACC_BORDER_GLOW, sp.getInt(KEY_ACC_BORDER_GLOW, 80));

        b.putBoolean(KEY_ACC_NAME_ENABLED, sp.getBoolean(KEY_ACC_NAME_ENABLED, false));
        b.putInt(KEY_ACC_NAME_STYLE, sp.getInt(KEY_ACC_NAME_STYLE, 0));
        b.putInt(KEY_ACC_NAME_SPEED, sp.getInt(KEY_ACC_NAME_SPEED, 5));
        b.putInt(KEY_ACC_NAME_GLOW, sp.getInt(KEY_ACC_NAME_GLOW, 65));

        b.putBoolean(KEY_BBK_BG_ENABLED, sp.getBoolean(KEY_BBK_BG_ENABLED, false));
        b.putInt(KEY_BBK_BG_MODE, sp.getInt(KEY_BBK_BG_MODE, BBK_BG_MODE_SOLID));
        b.putInt(KEY_BBK_BG_COLOR, sp.getInt(KEY_BBK_BG_COLOR, DEFAULT_BBK_BG_COLOR));
        b.putInt(KEY_BBK_BG_RGB_STYLE, sp.getInt(KEY_BBK_BG_RGB_STYLE, 1));
        b.putInt(KEY_BBK_BG_RGB_SPEED, sp.getInt(KEY_BBK_BG_RGB_SPEED, 4));
        b.putInt(KEY_BBK_BG_RGB_ALPHA, sp.getInt(KEY_BBK_BG_RGB_ALPHA, 55));
        b.putInt(KEY_BBK_BG_CARD_ALPHA, sp.getInt(KEY_BBK_BG_CARD_ALPHA, 55));
        b.putBoolean(KEY_BBK_BG_CARD_BLUR_ENABLED, sp.getBoolean(KEY_BBK_BG_CARD_BLUR_ENABLED, true));
        b.putInt(KEY_BBK_BG_CARD_BLUR, sp.getInt(KEY_BBK_BG_CARD_BLUR, 65));

        b.putBoolean(KEY_BBK_NAME_RGB_ENABLED, sp.getBoolean(KEY_BBK_NAME_RGB_ENABLED, false));
        b.putInt(KEY_BBK_NAME_RGB_STYLE, sp.getInt(KEY_BBK_NAME_RGB_STYLE, 0));
        b.putInt(KEY_BBK_NAME_RGB_SPEED, sp.getInt(KEY_BBK_NAME_RGB_SPEED, 5));
        b.putInt(KEY_BBK_NAME_RGB_GLOW, sp.getInt(KEY_BBK_NAME_RGB_GLOW, 75));

        b.putBoolean(KEY_BBK_CARD_BORDER_ENABLED, sp.getBoolean(KEY_BBK_CARD_BORDER_ENABLED, false));
        b.putInt(KEY_BBK_CARD_BORDER_STYLE, sp.getInt(KEY_BBK_CARD_BORDER_STYLE, 0));
        b.putInt(KEY_BBK_CARD_BORDER_SPEED, sp.getInt(KEY_BBK_CARD_BORDER_SPEED, 5));
        b.putInt(KEY_BBK_CARD_BORDER_GLOW, sp.getInt(KEY_BBK_CARD_BORDER_GLOW, 80));

        b.putBoolean(KEY_BAT_HEALTH_ENABLED, sp.getBoolean(KEY_BAT_HEALTH_ENABLED, false));
        b.putInt(KEY_BAT_HEALTH_PERCENT, sp.getInt(KEY_BAT_HEALTH_PERCENT, 100));

        return b;
    }

    public static boolean hasCustomLogo(Bundle cfg) {
        if (cfg == null || !cfg.getBoolean(KEY_LOGO_ENABLED, false)) {
            return false;
        }
        if (cfg.getBoolean(KEY_LOGO_RGB_ENABLED, false)
                || cfg.getBoolean(KEY_BRAND_RGB_ENABLED, false)
                || cfg.getBoolean(KEY_TEXT_RGB_ENABLED, false)
                || cfg.getBoolean(KEY_LOGO_WHITE_OUTLINE, false)) {
            return true;
        }
        String mode = cfg.getString(KEY_LOGO_MODE, LOGO_MODE_TEXT);
        if (LOGO_MODE_IMAGE.equals(mode)) {
            return cfg.getBoolean("logo_has_image", false)
                    || cfg.getBoolean("logo_has_brand_image", false);
        }
        return !isBlank(cfg.getString(KEY_LOGO_TEXT, ""))
                || cfg.getBoolean(KEY_LOGO_HIDE_BRAND, false);
    }

    public static boolean hasAnyCustomSpec(Bundle cfg) {
        if (cfg == null || !cfg.getBoolean(KEY_SPECS_ENABLED, false)) {
            return false;
        }
        return !isBlank(cfg.getString(KEY_SPECS_CPU, ""))
                || !isBlank(cfg.getString(KEY_SPECS_RAM, ""))
                || !isBlank(cfg.getString(KEY_SPECS_STORAGE, ""))
                || !isBlank(cfg.getString(KEY_SPECS_COMPRESS, ""))
                || !isBlank(cfg.getString(KEY_SPECS_CHIP, ""))
                || !isBlank(cfg.getString(KEY_SPECS_BATTERY, ""));
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
