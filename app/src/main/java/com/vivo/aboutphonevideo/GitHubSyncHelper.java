package com.vivo.aboutphonevideo;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Real-time GitHub synchronization & direct in-app APK updater:
 * 1. Fetches live author avatar for @huyzxr directly from GitHub (rate-limit-free + disk cached).
 * 2. Checks huyzxr/About-Phone latest release (GitHub REST API + rate-limit-proof HTML redirect fallback)
 *    and compares SemVer against the installed app version.
 * 3. Downloads the release APK directly inside the app with live progress, redirect handling,
 *    ZIP/APK header validation, cancellation support, and local cache reuse.
 */
public final class GitHubSyncHelper {
    public static final String GITHUB_USER = "huyzxr";
    public static final String GITHUB_REPO = "About-Phone";
    public static final String GITHUB_PROFILE_URL = "https://github.com/" + GITHUB_USER;
    public static final String GITHUB_RELEASES_URL = "https://github.com/" + GITHUB_USER + "/" + GITHUB_REPO + "/releases";

    private static final String AVATAR_URL_BASE = "https://github.com/" + GITHUB_USER + ".png?size=256";
    private static final String API_LATEST_RELEASE = "https://api.github.com/repos/" + GITHUB_USER + "/" + GITHUB_REPO + "/releases/latest";
    private static final String WEB_LATEST_RELEASE = "https://github.com/" + GITHUB_USER + "/" + GITHUB_REPO + "/releases/latest";
    private static final String WEB_EXPANDED_ASSETS = "https://github.com/" + GITHUB_USER + "/" + GITHUB_REPO + "/releases/expanded_assets/";

    private static final String CACHE_AVATAR_FILE = "github_avatar_huyzxr.jpg";
    private static final String UPDATE_DIR = "updates";
    private static final String UPDATE_APK_NAME = "AboutPhone_update.apk";
    private static final String KEY_LAST_NOTIFIED_TAG = "gh_last_notified_tag";
    private static final String KEY_LAST_CHECK_TAG = "gh_last_check_tag";
    private static final String KEY_LAST_CHECK_TS = "gh_last_check_ts";
    private static final String KEY_DOWNLOADED_TAG = "gh_downloaded_apk_tag";
    private static final long AUTO_RECHECK_INTERVAL_MS = 15L * 60L * 1000L; // 15 minutes

    private static final ExecutorService NET_POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static volatile Bitmap cachedAvatarMem;

    public interface AvatarCallback {
        void onAvatarReady(Bitmap bitmap, boolean isLiveFresh);
    }

    public interface UpdateCallback {
        void onResult(ReleaseInfo info, boolean success);
    }

    public interface DownloadCallback {
        void onProgress(long downloadedBytes, long totalBytes, int percent);
        void onCompleted(File apkFile);
        void onError(String message, boolean cancelled);
    }

    public static final class ReleaseInfo {
        public final String currentVersion;
        public final String tagName;
        public final String versionName;
        public final String title;
        public final String changelog;
        public final String releaseUrl;
        public final String apkDownloadUrl;
        public final String apkFileName;
        public final long apkSizeBytes;
        public final boolean updateAvailable;

        public ReleaseInfo(String currentVersion, String tagName, String versionName,
                           String title, String changelog, String releaseUrl,
                           String apkDownloadUrl, String apkFileName, long apkSizeBytes,
                           boolean updateAvailable) {
            this.currentVersion = currentVersion;
            this.tagName = tagName;
            this.versionName = versionName;
            this.title = title;
            this.changelog = changelog;
            this.releaseUrl = releaseUrl;
            this.apkDownloadUrl = apkDownloadUrl;
            this.apkFileName = apkFileName;
            this.apkSizeBytes = apkSizeBytes;
            this.updateAvailable = updateAvailable;
        }
    }

    private GitHubSyncHelper() {}

    public static File getUpdateApkFile(Context ctx) {
        File dir = new File(ctx.getCacheDir(), UPDATE_DIR);
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return new File(dir, UPDATE_APK_NAME);
    }

    public static File getCachedApkForTag(Context ctx, String tagName) {
        if (tagName == null || tagName.isEmpty()) return null;
        String savedTag = ConfigStore.prefs(ctx).getString(KEY_DOWNLOADED_TAG, "");
        if (!tagName.equalsIgnoreCase(savedTag)) return null;
        File f = getUpdateApkFile(ctx);
        if (isValidApkFile(f)) {
            return f;
        }
        return null;
    }

    public static String getInstalledVersionName(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            if (pi != null && pi.versionName != null && !pi.versionName.trim().isEmpty()) {
                return pi.versionName.trim();
            }
        } catch (Throwable ignored) {
        }
        return "3.8.0";
    }

    public static Bitmap getCachedAvatarSync(Context ctx) {
        if (cachedAvatarMem != null && !cachedAvatarMem.isRecycled()) {
            return cachedAvatarMem;
        }
        try {
            File f = new File(ctx.getCacheDir(), CACHE_AVATAR_FILE);
            if (f.exists() && f.length() > 0) {
                Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (bmp != null) {
                    cachedAvatarMem = bmp;
                    return bmp;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static void fetchAuthorAvatar(Context ctx, boolean forceRefresh, AvatarCallback cb) {
        final Context appCtx = ctx.getApplicationContext();
        Bitmap instant = getCachedAvatarSync(appCtx);
        if (instant != null && cb != null) {
            MAIN_HANDLER.post(() -> cb.onAvatarReady(instant, false));
        }

        NET_POOL.execute(() -> {
            Bitmap fresh = null;
            try {
                String urlStr = AVATAR_URL_BASE + "&_rt=" + (System.currentTimeMillis() / (forceRefresh ? 1000L : 60000L));
                byte[] data = httpGetBytes(urlStr, 9000, false);
                if (data != null && data.length > 64) {
                    Bitmap decoded = BitmapFactory.decodeByteArray(data, 0, data.length);
                    if (decoded != null) {
                        fresh = decoded;
                        cachedAvatarMem = decoded;
                        File out = new File(appCtx.getCacheDir(), CACHE_AVATAR_FILE);
                        try (FileOutputStream fos = new FileOutputStream(out)) {
                            fos.write(data);
                            fos.flush();
                        } catch (Throwable ignored) {
                        }
                    }
                }
            } catch (Throwable ignored) {
            }

            final Bitmap result = fresh;
            if (cb != null) {
                MAIN_HANDLER.post(() -> {
                    if (result != null) {
                        cb.onAvatarReady(result, true);
                    } else if (instant != null) {
                        cb.onAvatarReady(instant, false);
                    }
                });
            }
        });
    }

    public static boolean isUpdateCheckStale(Context ctx) {
        long last = ConfigStore.prefs(ctx).getLong(KEY_LAST_CHECK_TS, 0L);
        return (System.currentTimeMillis() - last) >= AUTO_RECHECK_INTERVAL_MS;
    }

    /**
     * Checks GitHub Releases for a newer version of About Phone.
     * Primary: GitHub REST API (full changelog + exact APK asset URL + size).
     * Fallback: github.com/huyzxr/About-Phone/releases/latest redirect + expanded_assets (immune to API rate limits!).
     */
    public static void checkForUpdate(Context ctx, UpdateCallback cb) {
        final Context appCtx = ctx.getApplicationContext();
        final String installedVer = getInstalledVersionName(appCtx);

        NET_POOL.execute(() -> {
            ReleaseInfo info = null;
            try {
                info = fetchFromRestApi(installedVer);
            } catch (Throwable ignored) {
            }
            if (info == null) {
                try {
                    info = fetchFromWebRedirect(installedVer);
                } catch (Throwable ignored) {
                }
            }

            final ReleaseInfo finalInfo = info;
            if (finalInfo != null) {
                try {
                    ConfigStore.prefs(appCtx).edit()
                            .putString(KEY_LAST_CHECK_TAG, finalInfo.tagName)
                            .putLong(KEY_LAST_CHECK_TS, System.currentTimeMillis())
                            .apply();
                } catch (Throwable ignored) {
                }
            }

            if (cb != null) {
                MAIN_HANDLER.post(() -> cb.onResult(finalInfo, finalInfo != null));
            }
        });
    }

    /**
     * Downloads the release APK directly inside the app into cache/updates/AboutPhone_update.apk,
     * following GitHub -> objects.githubusercontent.com redirects manually with live progress updates.
     */
    public static void downloadUpdateApk(
            Context ctx,
            final ReleaseInfo info,
            final AtomicBoolean cancelFlag,
            final DownloadCallback cb) {
        final Context appCtx = ctx.getApplicationContext();
        if (info == null || info.apkDownloadUrl == null || info.apkDownloadUrl.trim().isEmpty()) {
            if (cb != null) {
                MAIN_HANDLER.post(() -> cb.onError("No APK download link in GitHub release", false));
            }
            return;
        }

        NET_POOL.execute(() -> {
            File target = getUpdateApkFile(appCtx);
            File tmp = new File(target.getParentFile(), UPDATE_APK_NAME + ".tmp");
            HttpURLConnection conn = null;
            try {
                if (tmp.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                }
                conn = openFollowingRedirects(info.apkDownloadUrl, 15000, 30000, false);
                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    throw new Exception("HTTP " + code);
                }

                long total = conn.getContentLengthLong();
                if (total <= 0 && info.apkSizeBytes > 0) {
                    total = info.apkSizeBytes;
                }
                final long totalFinal = total;

                if (cb != null) {
                    MAIN_HANDLER.post(() -> cb.onProgress(0L, totalFinal, totalFinal > 0 ? 0 : -1));
                }

                long downloaded = 0L;
                long lastUiTs = 0L;
                try (InputStream in = conn.getInputStream();
                     FileOutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        if (cancelFlag != null && cancelFlag.get()) {
                            throw new CancelledException();
                        }
                        out.write(buf, 0, n);
                        downloaded += n;
                        long now = SystemClock.uptimeMillis();
                        if (cb != null && (now - lastUiTs >= 80L || (totalFinal > 0 && downloaded >= totalFinal))) {
                            lastUiTs = now;
                            final long dNow = downloaded;
                            final int pct = (totalFinal > 0)
                                    ? (int) Math.min(100L, (dNow * 100L) / totalFinal)
                                    : -1;
                            MAIN_HANDLER.post(() -> cb.onProgress(dNow, totalFinal, pct));
                        }
                    }
                    out.flush();
                }

                if (cancelFlag != null && cancelFlag.get()) {
                    throw new CancelledException();
                }
                if (!isValidApkFile(tmp)) {
                    throw new Exception("Downloaded file is not a valid APK");
                }

                if (target.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    target.delete();
                }
                if (!tmp.renameTo(target)) {
                    throw new Exception("Failed to save APK file");
                }

                ConfigStore.prefs(appCtx).edit()
                        .putString(KEY_DOWNLOADED_TAG, info.tagName)
                        .apply();

                final long finalLen = target.length();
                if (cb != null) {
                    MAIN_HANDLER.post(() -> {
                        cb.onProgress(finalLen, finalLen, 100);
                        cb.onCompleted(target);
                    });
                }
            } catch (CancelledException ce) {
                if (tmp.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                }
                if (cb != null) {
                    MAIN_HANDLER.post(() -> cb.onError("Cancelled", true));
                }
            } catch (Throwable e) {
                if (tmp.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                }
                final String msg = (e.getMessage() != null && !e.getMessage().trim().isEmpty())
                        ? e.getMessage().trim() : e.getClass().getSimpleName();
                if (cb != null) {
                    MAIN_HANDLER.post(() -> cb.onError(msg, false));
                }
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static final class CancelledException extends Exception {}

    private static boolean isValidApkFile(File f) {
        if (f == null || !f.exists() || f.length() < 16 * 1024) return false;
        byte[] head = new byte[4];
        try (FileInputStream fis = new FileInputStream(f)) {
            int read = fis.read(head);
            return read == 4 && head[0] == 'P' && head[1] == 'K' && head[2] == 0x03 && head[3] == 0x04;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean shouldAutoShowDialog(Context ctx, String tagName) {
        if (tagName == null || tagName.isEmpty()) return false;
        SharedPreferences sp = ConfigStore.prefs(ctx);
        String last = sp.getString(KEY_LAST_NOTIFIED_TAG, "");
        return !tagName.equalsIgnoreCase(last);
    }

    public static void markTagNotified(Context ctx, String tagName) {
        if (tagName == null || tagName.isEmpty()) return;
        ConfigStore.prefs(ctx).edit().putString(KEY_LAST_NOTIFIED_TAG, tagName).apply();
    }

    private static ReleaseInfo fetchFromRestApi(String installedVer) throws Exception {
        byte[] raw = httpGetBytes(API_LATEST_RELEASE, 8000, true);
        if (raw == null || raw.length == 0) return null;
        String jsonStr = new String(raw, StandardCharsets.UTF_8);
        JSONObject obj = new JSONObject(jsonStr);
        String tag = obj.optString("tag_name", "").trim();
        if (tag.isEmpty()) return null;

        String name = obj.optString("name", tag).trim();
        String body = obj.optString("body", "").trim();
        String htmlUrl = obj.optString("html_url", GITHUB_RELEASES_URL).trim();
        String apkUrl = "";
        String apkName = "";
        long apkSize = 0L;

        JSONArray assets = obj.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.optJSONObject(i);
                if (a == null) continue;
                String aName = a.optString("name", "");
                String dlUrl = a.optString("browser_download_url", "");
                if (aName.toLowerCase(Locale.US).endsWith(".apk") && !dlUrl.isEmpty()) {
                    apkUrl = dlUrl;
                    apkName = aName;
                    apkSize = a.optLong("size", 0L);
                    break;
                }
            }
        }

        String remoteVer = cleanVersion(tag);
        boolean hasUpdate = compareVersions(remoteVer, installedVer) > 0;
        return new ReleaseInfo(installedVer, tag, remoteVer, name, cleanChangelog(body),
                htmlUrl, apkUrl, apkName, apkSize, hasUpdate);
    }

    private static ReleaseInfo fetchFromWebRedirect(String installedVer) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = openFollowingRedirects(WEB_LATEST_RELEASE, 8000, 8000, false);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 400) return null;

            String finalUrl = conn.getURL().toString();
            int idx = finalUrl.indexOf("/releases/tag/");
            if (idx < 0) return null;
            String tag = finalUrl.substring(idx + "/releases/tag/".length());
            int q = tag.indexOf('?');
            if (q >= 0) tag = tag.substring(0, q);
            int hash = tag.indexOf('#');
            if (hash >= 0) tag = tag.substring(0, hash);
            tag = tag.trim();
            if (tag.isEmpty()) return null;

            String apkUrl = "";
            String apkName = "";
            try {
                byte[] assetsHtml = httpGetBytes(WEB_EXPANDED_ASSETS + tag, 7000, false);
                if (assetsHtml != null) {
                    String html = new String(assetsHtml, StandardCharsets.UTF_8);
                    Pattern pat = Pattern.compile("/" + GITHUB_USER + "/" + GITHUB_REPO + "/releases/download/[^\"'\\s<>]+\\.apk");
                    Matcher m = pat.matcher(html);
                    if (m.find()) {
                        apkUrl = "https://github.com" + m.group(0);
                        int slash = apkUrl.lastIndexOf('/');
                        apkName = slash >= 0 ? apkUrl.substring(slash + 1) : "AboutPhone_" + tag + ".apk";
                    }
                }
            } catch (Throwable ignored) {
            }

            String remoteVer = cleanVersion(tag);
            boolean hasUpdate = compareVersions(remoteVer, installedVer) > 0;
            return new ReleaseInfo(
                    installedVer,
                    tag,
                    remoteVer,
                    "About Phone " + tag,
                    "",
                    finalUrl,
                    apkUrl,
                    apkName,
                    0L,
                    hasUpdate);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static HttpURLConnection openFollowingRedirects(
            String urlStr, int connectMs, int readMs, boolean isGitHubApi) throws Exception {
        String current = urlStr;
        for (int hop = 0; hop < 6; hop++) {
            URL url = new URL(current);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setUseCaches(false);
            conn.setRequestProperty("Cache-Control", "no-cache");
            conn.setRequestProperty("User-Agent", "AboutPhone-Android-COUI17");
            if (isGitHubApi && hop == 0) {
                conn.setRequestProperty("Accept", "application/vnd.github+json");
            }
            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null || loc.trim().isEmpty()) {
                    throw new Exception("Redirect without Location");
                }
                current = new URL(url, loc).toString();
                continue;
            }
            return conn;
        }
        throw new Exception("Too many redirects");
    }

    private static byte[] httpGetBytes(String urlStr, int timeoutMs, boolean isGitHubApi) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = openFollowingRedirects(urlStr, timeoutMs, timeoutMs, isGitHubApi);
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                return null;
            }
            try (InputStream in = conn.getInputStream();
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                int total = 0;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    total += n;
                    if (total > 2 * 1024 * 1024) break;
                }
                return out.toByteArray();
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String cleanVersion(String raw) {
        if (raw == null) return "0.0.0";
        String s = raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        int dash = s.indexOf('-');
        if (dash > 0) {
            s = s.substring(0, dash);
        }
        return s.trim();
    }

    /**
     * Compares two numeric version strings (e.g. "3.9.0" vs "3.8.0").
     * Returns > 0 if remote > local, 0 if equal, < 0 if remote < local.
     */
    public static int compareVersions(String remote, String local) {
        String[] rParts = cleanVersion(remote).split("\\.");
        String[] lParts = cleanVersion(local).split("\\.");
        int maxLen = Math.max(rParts.length, lParts.length);
        for (int i = 0; i < maxLen; i++) {
            int rv = i < rParts.length ? parseLeadInt(rParts[i]) : 0;
            int lv = i < lParts.length ? parseLeadInt(lParts[i]) : 0;
            if (rv != lv) {
                return Integer.compare(rv, lv);
            }
        }
        return 0;
    }

    private static int parseLeadInt(String part) {
        if (part == null) return 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < part.length(); i++) {
            char c = part.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
            else break;
        }
        if (sb.length() == 0) return 0;
        try {
            return Integer.parseInt(sb.toString());
        } catch (Throwable e) {
            return 0;
        }
    }

    private static String cleanChangelog(String body) {
        if (body == null || body.trim().isEmpty()) return "";
        String cleaned = body
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replace("**", "")
                .replace("`", "")
                .replace("\r\n", "\n")
                .trim();
        if (cleaned.length() > 1100) {
            cleaned = cleaned.substring(0, 1100).trim() + "\n\u2026";
        }
        return cleaned;
    }
}
