package com.vivo.aboutphonevideo;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

public class MediaBridgeProvider extends ContentProvider {
    public static final String AUTHORITY = "com.vivo.aboutphonevideo.provider";
    public static final String METHOD_GET_CONFIG = "getConfig";
    public static final String KEY_LAST_HOOK_OS = "last_hook_os";
    public static final String KEY_LAST_BBK_HOOK_TS = "last_bbk_hook_ts";
    public static final String KEY_LAST_PWR_HOOK_TS = "last_pwr_hook_ts";
    public static final Uri URI_CONFIG = Uri.parse("content://com.vivo.aboutphonevideo.provider");
    public static final Uri URI_CARD_VIDEO = Uri.parse("content://com.vivo.aboutphonevideo.provider/card_video");
    public static final Uri URI_CARD_IMAGE = Uri.parse("content://com.vivo.aboutphonevideo.provider/card_image");
    public static final Uri URI_CARD_POSTER = Uri.parse("content://com.vivo.aboutphonevideo.provider/card_poster");
    public static final Uri URI_BG_VIDEO = Uri.parse("content://com.vivo.aboutphonevideo.provider/bg_video");
    public static final Uri URI_BG_IMAGE = Uri.parse("content://com.vivo.aboutphonevideo.provider/bg_image");
    public static final Uri URI_BG_POSTER = Uri.parse("content://com.vivo.aboutphonevideo.provider/bg_poster");
    public static final Uri URI_LOGO_IMAGE = Uri.parse("content://com.vivo.aboutphonevideo.provider/logo_image");
    public static final Uri URI_LOGO_BRAND_IMAGE = Uri.parse("content://com.vivo.aboutphonevideo.provider/logo_brand_image");

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        Context ctx = getContext();
        if (ctx == null || !METHOD_GET_CONFIG.equals(method)) {
            return null;
        }
        if ("os5".equals(arg) || "os6".equals(arg) || "os7".equals(arg)) {
            try {
                ConfigStore.prefs(ctx).edit().putString(KEY_LAST_HOOK_OS, arg).apply();
            } catch (Throwable ignored) {
            }
        } else if ("bbk".equals(arg)) {
            try {
                ConfigStore.prefs(ctx).edit().putLong(KEY_LAST_BBK_HOOK_TS, System.currentTimeMillis()).apply();
            } catch (Throwable ignored) {
            }
        } else if ("pwr".equals(arg)) {
            try {
                ConfigStore.prefs(ctx).edit().putLong(KEY_LAST_PWR_HOOK_TS, System.currentTimeMillis()).apply();
            } catch (Throwable ignored) {
            }
        }
        return ConfigStore.toBundle(ctx);
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File target;
        Context ctx = getContext();
        if (ctx == null) {
            throw new FileNotFoundException("No context");
        }
        String path = uri.getPath();
        if ("/card_video".equals(path)) {
            target = ConfigStore.getCardVideoFile(ctx);
        } else if ("/card_image".equals(path)) {
            target = ConfigStore.getCardImageFile(ctx);
        } else if ("/card_poster".equals(path)) {
            target = ConfigStore.getCardPosterFile(ctx);
        } else if ("/bg_video".equals(path)) {
            target = ConfigStore.getBgVideoFile(ctx);
        } else if ("/bg_image".equals(path)) {
            target = ConfigStore.getBgImageFile(ctx);
        } else if ("/bg_poster".equals(path)) {
            target = ConfigStore.getBgPosterFile(ctx);
        } else if ("/logo_image".equals(path)) {
            target = ConfigStore.getLogoImageFile(ctx);
        } else if ("/logo_brand_image".equals(path)) {
            target = ConfigStore.getLogoBrandImageFile(ctx);
        } else {
            throw new FileNotFoundException("Unknown URI: " + uri);
        }
        if (!target.exists() || target.length() == 0) {
            throw new FileNotFoundException("Media not configured: " + target.getName());
        }
        return ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        String path = uri != null ? uri.getPath() : null;
        if ("/logo_image".equals(path) || "/logo_brand_image".equals(path)) {
            return "image/png";
        }
        if ("/card_image".equals(path) || "/bg_image".equals(path)
                || "/card_poster".equals(path) || "/bg_poster".equals(path)) {
            return "image/jpeg";
        }
        return "video/mp4";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
