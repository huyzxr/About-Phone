package com.vivo.aboutphonevideo;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Spoofs Maximum Battery Capacity ("Sức khỏe pin và sạc" / "Battery health & charging")
 * inside com.iqoo.powersaving across OriginOS 5, 6 & 7 using a 3-layer obfuscation-proof engine:
 *
 * 1. Direct BatteryCapacityCalculator (t0.b) static int hook (instant, covers UI + BatteryHealthService).
 * 2. Dynamic runtime Fragment hook via unobfuscated BatteryHealthSettingsActivity (survives R8 renames).
 * 3. Sysfs reader interception for /sys/class/cms_class/ui_soh & /sys/class/fuelsummary/soh inside powersaving.
 */
public final class BatteryHealthHook {
    private static final String TAG = "[AboutPhoneVideo-BatHealth] ";
    private static final String HEALTH_ACT_CLS = "com.iqoo.powersaving.BatteryHealthSettingsActivity";
    private static final String PREF_CAP_CLS = "com.iqoo.powersaving.preference.BatteryPreferenceCapacity";
    private static final String APP_CLS = "com.iqoo.powersaving.PowerSavingApplication";

    private static volatile Context appCtx;
    private static volatile boolean cachedEnabled = false;
    private static volatile int cachedPercent = 100;
    private static volatile long lastFetchMs = 0L;

    private static final Set<String> hookedFragmentClasses = Collections.synchronizedSet(new HashSet<>());
    private static final Map<Object, String> readerPathMap = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Boolean> readerConsumedMap = Collections.synchronizedMap(new WeakHashMap<>());

    private BatteryHealthHook() {}

    public static void init(final ClassLoader cl) {
        XposedBridge.log(TAG + "Battery Health hook active (com.iqoo.powersaving)");
        hookAppLifecycle(cl);
        hookCalculatorDirect(cl);
        hookHealthActivityDynamic(cl);
        hookSysfsSohReaders();
    }

    private static void hookAppLifecycle(final ClassLoader cl) {
        try {
            XposedBridge.hookAllMethods(Application.class, "onCreate", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.thisObject instanceof Context) {
                        appCtx = ((Context) param.thisObject).getApplicationContext();
                        refreshConfigAsync(appCtx);
                    }
                }
            });
            XposedBridge.hookAllMethods(Activity.class, "onCreate", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.thisObject instanceof Activity) {
                        Context c = ((Activity) param.thisObject).getApplicationContext();
                        if (c != null) appCtx = c;
                        refreshConfigSyncIfStale(c, true);
                    }
                }
            });
            XposedBridge.hookAllMethods(Activity.class, "onResume", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.thisObject instanceof Activity) {
                        Context c = ((Activity) param.thisObject).getApplicationContext();
                        if (c != null) appCtx = c;
                        refreshConfigSyncIfStale(c, true);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Lifecycle hook warning: " + t.getMessage());
        }
    }

    private static Context resolveContext(ClassLoader cl) {
        if (appCtx != null) return appCtx;
        if (cl != null) {
            try {
                Class<?> appCls = XposedHelpers.findClassIfExists(APP_CLS, cl);
                if (appCls != null) {
                    for (Field f : appCls.getDeclaredFields()) {
                        if (Modifier.isStatic(f.getModifiers()) && Context.class.isAssignableFrom(f.getType())) {
                            f.setAccessible(true);
                            Object val = f.get(null);
                            if (val instanceof Context) {
                                appCtx = ((Context) val).getApplicationContext();
                                return appCtx;
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return appCtx;
    }

    private static void refreshConfigAsync(final Context ctx) {
        if (ctx == null) return;
        ConfigCache.getInstantAndRefreshAsync(ctx, "pwr", () -> applyBundle(ConfigCache.getCachedOnly()));
    }

    private static void refreshConfigSyncIfStale(Context ctx, boolean force) {
        if (ctx == null) return;
        long now = System.currentTimeMillis();
        if (!force && (now - lastFetchMs) < 1200L) {
            return;
        }
        lastFetchMs = now;
        try {
            Bundle b = ConfigCache.getFast(ctx, "pwr");
            applyBundle(b);
        } catch (Throwable ignored) {
        }
    }

    private static void applyBundle(Bundle cfg) {
        if (cfg == null) return;
        cachedEnabled = cfg.getBoolean(ConfigStore.KEY_BAT_HEALTH_ENABLED, false);
        int pct = cfg.getInt(ConfigStore.KEY_BAT_HEALTH_PERCENT, 100);
        cachedPercent = Math.max(1, Math.min(100, pct));
    }

    private static int getSpoofedPercentOrNeg(ClassLoader cl) {
        Context ctx = resolveContext(cl);
        if (ctx != null) {
            refreshConfigSyncIfStale(ctx, false);
        }
        return cachedEnabled ? cachedPercent : -1;
    }

    /**
     * Layer 1: Direct hook on BatteryCapacityCalculator (t0.b) — verifies static tag field
     * equals "BatteryCapacityCalculator" before hooking b() and c(int, int, int).
     */
    private static void hookCalculatorDirect(final ClassLoader cl) {
        try {
            Class<?> calcCls = XposedHelpers.findClassIfExists("t0.b", cl);
            if (calcCls == null || !hasStaticStringField(calcCls, "BatteryCapacityCalculator")) {
                return;
            }
            int hooked = 0;
            for (Method m : calcCls.getDeclaredMethods()) {
                if (!Modifier.isStatic(m.getModifiers()) || m.getReturnType() != int.class) {
                    continue;
                }
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 0
                        || (params.length == 3 && params[0] == int.class
                        && params[1] == int.class && params[2] == int.class)) {
                    XposedBridge.hookMethod(m, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            int spoof = getSpoofedPercentOrNeg(cl);
                            if (spoof > 0) {
                                param.setResult(spoof);
                            }
                        }
                    });
                    hooked++;
                }
            }
            XposedBridge.log(TAG + "Layer 1 hooked BatteryCapacityCalculator (" + hooked + " methods)");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Layer 1 warning: " + t.getMessage());
        }
    }

    private static boolean hasStaticStringField(Class<?> cls, String expectedValue) {
        for (Field f : cls.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == String.class) {
                try {
                    f.setAccessible(true);
                    Object v = f.get(null);
                    if (expectedValue.equals(v)) {
                        return true;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return false;
    }

    /**
     * Layer 2: Obfuscation-proof dynamic discovery through unobfuscated BatteryHealthSettingsActivity.
     * Inspects the attached BatteryHealth fragment superclass and hooks its (int, ref),
     * (BatteryPreferenceCapacity, int), and (Context, int) -> CharSequence methods!
     */
    private static void hookHealthActivityDynamic(final ClassLoader cl) {
        try {
            Class<?> actCls = XposedHelpers.findClassIfExists(HEALTH_ACT_CLS, cl);
            if (actCls == null) return;
            final Class<?> prefCapCls = XposedHelpers.findClassIfExists(PREF_CAP_CLS, cl);

            XC_MethodHook discoverHook = new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof Activity)) return;
                    Activity act = (Activity) param.thisObject;
                    appCtx = act.getApplicationContext();
                    refreshConfigSyncIfStale(appCtx, true);

                    Object frag = findHealthFragment(act);
                    if (frag != null) {
                        hookFragmentClassHierarchy(frag.getClass(), prefCapCls, cl);
                    }
                }
            };
            XposedBridge.hookAllMethods(actCls, "onCreate", discoverHook);
            XposedBridge.hookAllMethods(actCls, "onResume", discoverHook);
            XposedBridge.hookAllMethods(actCls, "I", discoverHook);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Layer 2 warning: " + t.getMessage());
        }
    }

    private static Object findHealthFragment(Activity act) {
        try {
            Object fm = XposedHelpers.callMethod(act, "getSupportFragmentManager");
            if (fm != null) {
                Object frags = XposedHelpers.callMethod(fm, "getFragments");
                if (frags instanceof List) {
                    for (Object f : (List<?>) frags) {
                        if (f != null && !f.getClass().getName().startsWith("androidx.")) {
                            return f;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        // Fallback: inspect superclass fields (e.g. FragmentParentActivity.o)
        Class<?> c = act.getClass();
        while (c != null && c != Activity.class && c != Object.class) {
            for (Field f : c.getDeclaredFields()) {
                try {
                    f.setAccessible(true);
                    Object val = f.get(act);
                    if (val != null && val.getClass().getName().startsWith("c1.")) {
                        return val;
                    }
                } catch (Throwable ignored) {
                }
            }
            c = c.getSuperclass();
        }
        return null;
    }

    private static void hookFragmentClassHierarchy(Class<?> fragCls, Class<?> prefCapCls, final ClassLoader cl) {
        Class<?> cur = fragCls;
        while (cur != null && !cur.getName().startsWith("androidx.") && !cur.getName().startsWith("android.") && cur != Object.class) {
            String cname = cur.getName();
            if (hookedFragmentClasses.add(cname)) {
                int count = 0;
                for (Method m : cur.getDeclaredMethods()) {
                    if (Modifier.isStatic(m.getModifiers())) continue;
                    Class<?>[] p = m.getParameterTypes();
                    Class<?> ret = m.getReturnType();

                    // Case A: private synthetic z(int capacity, c1 prefRef) -> void
                    if (ret == void.class && p.length == 2
                            && p[0] == int.class && !p[1].isPrimitive()
                            && !Context.class.isAssignableFrom(p[1])
                            && p[1] != String.class) {
                        XposedBridge.hookMethod(m, new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                int spoof = getSpoofedPercentOrNeg(cl);
                                if (spoof > 0) {
                                    param.args[0] = spoof;
                                }
                            }
                        });
                        count++;
                    }
                    // Case B: private G(BatteryPreferenceCapacity, int) -> void
                    else if (ret == void.class && p.length == 2
                            && prefCapCls != null && p[0] == prefCapCls && p[1] == int.class) {
                        XposedBridge.hookMethod(m, new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                int spoof = getSpoofedPercentOrNeg(cl);
                                if (spoof > 0) {
                                    param.args[1] = spoof;
                                }
                            }
                        });
                        count++;
                    }
                    // Case C: private y(Context, int) -> CharSequence
                    else if (ret == CharSequence.class && p.length == 2
                            && Context.class.isAssignableFrom(p[0]) && p[1] == int.class) {
                        XposedBridge.hookMethod(m, new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                int spoof = getSpoofedPercentOrNeg(cl);
                                if (spoof > 0) {
                                    param.args[1] = spoof;
                                }
                            }
                        });
                        count++;
                    }
                }
                if (count > 0) {
                    XposedBridge.log(TAG + "Layer 2 hooked " + cname + " (" + count + " methods)");
                }
            }
            cur = cur.getSuperclass();
        }
    }

    /**
     * Layer 3: Intercepts sysfs SOH reads inside com.iqoo.powersaving
     * (/sys/class/cms_class/ui_soh and /sys/class/fuelsummary/soh) — 100% immune to R8 renaming!
     */
    private static void hookSysfsSohReaders() {
        try {
            XposedHelpers.findAndHookConstructor(
                    FileReader.class,
                    String.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object arg = param.args[0];
                            if (!(arg instanceof String)) return;
                            String path = (String) arg;
                            if (path.endsWith("/ui_soh") || path.endsWith("/fuelsummary/soh")) {
                                readerPathMap.put(param.thisObject, path);
                            }
                        }
                    });

            XposedHelpers.findAndHookConstructor(
                    BufferedReader.class,
                    Reader.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object inner = param.args[0];
                            if (inner == null) return;
                            String path = readerPathMap.get(inner);
                            if (path != null) {
                                readerPathMap.put(param.thisObject, path);
                            }
                        }
                    });

            XposedHelpers.findAndHookMethod(
                    BufferedReader.class,
                    "readLine",
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            String path = readerPathMap.get(param.thisObject);
                            if (path == null) return;
                            int spoof = getSpoofedPercentOrNeg(null);
                            if (spoof <= 0) return;

                            if (Boolean.TRUE.equals(readerConsumedMap.get(param.thisObject))) {
                                param.setResult(null);
                            } else {
                                readerConsumedMap.put(param.thisObject, Boolean.TRUE);
                                param.setResult(String.valueOf(spoof));
                            }
                        }
                    });
            XposedBridge.log(TAG + "Layer 3 sysfs SOH interception armed");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Layer 3 warning: " + t.getMessage());
        }
    }
}
