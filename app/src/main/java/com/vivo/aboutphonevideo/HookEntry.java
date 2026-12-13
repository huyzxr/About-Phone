package com.vivo.aboutphonevideo;

import android.os.Build;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Unified Xposed entry router:
 * 1. Self-hook for com.vivo.aboutphonevideo -> marks module active in MainActivity.
 * 2. Auto-detects OriginOS 7 vs OriginOS 6 vs OriginOS 5 in com.android.settings with strictly isolated hooks.
 */
public class HookEntry implements IXposedHookLoadPackage {
    private static final String SELF_PKG = "com.vivo.aboutphonevideo";
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String BBK_ACCOUNT_PKG = "com.bbk.account";
    private static final String VIVO_ACCOUNT_PKG = "com.vivo.account";
    private static final String POWERSAVING_PKG = "com.iqoo.powersaving";
    private static final String OS6_OS7_FRAGMENT = "com.vivo.settings.aboutphone.deviceinfo.VivoAboutPhoneFragment";
    private static final String OS5_FRAGMENT_15 = "com.vivo.settings.deviceinfo.devicetheme.rom14.ThemeDeviceFragmentRom15";
    private static final String OS5_FRAGMENT_13 = "com.vivo.settings.deviceinfo.devicetheme.rom13.ThemeDeviceFragmentRom13";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (SELF_PKG.equals(lpparam.packageName)) {
            hookSelfStatus(lpparam.classLoader);
            return;
        }
        if (BBK_ACCOUNT_PKG.equals(lpparam.packageName) || VIVO_ACCOUNT_PKG.equals(lpparam.packageName)) {
            VivoAccountPageHook.init(lpparam.classLoader);
            return;
        }
        if (POWERSAVING_PKG.equals(lpparam.packageName)) {
            BatteryHealthHook.init(lpparam.classLoader);
            return;
        }
        if (!SETTINGS_PKG.equals(lpparam.packageName)) {
            return;
        }
        AccountCardHook.init(lpparam.classLoader);
        if (XposedHelpers.findClassIfExists(OS6_OS7_FRAGMENT, lpparam.classLoader) != null) {
            if (isOriginOs7(lpparam)) {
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
     * Strictly distinguishes OriginOS 7 (Settings 17.0 / Android 17 / targetSdk 37)
     * from OriginOS 6 (Settings 16.0 / Android 16 / targetSdk 36).
     *
     * Note: OriginOS 6 updates can share VivoAboutPhoneFragment, about_phone_origin_os_img,
     * and backported OriginUI *_rom17_0 resources, so we ONLY switch to Os7Hook on real SDK 37+.
     */
    private boolean isOriginOs7(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Object ai = lpparam.getClass().getField("appInfo").get(lpparam);
            if (ai instanceof android.content.pm.ApplicationInfo) {
                if (((android.content.pm.ApplicationInfo) ai).targetSdkVersion >= 37) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return Build.VERSION.SDK_INT >= 37;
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
