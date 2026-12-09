package com.vivo.aboutphonevideo;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Unified Xposed entry router:
 * 1. Self-hook for com.vivo.aboutphonevideo -> marks module active in MainActivity.
 * 2. Auto-detects OriginOS 6 vs OriginOS 5 in com.android.settings with strictly isolated hooks.
 */
public class HookEntry implements IXposedHookLoadPackage {
    private static final String SELF_PKG = "com.vivo.aboutphonevideo";
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String OS6_FRAGMENT = "com.vivo.settings.aboutphone.deviceinfo.VivoAboutPhoneFragment";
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
        if (XposedHelpers.findClassIfExists(OS6_FRAGMENT, lpparam.classLoader) != null) {
            new Os6Hook().init(lpparam);
        } else if (XposedHelpers.findClassIfExists(OS5_FRAGMENT_15, lpparam.classLoader) != null
                || XposedHelpers.findClassIfExists(OS5_FRAGMENT_13, lpparam.classLoader) != null) {
            new Os5Hook().init(lpparam);
        } else {
            XposedBridge.log("[AboutPhoneVideo] Neither OriginOS 6 nor OriginOS 5 About Phone fragment found");
        }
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
