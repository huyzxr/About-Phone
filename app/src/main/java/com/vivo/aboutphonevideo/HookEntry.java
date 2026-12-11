package com.vivo.aboutphonevideo;

import android.os.Build;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.lang.reflect.Method;

/**
 * Unified Xposed entry router:
 * 1. Self-hook for com.vivo.aboutphonevideo -> marks module active in MainActivity.
 * 2. Auto-detects OriginOS 7 vs OriginOS 6 vs OriginOS 5 in com.android.settings with strictly isolated hooks.
 */
public class HookEntry implements IXposedHookLoadPackage {
    private static final String SELF_PKG = "com.vivo.aboutphonevideo";
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String OS6_OS7_FRAGMENT = "com.vivo.settings.aboutphone.deviceinfo.VivoAboutPhoneFragment";
    private static final String OS5_FRAGMENT_15 = "com.vivo.settings.deviceinfo.devicetheme.rom14.ThemeDeviceFragmentRom15";
    private static final String OS5_FRAGMENT_13 = "com.vivo.settings.deviceinfo.devicetheme.rom13.ThemeDeviceFragmentRom13";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (SELF_PKG.equals(lpparam.packageName)) {
            hookSelfStatus(lpparam.classLoader);
            return;
        }
        if (!SETTINGS_PKG.equals(lpparam.packageName)) {
            return;
        }
        AccountCardHook.init(lpparam.classLoader);
        if (XposedHelpers.findClassIfExists(OS6_OS7_FRAGMENT, lpparam.classLoader) != null) {
            if (isOriginOs7(lpparam.classLoader)) {
                new Os7Hook().init(lpparam);
            } else {
                new Os6Hook().init(lpparam);
            }
        } else if (XposedHelpers.findClassIfExists(OS5_FRAGMENT_15, lpparam.classLoader) != null
                || XposedHelpers.findClassIfExists(OS5_FRAGMENT_13, lpparam.classLoader) != null) {
            new Os5Hook().init(lpparam);
        } else {
            XposedBridge.log("[AboutPhoneVideo] Neither OriginOS 7, 6 nor 5 About Phone fragment found");
        }
    }

    /**
     * Distinguishes OriginOS 7 (Settings 17.0 / ROM 17.0) from OriginOS 6 (Settings 16.0 / ROM 16.0)
     * before any Context exists, using verified OS7-only R$drawable / R$id symbols + ROM version fallback.
     */
    private boolean isOriginOs7(ClassLoader classLoader) {
        String[] rDrawableClasses = {
                "com.vivo.settings.R$drawable",
                "com.android.settings.R$drawable"
        };
        for (String clsName : rDrawableClasses) {
            Class<?> cls = XposedHelpers.findClassIfExists(clsName, classLoader);
            if (cls != null) {
                if (hasField(cls, "about_phone_origin_os_img")
                        || hasField(cls, "about_phone_origin_os_img_bg")) {
                    return true;
                }
            }
        }
        String[] rIdClasses = {
                "com.vivo.settings.R$id",
                "com.android.settings.R$id"
        };
        for (String clsName : rIdClasses) {
            Class<?> cls = XposedHelpers.findClassIfExists(clsName, classLoader);
            if (cls != null && hasField(cls, "origin_logo_image_bg")) {
                return true;
            }
        }
        if (Build.VERSION.SDK_INT >= 37) {
            return true;
        }
        return parseRomVersionMajor() >= 17;
    }

    private boolean hasField(Class<?> cls, String fieldName) {
        try {
            cls.getField(fieldName);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private int parseRomVersionMajor() {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method get = sp.getMethod("get", String.class, String.class);
            String[] keys = {"ro.vivo.os.version", "ro.vivo.rom.version", "ro.vivo.os.build.display.id"};
            for (String key : keys) {
                Object val = get.invoke(null, key, "");
                if (val instanceof String) {
                    String s = ((String) val).trim();
                    int dot = s.indexOf('.');
                    String head = (dot > 0) ? s.substring(0, dot) : s;
                    String digits = head.replaceAll("[^0-9]", "");
                    if (!digits.isEmpty()) {
                        int num = Integer.parseInt(digits);
                        if (num >= 10 && num <= 30) {
                            return num;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private void hookSelfStatus(ClassLoader classLoader) {
        try {
            Class<?> mainCls = XposedHelpers.findClassIfExists("com.vivo.aboutphonevideo.MainActivity", classLoader);
            if (mainCls != null) {
                XposedBridge.hookAllMethods(mainCls, "isModuleActive", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.setResult(Boolean.TRUE);
                    }
                });
            }
        } catch (Throwable t) {
            XposedBridge.log("[AboutPhoneVideo] Self-hook warning: " + t.getMessage());
        }
    }
}
