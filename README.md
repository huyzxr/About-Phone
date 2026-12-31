<div align="center">

<img src=".github/assets/banner-v370.svg" width="100%" alt="About Phone v3.7.0 — 8 iOS Collapsible Drawers, Battery Health 100%, Vivo Account Glass Blur + RGB & 4 Languages (EN/VI/中文/RU) for OriginOS 5, 6 & 7" />

<br/>

[![Release](https://img.shields.io/github/v/release/huyzxr/About-Phone?style=for-the-badge&logo=apple&color=0A84FF&label=Latest)](https://github.com/huyzxr/About-Phone/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/huyzxr/About-Phone/total?style=for-the-badge&logo=android&color=30D158&label=Downloads)](https://github.com/huyzxr/About-Phone/releases)
[![OriginOS](https://img.shields.io/badge/OriginOS-5%20%7C%206%20%7C%207-5E5CE6?style=for-the-badge)](#compatibility-matrix)
[![LSPosed](https://img.shields.io/badge/LSPosed-API%2082%2B-BF5AF2?style=for-the-badge)](https://github.com/JingMatrix/LSPosed)
[![Android](https://img.shields.io/badge/Android-9%E2%80%9317-1C1C1E?style=for-the-badge&logo=android&logoColor=30D158)](https://www.android.com/)
[![License](https://img.shields.io/github/license/huyzxr/About-Phone?style=for-the-badge&color=2C2C2E)](LICENSE)

<p align="center">
  <b>🇬🇧 English</b> &nbsp;|&nbsp; <a href="#-tiếng-việt"><b>🇻🇳 Tiếng Việt</b></a>
</p>

<p align="center">
  An all-in-one, <b>ColorOS 17 (COUI 17) LSPosed Studio</b> for <b>OriginOS 5, OriginOS 6 &amp; OriginOS 7</b> (Vivo / iQOO) — featuring <b>8 COUI Accent Colors + Light/Dark OLED themes</b>, <b>In-App GitHub Auto-Updater (direct APK download &amp; install)</b>, <b>8 clean collapsible COUI G2 Squircle Drawers</b> in <b>4 Languages (English • Tiếng Việt • 中文 • Русский)</b>, <b>0ms Looping Videos &amp; Photos</b> with <b>Crop &amp; Rotate</b>, <b>Real-Time Live Preview</b>, <b>6/6 Custom Phone Specs</b>, <b>Dual-Channel RGB / Dual-PNG Logo LED</b>, <b>3-Layer Account Card RGB</b>, <b>Vivo Account Frosted Glass + RGB Name &amp; Borders</b>, and <b>Fake Maximum Battery Capacity (50%–100%)</b>!
</p>

<p align="center">
  <a href="https://github.com/huyzxr/About-Phone/releases/download/v3.8.0/AboutPhone_v3.8.0_OS5_OS6_OS7_huyzxr.apk">
    <img src="https://img.shields.io/badge/⬇_Download_APK-v3.8.0_(OS5_•_OS6_•_OS7)-0080FF?style=for-the-badge&logo=android&logoColor=white" alt="Download APK v3.8.0" />
  </a>
  &nbsp;
  <a href="https://huyzxr.github.io/About-Phone/">
    <img src="https://img.shields.io/badge/🌐_Live_Web_Showcase-Try_RGB_Studio-5E5CE6?style=for-the-badge" alt="Live Interactive Showcase" />
  </a>
  &nbsp;
  <a href="https://github.com/huyzxr">
    <img src="https://img.shields.io/badge/Author-@huyzxr-1C1C1E?style=for-the-badge&logo=github&logoColor=white" alt="GitHub huyzxr" />
  </a>
</p>

<p align="center">
  <a href="#-live-visual-preview">UI Preview</a> •
  <a href="#-feature-highlights">Features</a> •
  <a href="#-compatibility-matrix">OS5 / OS6 / OS7</a> •
  <a href="#-architecture">Architecture</a> •
  <a href="#-installation--usage">Install</a> •
  <a href="#-changelog--faq">Changelog &amp; FAQ</a> •
  <a href="#-tiếng-việt">Tiếng Việt</a>
</p>

</div>

---

> [!TIP]
> **What's New in `v3.8.0` — Complete ColorOS 17 (COUI 17) UI Redesign + In-App GitHub Auto-Updater + Permanent Release Key:**
> - **🎨 Complete COUI 17 (ColorOS 17) UI Redesign:** Rebuilt the entire app (`CouiSquircle`, `CouiWidgets`, `MainActivity`, `MediaEditorDialog`) with authentic Lamé G2 Squircle geometry (`w=2.5 / 3.0`), Oplus Soft Capsule switches/sliders/buttons (`w=1.0`), **Light (`#F0F1F2` / `#FFFFFF`) &amp; OLED Dark (`#000000` / `#1A1A1A`)** modes, and **8 Official COUI 17 Accent Color Families** (*COUI Blue, Azure, Green, Mint, Orange, Coral Red, Amber, Violet*) switchable in 1 tap!
> - **🚀 In-App GitHub Update Notification + Direct APK Download &amp; Install:** Automatically checks GitHub Releases on launch, pops a COUI 17 update banner &amp; changelog dialog, downloads the new `.apk` directly inside the app with a live COUI progress bar, verifies the APK, and launches Android's installer directly — no external browser needed!
> - **🔑 Permanent Release Signing Key (One-Time Reinstall):** Starting with `v3.8.0`, APKs are signed with a permanent release keystore (`CN=AboutPhone, O=huyzxr, C=VN`). **Users upgrading from `v3.7.0` or earlier must uninstall the old version once before installing `v3.8.0`** (and re-enable the module &amp; scope in LSPosed). All future updates from `v3.8.0+` will install directly in-place via the in-app updater!

---

<a name="preview"></a>

## 🖼️ Live Visual Preview

<div align="center">
  <img src=".github/assets/preview-v370.svg" width="100%" alt="About Phone v3.7.0 Animated 3-Phone Showcase — 8 Collapsible iOS Drawers (EN/VI/中文/RU), Vivo Account Frosted Glass + RGB Name & Card Borders, Battery Health 100% Spoofer & Real-Time Live About Phone Preview" />
  <br/>
  <sub><i>Left: <b>8 Collapsible iOS Drawers + 4 Languages</b> • Center: <b>Vivo Account Frosted Glass + RGB Name &amp; Card Borders</b> • Right: <b>Battery Health 100% Spoofer + Live About Phone Preview</b></i></sub>
  <br/>
  <sub>👉 Want to test RGB palettes, wave speed &amp; LED layers live in your browser? Open the <a href="https://huyzxr.github.io/About-Phone/"><b>Interactive Web Showcase</b></a>!</sub>
</div>

---

## ✨ Feature Highlights

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🎨 COUI 17 (ColorOS 17) Studio + In-App GitHub Updater</h3>
      <ul>
        <li><b>Complete COUI 17 Redesign (<code>v3.8.0</code>):</b> Authentic Lamé G2 Squircle cards, Oplus Soft Capsule switches/sliders/pills, Light &amp; OLED Dark themes, <b>8 Official COUI 17 Accent Colors</b>, and <b>8 Collapsible Drawers</b> in <b>4 Languages</b> (<i>English • Tiếng Việt • 中文 • Русский</i>).</li>
        <li><b>Direct In-App GitHub Updater:</b> Automatically detects new GitHub Releases, displays changelog &amp; size, downloads the APK inside the app with live progress, and launches the installer directly.</li>
        <li><b>Real-Time About Phone Simulator (<code>AboutPhoneLivePreview</code>):</b> Mirrors the exact OriginOS About Phone screen inside the app with <b>Pin Top</b> &amp; <b>1:1 Fullscreen</b>!</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🌈 3-Layer Account Card RGB + Vivo Account Glass Page</h3>
      <ul>
        <li><b>Settings Homepage Card:</b> 3 independent LED layers — <b>Background LED</b>, <b>360° Rotating Border Ring</b>, and <b>Account Name LED</b> with 0ms RAM restore &amp; anti-duplicate lock.</li>
        <li><b>Vivo Account Page (<code>com.bbk.account</code>):</b> Full-screen <b>Solid Color</b> (10 presets + custom R/G/B) or <b>60fps Animated RGB</b> background, seamless grouped <b>Liquid / Frosted Glass Blur</b> (with independent toggle), <b>Account Name RGB LED</b>, and <b>Menu Card RGB Neon Borders</b>!</li>
        <li><b>Seamless Group Merge &amp; Anti-Flicker Lock:</b> Automatically joins stacked rows into one unbroken 20dp rounded card per section with continuous outer RGB neon borders &amp; <code>0.5dp</code> hairlines — never flickers black during scroll or async <code>vivo Cloud</code> updates.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>✨ Dual-Channel &amp; Dual-PNG Device Logo LED</h3>
      <ul>
        <li>Customize your device logo &amp; model title in <b>Text Mode</b> (live official <code>iQOO</code> preview &amp; optional <i>Hide stock brand icon</i>) or <b>Dual-PNG Mode</b> (separate PNG slots for <b>Brand Logo</b> &amp; <b>Model Text</b>!).</li>
        <li><b>Independent Brand Logo RGB (<code>iQOO / vivo</code>) &amp; Model Text RGB (<code>Z9 Turbo</code>):</b> Mix different palettes (<i>Evo X / Cyber / Fire / Hollow / Original Full-Color</i>), speeds &amp; glow levels for each side!</li>
        <li><b>Unified White LED Outline Wave</b> flowing seamlessly across both slots, preserving exact OriginOS alignment &amp; bypassing Vivo Dark Mode inversion.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>📱 Custom Phone Specifications (6/6)</h3>
      <ul>
        <li>Customize all <b>6 hardware specification rows</b> on OriginOS 5, 6 &amp; 7: <b>Processor</b>, <b>RAM</b>, <b>Phone Storage</b>, <b>Storage Compression</b>, <b>Chip</b>, and <b>Battery Capacity</b>.</li>
        <li>Clean borderless iOS grouped form rows with exact Layer-0 <code>VivoDeviceInfoLayout</code> container matching + 4-layer resilient text fallbacks across all languages and 1-tap Reset.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎬 0ms Video &amp; Photo + iOS Photos Cropper</h3>
      <ul>
        <li>Set looping <b>Videos</b> or high-res <b>Photos</b> for both the <b>About Phone Banner</b> and <b>Full-Screen Background</b>.</li>
        <li><b>iOS Photos-style Crop &amp; Rotate:</b> Crisp white corner L-brackets, 3×3 grid, 1-finger pan, pinch/slider zoom (<code>1.00x–4.00x</code>), and instant lossless <b>±90° rotation</b>.</li>
        <li>Off-UI-thread async <code>MediaPlayer</code> + 0ms RAM poster cross-fade eliminates black flashes completely.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🔋 Fake Maximum Battery Capacity + Unified OS5/6/7 Router</h3>
      <ul>
        <li><b>Battery Health Spoofer (<code>com.iqoo.powersaving</code>):</b> Customize Maximum Battery Capacity (<code>50%–100%</code> with quick chips <code>100% / 99% / 95% / 90% / 85%</code>). Setting <code>&gt;= 80%</code> automatically clears the low-battery service warning!</li>
        <li><b>3-Layer Obfuscation-Proof Engine (<code>BatteryHealthHook</code>):</b> Hooks <code>BatteryCapacityCalculator</code>, dynamic <code>BatteryHealthSettingsActivity</code> Fragment &amp; sysfs SOH readers.</li>
        <li><b>Single Lightweight APK (~173 KB):</b> Auto-routes <b>OriginOS 5</b> (<code>Os5Hook</code>), <b>OriginOS 6</b> (<code>Os6Hook</code>) &amp; <b>OriginOS 7</b> (<code>Os7Hook</code>) cleanly.</li>
      </ul>
    </td>
  </tr>
</table>

---

## 📊 Compatibility Matrix

| Feature | OriginOS 5 (Android 15) | OriginOS 6 (Android 16) | OriginOS 7 (Android 17) | Notes |
| :--- | :---: | :---: | :---: | :--- |
| **Real-Time In-App About Phone Live Preview** | ✅ | ✅ | ✅ | Mirrors live video/photo, logo RGB, 6/6 specs + `Pin Top` &amp; `Fullscreen` |
| **iOS 18 / 26 Collapsible Drawer UI** | ✅ | ✅ | ✅ | 8 auto-collapse drawers + live badges + **EN / VI / 中文 / RU** |
| **Looping Video &amp; Photo Banner** | ✅ | ✅ | ✅ | Dedicated `Os5Hook` / `Os6Hook` / `Os7Hook` engines (0ms poster) |
| **Full-Screen Video &amp; Photo Background** | ✅ | ✅ | ✅ | Clears `VToolbar` blur &amp; `origin_logo_image_bg` glow cleanly |
| **iOS Photos Crop, Zoom &amp; ±90° Rotate** | ✅ | ✅ | ✅ | Lossless `TransformMath` shared between editor &amp; Settings |
| **6/6 Custom Phone Specifications** | ✅ | ✅ | ✅ | Exact `VivoDeviceInfoLayout` + 4-layer multilingual engine |
| **Evolution X RGB Logo LED + White Outline** | ✅ | ✅ | ✅ | Dual-Channel RGB Text &amp; Dual-PNG modes + Dark Mode bypass |
| **3-Layer Vivo Account Card RGB** | ✅ | ✅ | ✅ | Settings homepage (`AccountCardHook`, anti-duplicate lock) |
| **Vivo Account Page BG, Glass Blur &amp; RGB** | ✅ | ✅ | ✅ | `com.bbk.account` (Solid/RGB + Grouped Glass Blur + Name &amp; Border RGB) |
| **Fake Maximum Battery Capacity (50–100%)** | ✅ | ✅ | ✅ | `com.iqoo.powersaving` (`BatteryHealthHook`, clears low-battery warning) |

---

## 🧠 Architecture

```mermaid
flowchart LR
    UI["MainActivity + IosWidgets\n+ AboutPhoneLivePreview (Real-Time)"] -->|Writes config & media| Store["ConfigStore\n(SharedPreferences + Files)"]
    Store -->|Serves via Binder| Bridge["MediaBridgeProvider\n(ContentProvider)"]

    subgraph Settings["com.android.settings (LSPosed Hooked Process)"]
        Entry["HookEntry\n(OS5 / OS6 / OS7 Router)"]
        Cache["ConfigCache\n(0ms RAM Poster & Config)"]
        Acc["AccountCardHook\n(3-Layer Account RGB)"]
        Specs["DeviceSpecsHook +\nRgbLogoEffect"]
        OS5["Os5Hook\n(OriginOS 5)"]
        OS6["Os6Hook\n(OriginOS 6)"]
        OS7["Os7Hook\n(OriginOS 7)"]

        Bridge -.->|Cross-process fetch| Cache
        Entry --> Acc
        Entry --> Specs
        Entry -->|OS 5 detected| OS5
        Entry -->|OS 6 detected| OS6
        Entry -->|OS 7 detected| OS7
        Cache --> Acc
        Cache --> Specs
        Cache --> OS5
        Cache --> OS6
        Cache --> OS7
    end

    subgraph Account["com.bbk.account (LSPosed Hooked Process)"]
        Bbk["VivoAccountPageHook\n(Solid/RGB BG + Glass Blur + RGB Name &amp; Borders)"]
        Bridge -.->|Cross-process fetch| Bbk
    end

    subgraph PowerSaving["com.iqoo.powersaving (LSPosed Hooked Process)"]
        Bat["BatteryHealthHook\n(3-Layer Battery Capacity Spoofer 50%–100%)"]
        Bridge -.->|Cross-process fetch| Bat
    end
```

---

<a name="download"></a>

## 🚀 Installation &amp; Usage

> [!IMPORTANT]
> **Requirements:** A rooted Vivo / iQOO device running **OriginOS 5**, **OriginOS 6**, or **OriginOS 7** with **LSPosed** installed.

> [!WARNING]
> **Upgrading from `v3.7.0` or earlier?** `v3.8.0` migrates to a permanent release signing key (`CN=AboutPhone, O=huyzxr, C=VN`). Please **uninstall `v3.7.0` (or older) once** before installing `v3.8.0`, then re-enable the module &amp; scope in LSPosed. All future updates (`v3.8.0+`) update seamlessly right inside the app!

1. **Download** [`AboutPhone_v3.8.0_OS5_OS6_OS7_huyzxr.apk`](https://github.com/huyzxr/About-Phone/releases/download/v3.8.0/AboutPhone_v3.8.0_OS5_OS6_OS7_huyzxr.apk) (or grab it from [`release/`](release/AboutPhone_v3.8.0_OS5_OS6_OS7_huyzxr.apk)) and install.
2. Open **LSPosed Manager** → **Modules** → enable **About Phone**.
3. Check **System Settings** (`com.android.settings`), **vivo Account** (`com.bbk.account`), and **Battery / Power Saving** (`com.iqoo.powersaving`) in the module scope (all 3 are automatically recommended!).
4. Open **About Phone**, pick your language (`English | Tiếng Việt | 中文 | Русский`), confirm **`Module Active`**, and tap any of the **8 collapsible drawers**:
   - **Live About Phone Preview:** Real-time simulator with `Pin Top` &amp; `Fullscreen`.
   - **About Phone Media:** Pick Banner/Background Video or Photo &amp; frame inside iOS Photos **Crop &amp; Rotate**.
   - **Device Logo &amp; LED Effects:** Customize Text/Dual-PNG logo, independent Brand &amp; Model RGB + White Outline Wave.
   - **Hardware Specifications:** Edit all 6 hardware rows and tap **Save Specs**.
   - **Settings Account Card RGB:** Independently tune Background LED, 360° Border Ring &amp; Account Name LED.
   - **Vivo Account Page:** Pick Solid/Animated RGB background, grouped **Frosted Glass Blur** (with toggle), **Account Name RGB LED**, and **Menu Card RGB Borders**.
   - **Battery Health &amp; Charging:** Toggle **Fake Maximum Battery Capacity** (`50%–100%` or 1-tap `100%`) to clear low-battery warnings.
5. Tap **Apply** at top-right (restarts Settings, vivo Account &amp; Battery at once!), then enjoy!

> [!TIP]
> **Recommended Visual Tuning**
> | Setting | Default | Recommended | Why |
> | :--- | :---: | :---: | :--- |
> | **Card Volume** | `60%` | `0%` (Muted) | Clean, distraction-free system screen |
> | **Corner Radius** | `18 dp` | `18–24 dp` | Matches OriginOS 5, 6 &amp; 7 native card curvature |
> | **Dark Scrim Dim** | `35%` | `30–45%` | Keeps white spec text crisp over bright videos |
> | **Account Card BG Intensity** | `55%` | `45–65%` | Balances neon glow with avatar &amp; text readability |
> | **Logo White Outline Glow** | `75%` | `70–90%` | Vivid Evolution X white shimmer wave |

---

## 📜 Changelog &amp; FAQ

<details>
<summary><b>📋 Full Version History (v1.0.0 → v3.8.0)</b></summary>

- **v3.8.0** — Complete **ColorOS 17 (COUI 17) UI redesign** (`CouiSquircle.java`, `CouiWidgets.java`, `MainActivity.java`, `MediaEditorDialog.java`) with authentic Lamé G2 Squircle geometry, Oplus Soft Capsule switches/sliders/progress bars/buttons, Light (`#F0F1F2`/`#FFFFFF`) &amp; OLED Dark (`#000000`/`#1A1A1A`) modes, and **8 Official COUI 17 Accent Colors**; added **In-App GitHub Auto-Updater** (`GitHubSyncHelper.java` + `MediaBridgeProvider.java` `/update_apk`) with automatic release notifications, changelog preview, direct in-app APK download with live progress &amp; validation, and one-tap package installation; migrated to a permanent release signing key (`keystore/aboutphone.keystore`) + standalone ARM64 `build.sh`.
- **v3.7.0** — Reorganized the entire app into **8 clean Collapsible iOS Accordion Drawers** (zero endless scrolling! Tap any section to smoothly expand with live `ON` / `100%` badges, rotating chevrons, auto-collapse focus, and auto-scroll) + integrated **Fake Maximum Battery Capacity (`50%–100%`)** for `com.iqoo.powersaving` via a 3-layer obfuscation-proof **`BatteryHealthHook`** (automatically clears *"Low battery capacity — visit service center"* when `>= 80%`, adds `com.iqoo.powersaving` to `xposed_scope`, and includes a live Battery Health preview + 1-tap `100%` preset &amp; Force Stop button).
- **v3.5.0** — Added full **Simplified Chinese (`中文`)** and **Russian (`Русский`)** localization (`AppStrings.java`, 100% coverage) alongside **English** and **Tiếng Việt**, covering `MainActivity`, `AboutPhoneLivePreview`, and `MediaEditorDialog`, with a redesigned full-width 4-language iOS Segmented Switcher (**`English | Tiếng Việt | 中文 | Русский`**).
- **v3.4.0** — Added **Independent Account Name RGB LED** and **Seamless Grouped Menu Card RGB Borders** for the **Vivo Account Page (`com.bbk.account`)**! Customize your display name under the avatar with 4 palettes (*Rainbow / Cyber / Fire / White*), speed (`1x–10x`), and glow (`0–100%`), plus wrap every grouped menu card in a glowing 60fps flowing RGB neon border synchronized across stacked rows via a single `SharedBorderClock` (works with Glass Blur both ON and OFF) with live 60fps in-app miniature preview!
- **v3.3.0** — Upgraded **Vivo Account Frosted Glass Menu Cards (`com.bbk.account`)** with **Seamless Group-Aware Merging (`detectGroupPosition`)** and an **Independent `Enable Menu Card Blur` Switch**! Adjacent rows inside each section (*Profile + Security + Assets + Avatar*, *vivo Cloud + Find + Family Sharing*, *Device Management…*) automatically merge into ONE clean 20dp-rounded Frosted Glass card (`POS_TOP / POS_MIDDLE / POS_BOTTOM / POS_SINGLE`) with outer-only rim, aligned continuous RGB bloom, and whisper-thin `0.5dp` interior hairlines. Turning Blur OFF restores stock dark Vivo Account cards cleanly over your custom background.
- **v3.2.1** — Added **Vivo Account Page Background (`com.bbk.account`) &amp; Liquid / Frosted Glass Menu Card Blur (`VivoAccountPageHook`)**! Customize the full Vivo Account screen with **Solid Colors** (10 presets + custom R/G/B &amp; HEX) or **60fps Animated RGB Gradients** (*Rainbow / Neon / Fire / Aurora*), apply real-time **Frosted Glass Blur (`0–100%`)** + **Card Opacity (`15–100%`)** to all menu cards with `setBackgroundDrawable` lock &amp; `OnHierarchyChangeListener` so cards never flicker back to black during async `vivo Cloud` / `Find` updates or scrolling. Also fixed **OriginOS 6 vs OriginOS 7** detection (`targetSdkVersion >= 37` + live `com.android.settings` version readout) and added `com.bbk.account` to `xposed_scope`.
- **v3.0.0** — Added full **OriginOS 7 (`Settings 17.0` / Android 17)** support via a dedicated **`Os7Hook`** engine! Targets `origin_logo_image` (`about_phone_origin_os_img`), cleanly hides the stock `origin_logo_image_bg` ambient glow halo without shifting layout spacing, clears `VToolbar` &amp; `VBlurLinearLayout` top blur layers for seamless full-screen backgrounds, upgrades `DeviceSpecsHook` with exact Layer-0 `VivoDeviceInfoLayout` container IDs + `product_model` logo detection, and adds `account_title` / `summary_ex` support in `AccountCardHook`.
- **v2.9.0** — Added **Real-Time Live About Phone Preview (`AboutPhoneLivePreview`)** directly inside the app! Mirrors the real OriginOS Settings page (live Banner &amp; Background media, Corner Radius, Dark Scrim Dim, Info Card Opacity, Dual-Channel RGB / Dual-PNG Logo &amp; 6/6 Specs with red bars) updating instantaneously on every slider/switch/keystroke, with **Pin Top** split-screen editing and **1:1 Fullscreen** inspection!
- **v2.8.0** — Upgraded **PNG Image Mode** to support **2 separate PNG slots** (1. Brand Logo PNG for `iQOO` + 2. Model Text PNG for `Z9 Turbo`) with live in-app preview, independent Brand &amp; Model RGB channels, and **OriginOS 5 full-color logo preservation** (fixes opaque custom theme logos turning white when Brand RGB is OFF).
- **v2.7.1** — **Separated Brand Logo RGB (`iQOO / vivo`) &amp; Model Text RGB (`Z9 Turbo`)** into two completely independent channels (dedicated switch, 4 palettes, speed &amp; glow for each) + added pixel-exact official **`iQOO`** brand logo &amp; real device model detection inside the live in-app preview.
- **v2.6.1** — Fixed top sticky navigation bar &amp; Crop editor header overlapping the Android 15 / 16 edge-to-edge status bar using dynamic `WindowInsets` (`statusBars` + `displayCutout` + `navigationBars`).
- **v2.6.0** — Complete **iOS 18 / 26 Dark Mode UI redesign** (`IosWidgets.java`): OLED `#000000` grouped layout, `#1C1C1E` cards with `0.5dp` hairlines, collapsing Large Title bar with quick **Apply** button, custom animated green `IosSwitch`, slim `IosSlider`, `IosSegmentedControl`, colorful squircle icons, and an **iOS Photos-style Crop &amp; Rotate** editor.
- **v2.5.6** — Renamed app &amp; branding to **About Phone** (`com.vivo.aboutphonevideo`), added **3-Layer Vivo Account Card RGB** (Background LED, 360° Border Ring, Account Name LED) with 0ms RAM restore &amp; single-card anti-duplicate lock, **Evolution X RGB Logo LED + Unified White Outline Wave**, **6/6 Custom Phone Specs**, and Vivo Dark Mode inversion bypass.
- **v2.2.1** — Instant 0ms RAM poster pre-warming, off-UI-thread async `MediaPlayer`, and flicker-free transitions on OriginOS 5 &amp; 6.
- **v2.1.0** — Added custom Photo picker + built-in full-screen **Crop &amp; Rotate** editor (`3×3` grid, zoom `1.0x–4.0x`, `±90°` rotation).
- **v2.0.1** — Unified OriginOS 5 &amp; OriginOS 6 auto-routing inside a single APK.
- **v1.0.0** — Initial OriginOS 6 looping video banner release.

</details>

<details>
<summary><b>📁 Project Structure (21 Clean Java Modules)</b></summary>

```text
About-Phone/
├── .github/
│   ├── assets/
│   │   ├── banner-v370.svg                # Animated iOS Dark OLED banner (v3.7.0)
│   │   ├── preview-v370.svg               # Animated 3-iPhone Drawers, Glass & Battery showcase
│   │   ├── banner-v350.svg                # v3.5.0 banner archive
│   │   └── preview-v350.svg               # v3.5.0 showcase archive
│   └── ISSUE_TEMPLATE/                    # Bug Report & Feature Request forms
├── docs/
│   └── index.html                         # Interactive GitHub Pages showcase (EN/VI)
├── app/src/main/
│   ├── AndroidManifest.xml                # Xposed metadata, MainActivity & MediaBridgeProvider
│   ├── assets/xposed_init                 # HookEntry entry point
│   ├── res/values/arrays.xml              # Recommended xposed_scope (settings + bbk.account + powersaving)
│   └── java/com/vivo/aboutphonevideo/
│       ├── AboutPhoneLivePreview.java     # Real-time in-app OriginOS About Phone live simulator
│       ├── AppStrings.java                # 4-language localization dictionary (EN / VI / 中文 / RU)
│       ├── BatteryHealthHook.java         # 3-layer Maximum Battery Capacity spoofer (com.iqoo.powersaving)
│       ├── CouiSquircle.java              # Lamé G2 Squircle & Oplus Soft Capsule geometry engine
│       ├── CouiWidgets.java               # COUI 17 Switch, Slider, ProgressBar, SegmentedControl & 8 Accent Palettes
│       ├── GitHubSyncHelper.java          # Live @huyzxr GitHub avatar + In-App Release Checker & APK Downloader
│       ├── MainActivity.java              # COUI 17 Collapsing Header, 8 Drawers, Live Previews & In-App Updater
│       ├── MediaEditorDialog.java         # COUI 17 Crop (Zoom/Pan) & Rotate editor
│       ├── AccountCardHook.java           # 3-layer Settings Vivo Account Card RGB engine
│       ├── VivoAccountPageHook.java       # Vivo Account (com.bbk.account) Solid/RGB BG & Frosted Glass Blur
│       ├── ConfigCache.java               # RAM config + 0ms poster pre-warming pool
│       ├── ConfigStore.java               # SharedPreferences, media, specs, logo, RGB & glass blur state
│       ├── DeviceSpecsHook.java           # 6/6 phone specs + device logo/title engine
│       ├── HookEntry.java                 # Self-hook, Settings (OS5/OS6/OS7) & com.bbk.account router
│       ├── ImageSurfaceView.java          # Instant RAM-cached ImageView with Matrix transform
│       ├── MediaBridgeProvider.java       # Cross-process config, media, poster & logo bridge
│       ├── MediaHostView.java             # Flicker-free video host with poster cross-fade
│       ├── Os5Hook.java                   # Dedicated OriginOS 5 hook (ThemeDeviceFragmentRom15)
│       ├── Os6Hook.java                   # Dedicated OriginOS 6 hook (VivoAboutPhoneFragment)
│       ├── Os7Hook.java                   # Dedicated OriginOS 7 hook (origin_logo_image & VToolbar blur)
│       ├── RgbLogoEffect.java             # Evolution X RGB + unified white outline + Dark Mode bypass
│       ├── TransformMath.java             # Shared crop/rotate/zoom matrix math
│       └── VideoSurfaceView.java          # Opaque async MediaPlayer TextureView
├── release/
│   └── AboutPhone_v3.8.0_OS5_OS6_OS7_huyzxr.apk
├── build.sh
└── README.md
```

</details>

<details>
<summary><b>❓ Troubleshooting &amp; FAQ</b></summary>

- **Module shows "Not Active" inside the app?**
  Make sure **About Phone** is toggled ON in LSPosed Manager, check **System Settings** (`com.android.settings`), and reopen the app (or reboot once after first install).
- **Changes don't appear immediately in Settings?**
  Tap **Force Stop Settings** (or **Apply** in the top-right navigation bar) so `com.android.settings` reloads fresh config and RAM posters.
- **Colors look inverted in Vivo Dark Mode?**
  About Phone automatically disables Vivo Night Mode &amp; Force Dark on its iOS UI, RGB logo, and Account Card views — make sure you're running **v2.6.0** or newer.

</details>

---

<a name="-tiếng-việt"></a>

## 🇻🇳 Tiếng Việt

**About Phone** là mô-đun **LSPosed** tất cả trong một mang giao diện **iOS 18 / 26 Dark Mode** dành cho **OriginOS 5, OriginOS 6 và OriginOS 7** (Vivo / iQOO), giúp làm mới toàn diện trang **Cài đặt** và **Giới thiệu về điện thoại**: chèn **Video/Ảnh lặp 0ms** có trình **Cắt &amp; Xoay chuẩn Ảnh iOS**, **Xem trước trực tiếp theo thời gian thực**, tùy chỉnh **6/6 thông số phần cứng**, chạy **Logo LED RGB kiểu Evolution X + sóng viền LED trắng đồng bộ**, và trang trí **Thẻ Tài khoản vivo 3 lớp LED RGB độc lập** ngay trên trang chủ Cài đặt.

### ✨ Tính năng nổi bật (v3.8.0)
- **🎨 Giao diện hoàn toàn mới theo phong cách ColorOS 17 / COUI 17 (Mới ở v3.8.0):** Thiết kế lại toàn bộ app theo hệ thống **COUI 17** chuẩn bo góc siêu elip G2 (`CouiSquircle`), công tắc/thanh trượt/nút bấm viên nang Oplus Soft Capsule, hỗ trợ **Chế độ Sáng (`#F0F1F2` / `#FFFFFF`) &amp; Tối OLED (`#000000` / `#1A1A1A`)**, cùng **8 màu nhấn COUI 17** đổi tức thì trong 1 chạm!
- **🚀 Thông báo &amp; Tải/Cài cập nhật GitHub trực tiếp ngay trong app (Mới ở v3.8.0):** Mỗi khi có bản phát hành mới trên GitHub, app tự động hiện **banner thông báo &amp; hộp thoại chi tiết cập nhật**, cho phép **tải APK trực tiếp ngay trong app** với thanh tiến trình mượt mà và **mở thẳng trình cài đặt hệ thống** mà không cần ra trình duyệt.
- **🔑 Chữ ký phát hành cố định (Lưu ý cài lại 1 lần ở v3.8.0):** Từ bản `v3.8.0` app chuyển sang chữ ký release cố định lâu dài — nếu đang dùng `v3.7.0` trở xuống vui lòng **gỡ bản cũ 1 lần duy nhất** trước khi cài `v3.8.0` (từ `v3.8.0` trở đi sẽ cập nhật đè mượt mà trực tiếp ngay trong app).
- **📂 Giao diện sắp xếp theo 8 Ngăn gấp gọn (Drawers):** Toàn bộ chức năng được chia thành **8 ngăn đóng/mở gọn gàng** (*Xem trước trực tiếp, Ảnh/Video Giới thiệu, Logo &amp; LED, Thông số 6/6, Thẻ Tài khoản Cài đặt, Trang Tài khoản vivo, Sức khỏe pin &amp; sạc, Hướng dẫn*), có nhãn trạng thái trực tiếp (`BẬT` / `100%`), chạm ngăn nào tự mở ngăn đó và tự thu gọn ngăn cũ cực kỳ tiện tay!
- **🔋 Giả lập dung lượng pin tối đa (`50%–100%`) trong Sức khỏe pin và sạc (Mới ở v3.7.0):** Hook 3 lớp chống đổi tên mã vào `com.iqoo.powersaving`, đổi `%` pin tối đa về `100%` (hoặc bất kỳ mức nào bạn chọn) và **tự động xóa sạch dòng cảnh báo *"Dung lượng pin thấp... Xem các trung tâm dịch vụ"*** khi chọn mức `>= 80%`!
- **🌐 Hỗ trợ đầy đủ 4 ngôn ngữ (`English` • `Tiếng Việt` • `中文` • `Русский`):** Dịch chuẩn xác 100% (208/208 chuỗi giao diện) cho toàn bộ ứng dụng, trình Xem trước trực tiếp và trình Cắt &amp; Xoay, chuyển đổi tức thì ngay đầu app.
- **🧊 Màu nền, Kính mờ Blur, Tên LED RGB &amp; Viền bảng RGB cho trang Tài khoản vivo (`com.bbk.account`):** Tùy biến toàn màn hình trang **Tài khoản vivo** với **Màu đơn** (10 màu mẫu + R/G/B &amp; `#RRGGBB`) hoặc **RGB Động 60fps** (*Cầu vồng / Neon / Lửa / Cực quang*), tự động **gộp liền mạch từng nhóm thẻ menu thành 1 khối bo tròn 20dp chuẩn gốc**, kèm **công tắc Blur riêng**, **Màu LED RGB cho tên tài khoản** (*Cầu vồng / Neon / Lửa / Trắng*, tốc độ &amp; độ sáng riêng) và **Viền LED RGB neon chạy liền mạch quanh khung ngoài từng khối bảng** (hoạt động kể cả khi bật hoặc tắt Blur) cùng khung xem trước 60fps trực tiếp!
- **🆕 Hỗ trợ đầy đủ OriginOS 5, OriginOS 6 &amp; OriginOS 7 (`Settings 15/16/17`):** Tự nhận diện chính xác từng phiên bản ROM (đã fix tuyệt đối nhầm OS6/OS7), chạy engine hook tách biệt hoàn toàn (`Os5Hook`, `Os6Hook`, `Os7Hook`) trong 1 APK duy nhất.
- **📱 Màn hình xem trước Giới thiệu điện thoại theo thời gian thực:** Mô phỏng chuẩn giao diện Cài đặt OriginOS ngay trong app (hiển thị thật Video/Ảnh thẻ &amp; nền, bo góc, độ tối, Logo RGB / 2 ảnh PNG và đủ 6/6 thông số vạch đỏ), tự cập nhật từng khung hình khi kéo thanh trượt hay gõ chữ; hỗ trợ nút **Ghim đầu trang** để vừa cuộn vừa chỉnh và **Phóng to toàn màn hình 1:1**.
- **🍎 Giao diện iOS Dark Mode (`v2.6+`):** Nền đen OLED `#000000`, nhóm thẻ Inset Grouped `#1C1C1E` có kẻ chỉ mảnh `0.5dp`, thanh tiêu đề lớn **About Phone** tự thu gọn mượt dưới thanh trạng thái kèm nút **Áp dụng** nhanh ở góc phải, toàn bộ **Công tắc xanh iOS**, **Thanh trượt mảnh**, **Thanh chuyển mục Segmented**, **Icon ô vuông bo góc nhiều màu** và trình **Cắt &amp; Xoay chuẩn Ảnh iOS**.
- **✨ Tách riêng RGB &amp; chọn 2 ảnh PNG cho Logo hãng (`iQOO`) và Chữ kế bên (`Z9 Turbo`):** Chế độ Chữ (hiển thị đúng vector `iQOO` gốc, giữ nguyên ảnh màu theme trên OS5 khi tắt RGB) và **Chế độ Ảnh PNG 2 ô riêng biệt** (1. Ảnh Logo hãng + 2. Ảnh Chữ kế bên) có khung xem trước trực tiếp, chỉnh độc lập 4 bảng màu, tốc độ &amp; độ sáng cho từng bên kèm **sóng viền LED trắng chạy đồng bộ**.
- **🌈 Thẻ Tài khoản vivo RGB 3 lớp độc lập (Trang chủ Cài đặt):** Tách riêng **1. LED nền thẻ**, **2. Viền LED xoay 360°** và **3. LED tên tài khoản** — mỗi lớp có công tắc riêng, 4 bảng màu (*Cầu vồng / Neon / Lửa / Trắng*), thanh tốc độ &amp; độ phát sáng cùng khung xem trước trực tiếp. Khôi phục tức thì 0ms không nhấp nháy, giữ nguyên khi lướt, ra đa nhiệm hay vào Tài khoản vivo rồi quay lại.
- **📱 Tùy chỉnh thông số điện thoại (6/6 mục):** Đổi đầy đủ **Bộ xử lý**, **RAM**, **Bộ nhớ điện thoại**, **Nén lưu trữ**, **Chip** và **Dung lượng pin** trên cả OriginOS 5, 6 &amp; 7, kèm nút khôi phục gốc 1 chạm.
- **🎬 Video / Ảnh Thẻ &amp; Hình nền toàn màn hình + Cắt &amp; Xoay:** Chọn Video hoặc Ảnh từ thư viện, kéo/thu phóng (`1.00x–4.00x`) và xoay `±90°` theo lưới 3×3 trực tiếp, nạp poster khung hình đầu 0ms từ RAM không chớp đen.

### 🚀 Hướng dẫn cài đặt
1. Tải và cài đặt [`AboutPhone_v3.8.0_OS5_OS6_OS7_huyzxr.apk`](https://github.com/huyzxr/About-Phone/releases/download/v3.8.0/AboutPhone_v3.8.0_OS5_OS6_OS7_huyzxr.apk) *(nếu đang ở bản `v3.7.0` trở xuống hãy gỡ bản cũ trước 1 lần duy nhất do đổi sang chữ ký release cố định)* (hoặc dùng thử hiệu ứng trước tại [Trang Web Showcase](https://huyzxr.github.io/About-Phone/)).
2. Mở **LSPosed** → bật mô-đun **About Phone** → tích chọn **Cài đặt hệ thống** (`com.android.settings`), **Tài khoản vivo** (`com.bbk.account`) và **Pin / Tiết kiệm pin** (`com.iqoo.powersaving`).
3. Mở **About Phone**, chạm vào từng **ngăn chức năng** để chỉnh Video/Ảnh, 6/6 thông số, Logo LED RGB, Thẻ &amp; Trang Tài khoản vivo RGB/Blur hoặc **Giả lập dung lượng pin tối đa 100%**.
4. Nhấn **Áp dụng** ở góc trên phải (tự buộc dừng cả Cài đặt, Tài khoản vivo &amp; ứng dụng Pin cùng lúc) rồi mở lại để trải nghiệm ngay!

---

## 👨‍💻 Author

<div align="center">
  <a href="https://github.com/huyzxr">
    <img src="https://img.shields.io/badge/GitHub-@huyzxr-1C1C1E?style=for-the-badge&logo=github&logoColor=white" alt="GitHub huyzxr" />
  </a>
  <br/><br/>
  <sub>Maintained &amp; crafted with ❤️ by <a href="https://github.com/huyzxr"><b>@huyzxr</b></a> • Licensed under MIT</sub>
</div>
