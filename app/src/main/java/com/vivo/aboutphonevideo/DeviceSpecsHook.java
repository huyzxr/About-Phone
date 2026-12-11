package com.vivo.aboutphonevideo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Custom Phone Specifications override engine for both OriginOS 5 and OriginOS 6.
 *
 * 4-layer strategy:
 * 1. Exact & heuristic Vivo resource ID matching (only counts as resolved when a VISIBLE view is matched).
 * 2. Multilingual label-anchored sibling TextView resolver (skips GONE/INVISIBLE views, supports VI/EN/ZH).
 * 3. Visible content-pattern fallback (catches CPU & Battery TextViews even in nested/custom OS6 layouts).
 * 4. Lightweight TextView.setText() lock hook so async background loaders never overwrite custom values.
 */
public final class DeviceSpecsHook {
    // Valid app-keyed View tags (top byte 0x5A >= 2)
    private static final int TAG_SPEC_OVERRIDE = 0x5A705301;
    private static final int TAG_HIDE_DRAWABLE = 0x5A705302;
    private static final String TAG_CUSTOM_LOGO_VIEW = "apv_custom_logo_view";

    private static final String SPEC_CPU = "cpu";
    private static final String SPEC_RAM = "ram";
    private static final String SPEC_STORAGE = "storage";
    private static final String SPEC_COMPRESS = "compress";
    private static final String SPEC_CHIP = "chip";
    private static final String SPEC_BATTERY = "battery";

    private static volatile boolean textHookInstalled = false;

    private static final Pattern BATTERY_VALUE_PATTERN =
            Pattern.compile("(?i).*\\b\\d{3,5}\\s*mah\\b.*");

    private static final Set<String> LABELS_CPU = new HashSet<>(Arrays.asList(
            "bộ xử lý", "vi xử lý", "processor", "cpu", "处理器", "處理器"
    ));
    private static final Set<String> LABELS_RAM = new HashSet<>(Arrays.asList(
            "ram", "running ram", "bộ nhớ ram", "ram chạy", "运行内存", "運行記憶體", "運行內存"
    ));
    private static final Set<String> LABELS_STORAGE = new HashSet<>(Arrays.asList(
            "bộ nhớ điện thoại", "bộ nhớ trong", "phone storage", "storage", "rom",
            "手机存储", "手機儲存空間", "手機存儲", "机身存储", "機身存儲"
    ));
    private static final Set<String> LABELS_COMPRESS = new HashSet<>(Arrays.asList(
            "nén lưu trữ", "nén bộ nhớ", "storage compression", "storage compress",
            "ram & storage compression", "存储压缩", "儲存空間壓縮", "存儲壓縮", "内存融合"
    ));
    private static final Set<String> LABELS_CHIP = new HashSet<>(Arrays.asList(
            "chip", "chips", "chip xử lý", "chip hiển thị", "display chip", "imaging chip",
            "self-developed chip", "芯片", "晶片", "自研芯片", "独立显示芯片", "獨立顯示晶片"
    ));
    private static final Set<String> LABELS_BATTERY = new HashSet<>(Arrays.asList(
            "dung lượng pin", "battery capacity", "battery", "pin", "电池容量", "電池容量"
    ));

    private DeviceSpecsHook() {}

    public static void initTextHook() {
        if (textHookInstalled) {
            return;
        }
        synchronized (DeviceSpecsHook.class) {
            if (textHookInstalled) {
                return;
            }
            textHookInstalled = true;
            try {
                XposedHelpers.findAndHookMethod(
                        TextView.class,
                        "setText",
                        CharSequence.class,
                        TextView.BufferType.class,
                        new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                TextView tv = (TextView) param.thisObject;
                                Object override = tv.getTag(TAG_SPEC_OVERRIDE);
                                if (override instanceof String) {
                                    String target = (String) override;
                                    CharSequence incoming = (CharSequence) param.args[0];
                                    if (incoming == null || !target.equals(incoming.toString())) {
                                        param.args[0] = target;
                                    }
                                }
                            }
                        });
                XC_MethodHook hideDrawableHook = new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        TextView tv = (TextView) param.thisObject;
                        if (Boolean.TRUE.equals(tv.getTag(TAG_HIDE_DRAWABLE))) {
                            param.args[0] = null;
                            param.args[1] = null;
                            param.args[2] = null;
                            param.args[3] = null;
                        }
                    }
                };
                XposedHelpers.findAndHookMethod(
                        TextView.class,
                        "setCompoundDrawables",
                        Drawable.class, Drawable.class, Drawable.class, Drawable.class,
                        hideDrawableHook);
                XposedHelpers.findAndHookMethod(
                        TextView.class,
                        "setCompoundDrawablesRelative",
                        Drawable.class, Drawable.class, Drawable.class, Drawable.class,
                        hideDrawableHook);
            } catch (Throwable t) {
                XposedBridge.log("[AboutPhoneVideo] TextView hook warning: " + t.getMessage());
            }
        }
    }

    /**
     * Applies enabled custom phone specs to all matching views under {@code root}.
     * Returns true only when every requested non-empty spec has been matched on a VISIBLE view.
     */
    public static boolean applySpecs(View root, Bundle cfg) {
        if (root == null || cfg == null) {
            return false;
        }
        if (!ConfigStore.hasAnyCustomSpec(cfg)) {
            return true;
        }

        Map<String, String> desired = new HashMap<>();
        putIfNonEmpty(desired, SPEC_CPU, cfg.getString(ConfigStore.KEY_SPECS_CPU, ""));
        putIfNonEmpty(desired, SPEC_RAM, cfg.getString(ConfigStore.KEY_SPECS_RAM, ""));
        putIfNonEmpty(desired, SPEC_STORAGE, cfg.getString(ConfigStore.KEY_SPECS_STORAGE, ""));
        putIfNonEmpty(desired, SPEC_COMPRESS, cfg.getString(ConfigStore.KEY_SPECS_COMPRESS, ""));
        putIfNonEmpty(desired, SPEC_CHIP, cfg.getString(ConfigStore.KEY_SPECS_CHIP, ""));
        putIfNonEmpty(desired, SPEC_BATTERY, cfg.getString(ConfigStore.KEY_SPECS_BATTERY, ""));

        if (desired.isEmpty()) {
            return true;
        }

        List<TextView> allTextViews = new ArrayList<>();
        collectTextViews(root, allTextViews);
        if (allTextViews.isEmpty()) {
            return false;
        }

        Set<String> visibleMatchedSpecs = new HashSet<>();
        Set<TextView> assignedViews = new HashSet<>();

        // Layer 0: Exact OriginOS 6 / OriginOS 7 VivoDeviceInfoLayout container ID match
        // Each hardware spec row is a VivoDeviceInfoLayout (e.g. R.id.device_info_cpu) whose value TextView is R.id.summary.
        applyVivoDeviceInfoContainers(root, desired, visibleMatchedSpecs, assignedViews);

        // Layer 1: Exact & heuristic resource ID match
        for (TextView tv : allTextViews) {
            if (assignedViews.contains(tv)) {
                continue;
            }
            String idName = getIdNameLower(tv);
            if (idName == null) {
                continue;
            }
            String spec = matchSpecById(idName);
            if (spec != null && desired.containsKey(spec) && !visibleMatchedSpecs.contains(spec)) {
                ensureRowVisibleIfNeeded(root, spec);
                applyOverride(tv, desired.get(spec), spec, "id:" + idName);
                assignedViews.add(tv);
                // Only count as resolved if this view is actually visible on screen!
                // Prevents a hidden/GONE legacy TextView from blocking Layer 2 & 3 on OriginOS 6/7.
                if (isEffectivelyVisible(tv)) {
                    visibleMatchedSpecs.add(spec);
                }
            }
        }

        // Build label map for Layer 2 and Layer 3
        Map<TextView, String> labelMap = new HashMap<>();
        for (TextView tv : allTextViews) {
            if (!isEffectivelyVisible(tv)) {
                continue;
            }
            CharSequence cs = tv.getText();
            if (cs == null) continue;
            String norm = normalizeLabel(cs.toString());
            if (norm.isEmpty()) continue;
            String spec = matchSpecByLabel(norm);
            if (spec != null) {
                labelMap.put(tv, spec);
            }
        }
        Set<TextView> allLabels = labelMap.keySet();

        // Layer 2: Multilingual Label-Anchored Sibling Resolver (visible views only!)
        if (visibleMatchedSpecs.size() < desired.size()) {
            for (Map.Entry<TextView, String> entry : labelMap.entrySet()) {
                TextView labelTv = entry.getKey();
                String spec = entry.getValue();
                if (!desired.containsKey(spec) || visibleMatchedSpecs.contains(spec)) {
                    continue;
                }
                TextView valueTv = findValueSibling(labelTv, allLabels, assignedViews);
                if (valueTv != null) {
                    applyOverride(valueTv, desired.get(spec), spec, "label:" + labelTv.getText());
                    visibleMatchedSpecs.add(spec);
                    assignedViews.add(valueTv);
                }
            }
        }

        // Layer 3: Visible Content-Pattern Fallback (catches CPU & Battery even in complex nested OS6 containers)
        if (visibleMatchedSpecs.size() < desired.size()) {
            for (TextView tv : allTextViews) {
                if (!isEffectivelyVisible(tv) || allLabels.contains(tv) || assignedViews.contains(tv)) {
                    continue;
                }
                CharSequence cs = tv.getText();
                if (cs == null) continue;
                String text = cs.toString().trim();
                if (text.isEmpty()) continue;

                if (desired.containsKey(SPEC_BATTERY) && !visibleMatchedSpecs.contains(SPEC_BATTERY)) {
                    if (looksLikeBatteryValue(text)) {
                        applyOverride(tv, desired.get(SPEC_BATTERY), SPEC_BATTERY, "pattern:battery");
                        visibleMatchedSpecs.add(SPEC_BATTERY);
                        assignedViews.add(tv);
                        continue;
                    }
                }
                if (desired.containsKey(SPEC_CPU) && !visibleMatchedSpecs.contains(SPEC_CPU)) {
                    if (looksLikeCpuValue(text)) {
                        applyOverride(tv, desired.get(SPEC_CPU), SPEC_CPU, "pattern:cpu");
                        visibleMatchedSpecs.add(SPEC_CPU);
                        assignedViews.add(tv);
                        continue;
                    }
                }
            }
        }

        // Layer 4: Broadest spatial fallback around matched labels (searches across entire fragment tree)
        if (visibleMatchedSpecs.size() < desired.size()) {
            for (Map.Entry<TextView, String> entry : labelMap.entrySet()) {
                TextView labelTv = entry.getKey();
                String spec = entry.getValue();
                if (!desired.containsKey(spec) || visibleMatchedSpecs.contains(spec)) {
                    continue;
                }
                TextView nearest = findNearestVisibleTextInBand(labelTv, allTextViews, allLabels, assignedViews);
                if (nearest != null) {
                    applyOverride(nearest, desired.get(spec), spec, "spatial:" + labelTv.getText());
                    visibleMatchedSpecs.add(spec);
                    assignedViews.add(nearest);
                }
            }
        }

        return visibleMatchedSpecs.size() >= desired.size();
    }

    private static boolean isEffectivelyVisible(View v) {
        View cur = v;
        int depth = 0;
        while (cur != null && depth < 12) {
            if (cur.getVisibility() != View.VISIBLE) {
                return false;
            }
            if (!(cur.getParent() instanceof View)) {
                break;
            }
            cur = (View) cur.getParent();
            depth++;
        }
        return true;
    }

    private static boolean looksLikeBatteryValue(String text) {
        if (text.length() > 40) return false;
        return BATTERY_VALUE_PATTERN.matcher(text).matches();
    }

    private static boolean looksLikeCpuValue(String text) {
        if (text.length() > 140) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("ghz")
                || lower.contains("snapdragon")
                || lower.contains("dimensity")
                || lower.contains("mediatek")
                || lower.contains("qualcomm")
                || lower.contains("exynos")
                || lower.contains("octa-core")
                || lower.contains("octa core")
                || lower.contains("mobile platform")
                || lower.contains("lõi tám")
                || lower.contains("8 nhân")
                || lower.contains("骁龙")
                || lower.contains("天玑")
                || lower.contains("八核");
    }

    private static void putIfNonEmpty(Map<String, String> map, String key, String val) {
        if (val != null) {
            String trimmed = val.trim();
            if (!trimmed.isEmpty()) {
                map.put(key, trimmed);
            }
        }
    }

    private static void collectTextViews(View v, List<TextView> out) {
        if (v == null || v instanceof MediaHostView) {
            return;
        }
        Object tag = v.getTag();
        if ("apv_bg_video_layer".equals(tag)
                || "apv_card_video_overlay".equals(tag)
                || "apv_os5_bg_video_layer".equals(tag)
                || "apv_os5_card_video_overlay".equals(tag)
                || "apv_os7_bg_video_layer".equals(tag)
                || "apv_os7_card_video_overlay".equals(tag)) {
            return;
        }
        if (v instanceof TextView) {
            out.add((TextView) v);
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                collectTextViews(vg.getChildAt(i), out);
            }
        }
    }

    private static void applyVivoDeviceInfoContainers(
            View root, Map<String, String> desired, Set<String> visibleMatchedSpecs, Set<TextView> assignedViews) {
        Context ctx = root.getContext();
        if (ctx == null) return;
        android.content.res.Resources res = ctx.getResources();
        int summaryId = 0;
        try {
            summaryId = res.getIdentifier("summary", "id", "com.android.settings");
        } catch (Throwable ignored) {
        }
        if (summaryId == 0) return;

        String[][] mapping = {
                {SPEC_CPU, "device_info_cpu"},
                {SPEC_RAM, "device_info_ram"},
                {SPEC_STORAGE, "device_info_storage"},
                {SPEC_COMPRESS, "device_info_storage_compress"},
                {SPEC_BATTERY, "device_info_battery"},
                {SPEC_CHIP, "device_info_chip_image_blue", "device_info_chip_image_v2",
                        "device_info_chip_display", "device_info_chip_v1", "device_info_chip"}
        };
        for (String[] row : mapping) {
            String spec = row[0];
            if (!desired.containsKey(spec) || visibleMatchedSpecs.contains(spec)) {
                continue;
            }
            for (int i = 1; i < row.length; i++) {
                String containerName = row[i];
                try {
                    int containerId = res.getIdentifier(containerName, "id", "com.android.settings");
                    if (containerId == 0) continue;
                    View container = root.findViewById(containerId);
                    if (container == null) continue;
                    View sumView = container.findViewById(summaryId);
                    if (sumView instanceof TextView) {
                        TextView tv = (TextView) sumView;
                        if (isEffectivelyVisible(tv)) {
                            applyOverride(tv, desired.get(spec), spec, "container:" + containerName);
                            assignedViews.add(tv);
                            visibleMatchedSpecs.add(spec);
                            break;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static String getIdNameLower(View v) {
        int id = v.getId();
        if (id == View.NO_ID) {
            return null;
        }
        try {
            return v.getResources().getResourceEntryName(id).toLowerCase(Locale.ROOT);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String matchSpecById(String id) {
        // Exact verified OriginOS 5 / OriginOS shared IDs
        if ("tv_origin_phone_cpu_value".equals(id)) return SPEC_CPU;
        if ("tv_origin_phone_running_ram_value".equals(id)
                || "tv_origin_phone_running_ram_value_holder".equals(id)) return SPEC_RAM;
        if ("tv_origin_phone_mount_value".equals(id)) return SPEC_STORAGE;
        if ("tv_origin_storage_compress_content".equals(id)) return SPEC_COMPRESS;
        if ("tv_origin_phone_chip_v1".equals(id)) return SPEC_CHIP;
        if ("tv_origin_large_battery_value".equals(id)) return SPEC_BATTERY;

        // Exclude known titles/labels/icons/containers
        if (id.contains("title") || id.contains("label") || id.contains("icon")
                || id.startsWith("iv_") || id.startsWith("ll_") || id.startsWith("rl_")
                || id.equals("tv_origin_phone_chip")) {
            return null;
        }

        // Heuristic OriginOS 6 value TextView IDs
        boolean looksLikeValue = id.contains("value") || id.contains("content")
                || id.contains("summary") || id.contains("info") || id.contains("detail");
        if (!looksLikeValue) {
            return null;
        }
        if (id.contains("cpu") || id.contains("processor")) return SPEC_CPU;
        if (id.contains("compress")) return SPEC_COMPRESS;
        if (id.contains("ram") && !id.contains("param") && !id.contains("frame")) return SPEC_RAM;
        if (id.contains("phone_mount") || id.contains("phone_storage")
                || id.contains("storage_value") || id.contains("rom_value")) return SPEC_STORAGE;
        if (id.contains("chip")) return SPEC_CHIP;
        if (id.contains("battery")) return SPEC_BATTERY;
        return null;
    }

    private static String normalizeLabel(String raw) {
        if (raw == null) return "";
        String s = raw.replace('\u00A0', ' ').replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
        while (!s.isEmpty()) {
            char c = s.charAt(s.length() - 1);
            if (c == ':' || c == '：' || c == '|' || c == '·') {
                s = s.substring(0, s.length() - 1).trim();
            } else {
                break;
            }
        }
        return s;
    }

    private static String matchSpecByLabel(String norm) {
        if (LABELS_CPU.contains(norm)) return SPEC_CPU;
        if (LABELS_RAM.contains(norm)) return SPEC_RAM;
        if (LABELS_COMPRESS.contains(norm)) return SPEC_COMPRESS;
        if (LABELS_STORAGE.contains(norm)) return SPEC_STORAGE;
        if (LABELS_CHIP.contains(norm)) return SPEC_CHIP;
        if (LABELS_BATTERY.contains(norm)) return SPEC_BATTERY;
        return null;
    }

    private static TextView findValueSibling(TextView labelTv, Set<TextView> allLabels, Set<TextView> assigned) {
        if (!(labelTv.getParent() instanceof ViewGroup)) {
            return null;
        }
        ViewGroup parent = (ViewGroup) labelTv.getParent();
        int idx = parent.indexOfChild(labelTv);
        if (idx < 0) {
            return null;
        }

        // 1. Walk backward in direct parent (OriginOS 6 puts [Value] left of [Label])
        for (int i = idx - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            if (child instanceof TextView) {
                TextView tv = (TextView) child;
                if (allLabels.contains(tv)) {
                    break;
                }
                if (!assigned.contains(tv)) {
                    return tv;
                }
            } else if (child instanceof ViewGroup) {
                TextView inner = findSingleVisibleNonLabelText((ViewGroup) child, allLabels, assigned);
                if (inner != null) {
                    return inner;
                }
            }
        }

        // 2. Walk forward in direct parent (in case [Label] comes before [Value])
        for (int i = idx + 1; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            if (child instanceof TextView) {
                TextView tv = (TextView) child;
                if (allLabels.contains(tv)) {
                    break;
                }
                if (!assigned.contains(tv)) {
                    return tv;
                }
            } else if (child instanceof ViewGroup) {
                TextView inner = findSingleVisibleNonLabelText((ViewGroup) child, allLabels, assigned);
                if (inner != null) {
                    return inner;
                }
            }
        }

        // 3. Check grandparent's immediate sibling containers
        if (parent.getParent() instanceof ViewGroup) {
            ViewGroup grandParent = (ViewGroup) parent.getParent();
            int pIdx = grandParent.indexOfChild(parent);
            for (int i = pIdx - 1; i >= 0; i--) {
                View prev = grandParent.getChildAt(i);
                if (prev.getVisibility() != View.VISIBLE) continue;
                if (prev instanceof TextView) {
                    TextView tv = (TextView) prev;
                    if (allLabels.contains(tv)) break;
                    if (!assigned.contains(tv)) return tv;
                } else if (prev instanceof ViewGroup) {
                    TextView inner = findSingleVisibleNonLabelText((ViewGroup) prev, allLabels, assigned);
                    if (inner != null) return inner;
                }
            }
            List<TextView> gpTexts = new ArrayList<>();
            collectTextViews(grandParent, gpTexts);
            TextView spatial = findNearestVisibleTextInBand(labelTv, gpTexts, allLabels, assigned);
            if (spatial != null) {
                return spatial;
            }
        }

        return null;
    }

    private static TextView findNearestVisibleTextInBand(
            TextView labelTv, List<TextView> candidates, Set<TextView> allLabels, Set<TextView> assigned) {
        if (labelTv.getWidth() <= 0 || labelTv.getHeight() <= 0) {
            return null;
        }
        int[] labelLoc = new int[2];
        labelTv.getLocationOnScreen(labelLoc);
        int labelCx = labelLoc[0] + labelTv.getWidth() / 2;
        int labelCy = labelLoc[1] + labelTv.getHeight() / 2;
        int maxDy = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 52f, labelTv.getResources().getDisplayMetrics());

        TextView best = null;
        double bestDist = Double.MAX_VALUE;
        int[] loc = new int[2];
        for (TextView cand : candidates) {
            if (cand == labelTv || allLabels.contains(cand) || assigned.contains(cand)) {
                continue;
            }
            if (!isEffectivelyVisible(cand) || cand.getWidth() <= 0 || cand.getHeight() <= 0) {
                continue;
            }
            CharSequence cs = cand.getText();
            if (cs == null || cs.toString().trim().isEmpty()) {
                continue;
            }
            cand.getLocationOnScreen(loc);
            // Measure vertical overlap/distance relative to the top line as well (CPU wraps to 2 lines!)
            int candTop = loc[1];
            int candBottom = loc[1] + cand.getHeight();
            int dy;
            if (labelCy >= candTop && labelCy <= candBottom) {
                dy = 0; // Label vertical center sits directly alongside this (possibly multi-line!) TextView
            } else {
                dy = Math.min(Math.abs(labelCy - candTop), Math.abs(labelCy - candBottom));
            }
            if (dy > maxDy) {
                continue;
            }
            int candRight = loc[0] + cand.getWidth();
            int candCx = loc[0] + cand.getWidth() / 2;
            // OriginOS 6 values sit to the LEFT of their labels
            double dx = (candRight <= labelLoc[0] + 40)
                    ? Math.abs(labelLoc[0] - candRight)
                    : Math.abs(candCx - labelCx) * 2.2;
            double dist = dx + dy * 4.0;
            if (dist < bestDist) {
                bestDist = dist;
                best = cand;
            }
        }
        return best;
    }

    private static TextView findSingleVisibleNonLabelText(ViewGroup vg, Set<TextView> allLabels, Set<TextView> assigned) {
        List<TextView> list = new ArrayList<>();
        collectTextViews(vg, list);
        TextView found = null;
        for (TextView tv : list) {
            if (!isEffectivelyVisible(tv)) {
                continue;
            }
            if (allLabels.contains(tv)) {
                return null;
            }
            if (!assigned.contains(tv)) {
                if (found != null) {
                    return null;
                }
                found = tv;
            }
        }
        return found;
    }

    private static void ensureRowVisibleIfNeeded(View root, String spec) {
        String containerIdName = null;
        if (SPEC_CHIP.equals(spec)) {
            containerIdName = "ll_origin_phone_v1";
        } else if (SPEC_COMPRESS.equals(spec)) {
            containerIdName = "ll_origin_storage_compress";
        } else if (SPEC_BATTERY.equals(spec)) {
            containerIdName = "ll_origin_large_battery";
        }
        if (containerIdName == null || root.getContext() == null) {
            return;
        }
        try {
            int resId = root.getResources().getIdentifier(containerIdName, "id", "com.android.settings");
            if (resId != 0) {
                View container = root.findViewById(resId);
                if (container != null && container.getVisibility() != View.VISIBLE) {
                    container.setVisibility(View.VISIBLE);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void applyOverride(TextView tv, String customText, String specName, String source) {
        Object prevTag = tv.getTag(TAG_SPEC_OVERRIDE);
        boolean changedTag = !customText.equals(prevTag);
        tv.setTag(TAG_SPEC_OVERRIDE, customText);

        CharSequence cur = tv.getText();
        String curStr = (cur != null) ? cur.toString() : "";
        if (!TextUtils.equals(curStr, customText)) {
            tv.setText(customText);
            if (changedTag) {
                XposedBridge.log("[AboutPhoneVideo] Spec [" + specName + "] (" + source + "): \""
                        + curStr + "\" -> \"" + customText + "\"");
            }
        }
    }

    /**
     * Customizes the prominent device logo / model title (e.g. "iQOO Z9 Turbo")
     * on both OriginOS 5 and OriginOS 6. Supports Text mode (with optional stock brand icon hide)
     * and Image mode (transparent PNG logo with custom height).
     */
    public static boolean applyDeviceLogo(View root, Bundle cfg) {
        if (root == null || cfg == null) {
            return false;
        }
        if (!ConfigStore.hasCustomLogo(cfg)) {
            return true;
        }
        if (root.findViewWithTag(TAG_CUSTOM_LOGO_VIEW) != null) {
            return true;
        }

        List<TextView> allTextViews = new ArrayList<>();
        collectTextViews(root, allTextViews);
        if (allTextViews.isEmpty()) {
            return false;
        }

        TextView titleTv = findDeviceTitleView(root, allTextViews);
        if (titleTv == null) {
            return false;
        }

        String mode = cfg.getString(ConfigStore.KEY_LOGO_MODE, ConfigStore.LOGO_MODE_TEXT);
        boolean legacyRgb = cfg.getBoolean(ConfigStore.KEY_LOGO_RGB_ENABLED, false);
        int legacyStyle = cfg.getInt(ConfigStore.KEY_LOGO_RGB_STYLE, RgbLogoEffect.STYLE_RAINBOW);
        int legacySpeed = cfg.getInt(ConfigStore.KEY_LOGO_RGB_SPEED, 5);
        int legacyGlow = cfg.getInt(ConfigStore.KEY_LOGO_RGB_GLOW, 65);

        boolean brandRgbEnabled = cfg.getBoolean(ConfigStore.KEY_BRAND_RGB_ENABLED, legacyRgb);
        int brandRgbStyle = cfg.getInt(ConfigStore.KEY_BRAND_RGB_STYLE, legacyStyle);
        int brandRgbSpeed = cfg.getInt(ConfigStore.KEY_BRAND_RGB_SPEED, legacySpeed);
        int brandRgbGlow = cfg.getInt(ConfigStore.KEY_BRAND_RGB_GLOW, legacyGlow);

        boolean textRgbEnabled = cfg.getBoolean(ConfigStore.KEY_TEXT_RGB_ENABLED, legacyRgb);
        int textRgbStyle = cfg.getInt(ConfigStore.KEY_TEXT_RGB_STYLE, legacyStyle);
        int textRgbSpeed = cfg.getInt(ConfigStore.KEY_TEXT_RGB_SPEED, legacySpeed);
        int textRgbGlow = cfg.getInt(ConfigStore.KEY_TEXT_RGB_GLOW, legacyGlow);

        boolean whiteOutline = cfg.getBoolean(ConfigStore.KEY_LOGO_WHITE_OUTLINE, false);
        int outlineSpeed = cfg.getInt(ConfigStore.KEY_LOGO_OUTLINE_SPEED, legacySpeed);
        int outlineGlow = cfg.getInt(ConfigStore.KEY_LOGO_OUTLINE_GLOW, legacyGlow);

        if (ConfigStore.LOGO_MODE_IMAGE.equals(mode)
                && (cfg.getBoolean("logo_has_image", false) || cfg.getBoolean("logo_has_brand_image", false))) {
            int heightDp = Math.max(24, Math.min(96, cfg.getInt(ConfigStore.KEY_LOGO_HEIGHT_DP, 44)));
            boolean hasBrandImg = cfg.getBoolean("logo_has_brand_image", false);
            long brandImgTs = cfg.getLong("logo_brand_img_ts", 0L);
            boolean hasTextImg = cfg.getBoolean("logo_has_image", false);
            long textImgTs = cfg.getLong("logo_img_ts", 0L);
            return attachCustomLogoImage(titleTv, heightDp,
                    hasBrandImg, brandImgTs, hasTextImg, textImgTs,
                    brandRgbEnabled, brandRgbStyle, brandRgbSpeed, brandRgbGlow,
                    textRgbEnabled, textRgbStyle, textRgbSpeed, textRgbGlow,
                    whiteOutline, outlineSpeed, outlineGlow);
        }

        boolean hideBrand = cfg.getBoolean(ConfigStore.KEY_LOGO_HIDE_BRAND, false);
        String customText = cfg.getString(ConfigStore.KEY_LOGO_TEXT, "");
        if (customText != null) {
            customText = customText.trim();
        } else {
            customText = "";
        }

        ImageView siblingBrand = findSiblingBrandImage(titleTv);
        boolean anyLed = brandRgbEnabled || textRgbEnabled || whiteOutline;
        if (anyLed) {
            String displayTxt = !customText.isEmpty()
                    ? customText
                    : (titleTv.getText() != null ? titleTv.getText().toString().trim() : "");
            Drawable brandDrawable = null;
            int brandGap = titleTv.getCompoundDrawablePadding();
            if (!hideBrand) {
                Drawable[] d1 = titleTv.getCompoundDrawables();
                if (d1 != null && d1.length > 0 && d1[0] != null) {
                    brandDrawable = d1[0];
                } else {
                    Drawable[] d2 = titleTv.getCompoundDrawablesRelative();
                    if (d2 != null && d2.length > 0 && d2[0] != null) {
                        brandDrawable = d2[0];
                    } else if (siblingBrand != null) {
                        brandDrawable = siblingBrand.getDrawable();
                        if (brandGap <= 0) {
                            brandGap = (int) TypedValue.applyDimension(
                                    TypedValue.COMPLEX_UNIT_DIP, 8f, titleTv.getResources().getDisplayMetrics());
                        }
                    }
                }
            }
            return attachHollowTraceTextLogo(
                    titleTv, siblingBrand, displayTxt, brandDrawable, brandGap,
                    brandRgbEnabled, brandRgbStyle, brandRgbSpeed, brandRgbGlow,
                    textRgbEnabled, textRgbStyle, textRgbSpeed, textRgbGlow,
                    whiteOutline, outlineSpeed, outlineGlow);
        }

        if (hideBrand) {
            titleTv.setTag(TAG_HIDE_DRAWABLE, Boolean.TRUE);
            titleTv.setCompoundDrawables(null, null, null, null);
            titleTv.setCompoundDrawablesRelative(null, null, null, null);
            titleTv.setCompoundDrawablePadding(0);
            if (siblingBrand != null) {
                siblingBrand.setVisibility(View.GONE);
            }
        }

        if (!customText.isEmpty()) {
            applyOverride(titleTv, customText, "device_logo", "title");
        }
        return true;
    }

    private static TextView findDeviceTitleView(View root, List<TextView> allTextViews) {
        // Priority 0: Exact OriginOS 6 / OriginOS 7 product_model -> summary container
        Context pCtx = root.getContext();
        if (pCtx != null) {
            try {
                android.content.res.Resources res = pCtx.getResources();
                int pmId = res.getIdentifier("product_model", "id", "com.android.settings");
                int sumId = res.getIdentifier("summary", "id", "com.android.settings");
                if (pmId != 0 && sumId != 0) {
                    View pm = root.findViewById(pmId);
                    if (pm != null && isEffectivelyVisible(pm)) {
                        View sum = pm.findViewById(sumId);
                        if (sum instanceof TextView && isEffectivelyVisible(sum)) {
                            return (TextView) sum;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        // Priority 1: Exact / heuristic resource ID (verified tv_origin_phone_title on OS5 & shared OS6)
        for (TextView tv : allTextViews) {
            String id = getIdNameLower(tv);
            if (id == null) continue;
            if ("tv_origin_phone_title".equals(id)) {
                return tv;
            }
            if ((id.contains("phone_title") || id.contains("market_name")
                    || id.contains("product_name") || id.contains("model_title")
                    || id.contains("device_model"))
                    && !id.contains("toolbar") && !id.contains("action_bar")
                    && !id.contains("bbk") && !id.contains("version")
                    && !id.contains("status") && !id.contains("legal")) {
                if (isEffectivelyVisible(tv)) {
                    return tv;
                }
            }
        }

        // Priority 2: Prominent centered large title TextView below the top toolbar (OriginOS 6)
        Context ctx = root.getContext();
        if (ctx == null) return null;
        int screenH = ctx.getResources().getDisplayMetrics().heightPixels;
        float minTitlePx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 21f, ctx.getResources().getDisplayMetrics());
        String buildModel = Build.MODEL != null ? Build.MODEL.toLowerCase(Locale.ROOT) : "";

        TextView best = null;
        double bestScore = -1.0;
        int[] loc = new int[2];

        for (TextView tv : allTextViews) {
            if (!isEffectivelyVisible(tv)) continue;
            CharSequence cs = tv.getText();
            if (cs == null) continue;
            String raw = cs.toString().trim();
            if (raw.isEmpty() || raw.length() > 48) continue;

            String norm = normalizeLabel(raw);
            // Ignore page header titles, spec labels, and spec values
            if (norm.contains("giới thiệu về điện thoại") || norm.contains("about phone")
                    || norm.contains("关于手机") || norm.contains("关于本机")
                    || norm.contains("tên thiết bị") || norm.contains("device name")
                    || matchSpecByLabel(norm) != null
                    || looksLikeBatteryValue(raw) || looksLikeCpuValue(raw)) {
                continue;
            }

            float textPx = tv.getTextSize();
            if (textPx < minTitlePx) continue;

            tv.getLocationOnScreen(loc);
            int y = loc[1];
            // Must be below the top app bar (>15% of screen height) and above bottom section (<65%)
            if (y > 0 && (y < screenH * 0.15f || y > screenH * 0.65f)) {
                continue;
            }

            double score = textPx;
            if (hasLeftCompoundDrawable(tv)) {
                score += 60.0;
            }
            if (norm.contains("iqoo") || norm.contains("vivo") || norm.contains("turbo")
                    || norm.contains("neo") || (!buildModel.isEmpty() && norm.contains(buildModel))) {
                score += 40.0;
            }
            if (score > bestScore) {
                bestScore = score;
                best = tv;
            }
        }
        return best;
    }

    private static boolean hasLeftCompoundDrawable(TextView tv) {
        Drawable[] d1 = tv.getCompoundDrawables();
        if (d1 != null && d1.length > 0 && d1[0] != null) return true;
        Drawable[] d2 = tv.getCompoundDrawablesRelative();
        return d2 != null && d2.length > 0 && d2[0] != null;
    }

    private static ImageView findSiblingBrandImage(TextView titleTv) {
        if (!(titleTv.getParent() instanceof ViewGroup)) {
            return null;
        }
        ViewGroup parent = (ViewGroup) titleTv.getParent();
        try {
            int imgId = titleTv.getResources().getIdentifier("product_model_img", "id", "com.android.settings");
            if (imgId != 0) {
                View exact = parent.findViewById(imgId);
                if (exact instanceof ImageView && exact.getVisibility() == View.VISIBLE) {
                    return (ImageView) exact;
                }
            }
        } catch (Throwable ignored) {
        }
        if (parent.getChildCount() > 4) {
            return null;
        }
        int maxH = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 90f, titleTv.getResources().getDisplayMetrics());
        int screenW = titleTv.getResources().getDisplayMetrics().widthPixels;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (child instanceof ImageView && child.getVisibility() == View.VISIBLE) {
                Object tag = child.getTag();
                if (TAG_CUSTOM_LOGO_VIEW.equals(tag)) continue;
                int h = child.getHeight();
                int w = child.getWidth();
                if (h <= maxH && w < screenW * 0.65f) {
                    return (ImageView) child;
                }
            }
        }
        return null;
    }

    private static int detectHorizontalAlignment(TextView titleTv) {
        if (titleTv.getParent() instanceof View) {
            View parent = (View) titleTv.getParent();
            int tvW = titleTv.getWidth();
            int pW = parent.getWidth();
            if (tvW > 0 && pW > 0) {
                int[] tvLoc = new int[2];
                int[] pLoc = new int[2];
                titleTv.getLocationOnScreen(tvLoc);
                parent.getLocationOnScreen(pLoc);
                int leftGap = tvLoc[0] - pLoc[0];
                int rightGap = (pLoc[0] + pW) - (tvLoc[0] + tvW);
                if (leftGap > rightGap + 20) {
                    return Gravity.RIGHT;
                }
                if (rightGap > leftGap + 20) {
                    return Gravity.LEFT;
                }
                // Check parent inside grandParent (e.g. wrap_content product_model inside right-aligned about_phone_device_info)
                if (parent.getParent() instanceof View) {
                    View gp = (View) parent.getParent();
                    int gpW = gp.getWidth();
                    if (gpW > pW + 20) {
                        int[] gpLoc = new int[2];
                        gp.getLocationOnScreen(gpLoc);
                        int pLeftGap = pLoc[0] - gpLoc[0];
                        int pRightGap = (gpLoc[0] + gpW) - (pLoc[0] + pW);
                        if (pLeftGap > pRightGap + 20) {
                            return Gravity.RIGHT;
                        }
                        if (pRightGap > pLeftGap + 20) {
                            return Gravity.LEFT;
                        }
                    }
                }
                // If titleTv fills almost the full parent width, check its text gravity & layout alignment!
                int hGrav = Gravity.getAbsoluteGravity(
                        titleTv.getGravity(), titleTv.getLayoutDirection()) & Gravity.HORIZONTAL_GRAVITY_MASK;
                if (hGrav == Gravity.RIGHT) return Gravity.RIGHT;
                if (hGrav == Gravity.LEFT) return Gravity.LEFT;
                if (titleTv.getLayout() != null && titleTv.getLayout().getLineCount() > 0) {
                    float lineLeft = titleTv.getLayout().getLineLeft(0);
                    float lineRight = titleTv.getLayout().getLineRight(0);
                    float avail = tvW - titleTv.getPaddingLeft() - titleTv.getPaddingRight();
                    if (lineLeft > (avail - lineRight) + 20f) {
                        return Gravity.RIGHT;
                    }
                    if ((avail - lineRight) > lineLeft + 20f) {
                        return Gravity.LEFT;
                    }
                }
            }
        }
        // Fallback: check gravity / screen position directly
        int hGrav = Gravity.getAbsoluteGravity(
                titleTv.getGravity(), titleTv.getLayoutDirection()) & Gravity.HORIZONTAL_GRAVITY_MASK;
        if (hGrav == Gravity.RIGHT) return Gravity.RIGHT;
        if (hGrav == Gravity.LEFT) return Gravity.LEFT;
        return Gravity.CENTER_HORIZONTAL;
    }

    private static boolean attachCustomLogoImage(
            TextView titleTv, int heightDp,
            boolean hasBrandImg, long brandImgTs, boolean hasTextImg, long textImgTs,
            boolean brandRgbEnabled, int brandStyle, int brandSpeed, int brandGlow,
            boolean textRgbEnabled, int textStyle, int textSpeed, int textGlow,
            boolean whiteOutline, int outlineSpeed, int outlineGlow) {
        if (!(titleTv.getParent() instanceof ViewGroup)) {
            return false;
        }
        if (titleTv.getWidth() <= 0) {
            return false;
        }
        ViewGroup parent = (ViewGroup) titleTv.getParent();
        if (parent.findViewWithTag(TAG_CUSTOM_LOGO_VIEW) != null) {
            return true;
        }
        Context ctx = titleTv.getContext();
        int hAlign = detectHorizontalAlignment(titleTv);
        int logoH = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, (float) heightDp, ctx.getResources().getDisplayMetrics());

        final RgbLogoEffect.RgbLogoImageView logoIv =
                new RgbLogoEffect.RgbLogoImageView(ctx,
                        brandRgbEnabled, brandStyle, brandSpeed, brandGlow,
                        textRgbEnabled, textStyle, textSpeed, textGlow,
                        whiteOutline, outlineSpeed, outlineGlow);
        logoIv.setTag(TAG_CUSTOM_LOGO_VIEW);
        logoIv.setHorizontalGravity(hAlign);
        logoIv.setPadding(titleTv.getPaddingLeft(), 0, titleTv.getPaddingRight(), 0);

        final Context appCtx = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;

        if (hasBrandImg) {
            Bitmap cachedBrand = ConfigCache.getCachedBitmap("logo_brand_img", brandImgTs);
            if (cachedBrand != null) {
                logoIv.setBrandLogoBitmap(cachedBrand);
            } else {
                ConfigCache.executor().execute(() -> {
                    Bitmap bmp = ConfigCache.decodeUriScaled(appCtx, MediaBridgeProvider.URI_LOGO_BRAND_IMAGE, false);
                    if (bmp != null) {
                        if (brandImgTs > 0L) {
                            ConfigCache.putCachedBitmap("logo_brand_img", brandImgTs, bmp);
                        }
                        logoIv.post(() -> logoIv.setBrandLogoBitmap(bmp));
                    }
                });
            }
        }

        if (hasTextImg) {
            Bitmap cachedText = ConfigCache.getCachedBitmap("logo_img", textImgTs);
            if (cachedText != null) {
                logoIv.setLogoBitmap(cachedText);
            } else {
                ConfigCache.executor().execute(() -> {
                    Bitmap bmp = ConfigCache.decodeUriScaled(appCtx, MediaBridgeProvider.URI_LOGO_IMAGE, false);
                    if (bmp != null) {
                        if (textImgTs > 0L) {
                            ConfigCache.putCachedBitmap("logo_img", textImgTs, bmp);
                        }
                        logoIv.post(() -> logoIv.setLogoBitmap(bmp));
                    }
                });
            }
        }

        // Hide original title and any sibling brand mark
        titleTv.setTag(TAG_HIDE_DRAWABLE, Boolean.TRUE);
        titleTv.setCompoundDrawables(null, null, null, null);
        titleTv.setCompoundDrawablesRelative(null, null, null, null);
        ImageView siblingBrand = findSiblingBrandImage(titleTv);
        if (siblingBrand != null) {
            siblingBrand.setVisibility(View.GONE);
        }

        int idx = parent.indexOfChild(titleTv);
        ViewGroup.LayoutParams origLp = titleTv.getLayoutParams();
        titleTv.setVisibility(View.GONE);

        if (parent instanceof LinearLayout) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, logoH);
            lp.gravity = hAlign;
            if (origLp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) origLp;
                lp.setMargins(mlp.leftMargin, mlp.topMargin, mlp.rightMargin, mlp.bottomMargin);
            }
            parent.addView(logoIv, idx, lp);
        } else {
            parent.removeViewAt(idx);
            FrameLayout slot = new FrameLayout(ctx);
            RgbLogoEffect.disableVivoNightMode(slot);
            slot.setId(titleTv.getId());
            titleTv.setId(View.NO_ID);
            slot.addView(titleTv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            FrameLayout.LayoutParams logoLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, logoH);
            logoLp.gravity = Gravity.CENTER_VERTICAL | hAlign;
            slot.addView(logoIv, logoLp);
            if (origLp != null) {
                origLp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                parent.addView(slot, idx, origLp);
            } else {
                parent.addView(slot, idx, new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }

        XposedBridge.log("[AboutPhoneVideo] Replaced device title logo with custom image (" + heightDp + "dp, align=" + hAlign + ")");
        return true;
    }

    private static boolean attachHollowTraceTextLogo(
            TextView titleTv, ImageView siblingBrand, String displayText,
            Drawable brandDrawable, int brandGap,
            boolean brandRgbEnabled, int brandStyle, int brandSpeed, int brandGlow,
            boolean textRgbEnabled, int textStyle, int textSpeed, int textGlow,
            boolean whiteOutline, int outlineSpeed, int outlineGlow) {
        if (!(titleTv.getParent() instanceof ViewGroup)) {
            return false;
        }
        // Wait until titleTv is laid out so we capture exact stock alignment, textSize & drawable bounds
        if (titleTv.getWidth() <= 0) {
            return false;
        }
        ViewGroup parent = (ViewGroup) titleTv.getParent();
        if (parent.findViewWithTag(TAG_CUSTOM_LOGO_VIEW) != null) {
            return true;
        }
        Context ctx = titleTv.getContext();
        int hAlign = detectHorizontalAlignment(titleTv);
        float textSizePx = titleTv.getTextSize();
        RgbLogoEffect.HollowTraceTextView hollowView = new RgbLogoEffect.HollowTraceTextView(
                ctx, displayText, textSizePx, titleTv.getTypeface(),
                brandDrawable, brandGap,
                brandRgbEnabled, brandStyle, brandSpeed, brandGlow,
                textRgbEnabled, textStyle, textSpeed, textGlow,
                whiteOutline, outlineSpeed, outlineGlow);
        hollowView.setTag(TAG_CUSTOM_LOGO_VIEW);
        hollowView.setHorizontalGravity(hAlign);
        hollowView.setPadding(titleTv.getPaddingLeft(), 0, titleTv.getPaddingRight(), 0);

        titleTv.setTag(TAG_HIDE_DRAWABLE, Boolean.TRUE);
        titleTv.setCompoundDrawables(null, null, null, null);
        titleTv.setCompoundDrawablesRelative(null, null, null, null);
        if (siblingBrand != null) {
            siblingBrand.setVisibility(View.GONE);
        }

        int idx = parent.indexOfChild(titleTv);
        ViewGroup.LayoutParams origLp = titleTv.getLayoutParams();
        titleTv.setVisibility(View.GONE);

        if (parent instanceof LinearLayout) {
            int desiredW = (origLp != null && origLp.width == ViewGroup.LayoutParams.WRAP_CONTENT)
                    ? ViewGroup.LayoutParams.WRAP_CONTENT
                    : ViewGroup.LayoutParams.MATCH_PARENT;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    desiredW, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (origLp instanceof LinearLayout.LayoutParams) {
                lp.gravity = ((LinearLayout.LayoutParams) origLp).gravity;
                lp.weight = ((LinearLayout.LayoutParams) origLp).weight;
            } else {
                lp.gravity = hAlign;
            }
            if (origLp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) origLp;
                lp.setMargins(mlp.leftMargin, mlp.topMargin, mlp.rightMargin, mlp.bottomMargin);
            }
            parent.addView(hollowView, idx, lp);
        } else {
            // Preserve exact RelativeLayout / ConstraintLayout constraints, width & horizontal anchor!
            parent.removeViewAt(idx);
            FrameLayout slot = new FrameLayout(ctx);
            RgbLogoEffect.disableVivoNightMode(slot);
            slot.setId(titleTv.getId());
            titleTv.setId(View.NO_ID);
            slot.addView(titleTv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            int childW = (origLp != null && origLp.width == ViewGroup.LayoutParams.WRAP_CONTENT)
                    ? ViewGroup.LayoutParams.WRAP_CONTENT
                    : ViewGroup.LayoutParams.MATCH_PARENT;
            FrameLayout.LayoutParams hLp = new FrameLayout.LayoutParams(
                    childW, ViewGroup.LayoutParams.WRAP_CONTENT);
            hLp.gravity = Gravity.CENTER_VERTICAL | hAlign;
            slot.addView(hollowView, hLp);
            if (origLp != null) {
                origLp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                parent.addView(slot, idx, origLp);
            } else {
                parent.addView(slot, idx, new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }
        XposedBridge.log("[AboutPhoneVideo] Attached LED logo for \"" + displayText + "\" (align=" + hAlign + ")");
        return true;
    }
}
