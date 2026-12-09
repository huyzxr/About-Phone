<div align="center">

<img src=".github/assets/banner-v256.svg" width="100%" alt="About Phone Banner" />

<br/>

[![Android](https://img.shields.io/badge/Android-9.0%2B%20(API%2028%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com/)
[![OriginOS](https://img.shields.io/badge/OriginOS-5%20%26%206-4E8CFF?style=for-the-badge)](#)
[![LSPosed](https://img.shields.io/badge/LSPosed-API%2082%2B-8B6BFF?style=for-the-badge)](https://github.com/LSPosed/LSPosed)
[![Version](https://img.shields.io/badge/Version-v2.5.6-0A0F1F?style=for-the-badge)](#download)
[![Languages](https://img.shields.io/badge/UI-English%20%7C%20Ti%E1%BA%BFng%20Vi%E1%BB%87t-1CC6D6?style=for-the-badge)](#preview)

<p align="center">
  <b>🇬🇧 English</b> &nbsp;|&nbsp; <a href="#-tiếng-việt"><b>🇻🇳 Tiếng Việt</b></a>
</p>

<p align="center">
  An all-in-one unified <b>LSPosed module</b> for <b>OriginOS 5 &amp; OriginOS 6</b> that transforms your <b>Settings &amp; About Phone</b> experience — custom <b>looping Videos &amp; Photos</b> with <b>Crop &amp; Rotate</b>, <b>6/6 Custom Phone Specs</b>, <b>Evolution X RGB Logo LED + Unified White Outline Wave</b>, and a <b>3-Layer RGB Vivo Account Card</b> right on the Settings homepage.
</p>

<p align="center">
  <a href="https://github.com/huyzxr/About-Phone-Video/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v2.5.6_(OS5_%26_OS6)-4E8CFF?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
  </a>
  &nbsp;
  <a href="https://github.com/huyzxr/About-Phone-Video/releases">
    <img src="https://img.shields.io/badge/GitHub-Releases-8B6BFF?style=for-the-badge&logo=github&logoColor=white" alt="GitHub Releases" />
  </a>
  &nbsp;
  <a href="https://github.com/huyzxr">
    <img src="https://img.shields.io/badge/Author-huyzxr-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub huyzxr" />
  </a>
</p>

</div>

---

<a name="preview"></a>

## 🖼️ UI Preview

<div align="center">
  <img src=".github/assets/preview-v256.svg" width="100%" alt="About Phone v2.5.6 UI Preview — Media & Status, RGB Logo & 3-Layer Account Card RGB, Custom Phone Specs" />
  <br/>
  <sub><i>English Main UI • <b>Evolution X RGB Logo LED &amp; 3-Layer Account Card RGB</b> • 6/6 Custom Phone Specs (Tiếng Việt)</i></sub>
</div>

---

## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🌈 3-Layer Vivo Account Card RGB (Settings Homepage)</h3>
      <ul>
        <li>Lights up your <b>Vivo Account card</b> directly on the main Settings page with <b>3 completely independent LED layers</b>:</li>
        <li><b>1. Card Background LED</b>, <b>2. Card Border LED</b> (360° rotating neon ring), and <b>3. Account Name LED</b> — each with its own switch, 4 palettes (<i>Rainbow / Cyber Neon / Fire Gold / White Glow</i>), Speed, and Glow/Opacity sliders + live in-app preview.</li>
        <li><b>Rock-solid persistence:</b> Zero-blink 0ms RAM restore, survives scrolling down/up, Recents/Multitasking, and returning from Vivo Account without duplicate layers.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>✨ Device Logo &amp; Evolution X RGB LED</h3>
      <ul>
        <li>Customize your device logo &amp; model title (e.g. <code>iQOO Z9 Turbo</code>) in <b>Text Mode</b> (with optional <i>Hide stock brand icon</i>) or <b>Transparent PNG Image Mode</b>.</li>
        <li><b>Evolution X RGB Fill</b> (Rainbow, Cyber Neon, Fire Gold, Transparent Hollow) + <b>Independent White LED Outline Wave</b> synced seamlessly across both brand logo &amp; model text.</li>
        <li>Separate <b>Speed</b> &amp; <b>Glow</b> sliders for Logo vs Outline, automatic stock alignment preservation, and Vivo Dark Mode color-inversion bypass.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>📱 Custom Phone Specifications (6/6 Fields)</h3>
      <ul>
        <li>Customize all 6 hardware spec rows on <b>OriginOS 5 &amp; OriginOS 6</b>: <b>Processor</b>, <b>RAM</b>, <b>Phone Storage</b>, <b>Storage Compression</b>, <b>Chip</b>, and <b>Battery Capacity</b>.</li>
        <li>4-layer resilient text matching engine handles OriginOS 6's multi-line &amp; dynamic layouts with instant 1-tap reset to stock values.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🖼️ Video &amp; Photo + Real-Time Crop &amp; Rotate</h3>
      <ul>
        <li>Pick a looping <b>Video</b> or custom <b>Photo</b> for both the <b>About Phone Banner</b> and <b>Full-Screen Background</b>.</li>
        <li>Built-in full-screen editor with <b>3×3 grid</b>, <b>1-finger pan</b>, <b>pinch/slider zoom</b> (<code>1.00x–4.00x</code>), and instant <b>±90° rotation</b> via lossless real-time Matrix transforms.</li>
        <li><b>0ms RAM poster pre-warming</b> &amp; off-UI <code>MediaPlayer</code> loading eliminate black flashes and stutter on 120Hz displays.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🔀 Unified OriginOS 5 &amp; 6 Architecture</h3>
      <ul>
        <li>Auto-detects ROM architecture inside <code>com.android.settings</code> with dedicated isolated hook engines:</li>
        <li><b>OriginOS 5 (<code>Os5Hook</code>):</b> Targets <code>ThemeDeviceFragmentRom15</code> &amp; <code>vv_origin_ocean_card_view</code>.</li>
        <li><b>OriginOS 6 (<code>Os6Hook</code>):</b> Targets <code>VivoAboutPhoneFragment</code> &amp; <code>about_phone_origin_os_rom16</code>.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🟢 Live Module Status &amp; Bilingual Liquid Glass UI</h3>
      <ul>
        <li>Real-time <b>Module Active / Not Active</b> banner with detected OriginOS mode + balanced <b>Force Stop Settings</b> &amp; <b>Settings Info</b> buttons.</li>
        <li>Defaults to <b>English</b> with instant in-app switching to <b>Tiếng Việt</b>.</li>
        <li>Pure Android SDK build (~217 KB APK) — lightweight, fast, zero bloatware.</li>
      </ul>
    </td>
  </tr>
</table>

---

<a name="download"></a>

## 🚀 Installation & Usage

1. **Download** [`AboutPhone_v2.5.6_OS5_OS6_huyzxr.apk`](https://github.com/huyzxr/About-Phone-Video/releases/latest) (or from `release/`) and install it.
2. Open **LSPosed Manager** → **Modules** → enable **About Phone**.
3. Select **System Settings** (`com.android.settings`) in the module scope.
4. Open **About Phone**, verify the top card shows **Module Active**, then customize:
   - **Banner & Background**: Pick Video or Image, frame in **Crop & Rotate**, and save.
   - **Custom Phone Specs**: Enter any of the 6 hardware fields and tap **Save Specs**.
   - **Device Logo & RGB LED**: Customize text/PNG logo, pick an Evolution X RGB style, and toggle the White LED Outline Wave.
   - **Vivo Account Card RGB**: Enable and fine-tune Background LED, Border LED, and Account Name LED independently.
5. Tap **Force Stop Settings** at the top, then open **Settings** and **About phone** to see your changes live!

### ⚙️ Recommended Settings

| Setting | Default | Recommended | Notes |
| :--- | :---: | :---: | :--- |
| **Card volume** | `60%` | `0%` (Muted) | Clean, distraction-free system page |
| **Corner radius** | `18 dp` | `18–24 dp` | Matches OriginOS 5 & 6 banner corners |
| **Dark scrim dim** | `35%` | `30–45%` | Improves text contrast over bright media |
| **Account Card BG Opacity** | `55%` | `45–65%` | Keeps avatar & text crisp against neon glow |
| **Logo White Outline Glow** | `75%` | `70–90%` | Vivid Evolution X white shimmer wave |

---

## 📁 Project Structure

```text
About-Phone-Video/
├── .github/assets/
│   ├── banner-v256.svg              # Liquid Glass repository banner (v2.5.6)
│   └── preview-v256.svg             # 3-screen UI preview (Main + RGB Studio + Custom Specs)
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml      # Xposed metadata, Activity & ContentProvider
│       ├── assets/xposed_init       # Hook entry point
│       ├── java/com/vivo/aboutphonevideo/
│       │   ├── AccountCardHook.java       # 3-layer Settings Vivo Account Card RGB engine
│       │   ├── ConfigCache.java           # RAM config + poster pre-warming & IO pool
│       │   ├── ConfigStore.java           # SharedPreferences, media, specs, logo & RGB state
│       │   ├── DeviceSpecsHook.java       # 6/6 phone specs + device logo/title customization
│       │   ├── HookEntry.java             # Self-hook, AccountCardHook & OS5/OS6 auto-router
│       │   ├── ImageSurfaceView.java      # Instant RAM-cached ImageView with Matrix transform
│       │   ├── MainActivity.java          # Bilingual Liquid Glass UI + live RGB previews
│       │   ├── MediaBridgeProvider.java   # Cross-process config, media, poster & logo bridge
│       │   ├── MediaEditorDialog.java     # Full-screen Crop (Zoom/Pan) & Rotate editor
│       │   ├── MediaHostView.java         # Flicker-free video host with top poster cross-fade
│       │   ├── Os5Hook.java               # Dedicated OriginOS 5 hook (ThemeDeviceFragmentRom15)
│       │   ├── Os6Hook.java               # Dedicated OriginOS 6 hook (VivoAboutPhoneFragment)
│       │   ├── RgbLogoEffect.java         # Evolution X RGB + unified white outline + Dark Mode bypass
│       │   ├── TransformMath.java         # Shared crop/rotate/zoom matrix math
│       │   └── VideoSurfaceView.java      # Opaque async MediaPlayer TextureView (≥2 GPU frames)
│       └── res/                     # Adaptive icon & xposed_scope array
├── release/
│   └── AboutPhone_v2.5.6_OS5_OS6_huyzxr.apk
└── README.md
```

---

<a name="-tiếng-việt"></a>

## 🇻🇳 Tiếng Việt

**About Phone** là mô-đun **LSPosed** tất cả trong một dành cho **OriginOS 5 và OriginOS 6**, cho phép cá nhân hóa toàn diện trang **Cài đặt** và **Giới thiệu về điện thoại**: thay Video/Ảnh có trình **Cắt & Xoay**, tùy chỉnh **6/6 thông số phần cứng**, chạy **LED RGB kiểu Evolution X + viền LED trắng đồng bộ cho Logo máy**, và trang trí **ô Tài khoản vivo 3 lớp LED RGB độc lập** ngay trên trang chủ Cài đặt.

### ✨ Tính năng nổi bật (v2.5.6)
- **Thẻ Tài khoản vivo RGB 3 lớp độc lập (Trang chủ Cài đặt):** Tách riêng **1. LED nền thẻ**, **2. LED viền thẻ xoay 360°** và **3. LED tên tài khoản** — mỗi lớp tự chỉnh bật/tắt, 4 bảng màu (*Cầu vồng / Neon Tím / Lửa Vàng / Trắng sáng*), tốc độ và độ sáng kèm khung xem trước trực tiếp. Hiển thị tức thì không nhấp nháy, giữ nguyên khi lướt lên xuống, ra đa nhiệm hay vào Tài khoản vivo rồi quay lại.
- **Logo thiết bị & LED RGB kiểu Evolution X:** Hỗ trợ tùy chỉnh chữ/logo (ẩn icon hãng gốc hoặc chọn ảnh PNG trong suốt), giữ nguyên căn lề chuẩn OriginOS 6, chạy màu RGB kết hợp **viền LED trắng chạy đồng bộ** toàn bộ logo + tên máy, chỉnh riêng tốc độ & độ phát sáng, tự tắt Vivo Night Mode để không bị đảo màu đen.
- **Tùy chỉnh thông số điện thoại (6/6 mục):** Đổi đầy đủ **Bộ xử lý**, **RAM**, **Bộ nhớ điện thoại**, **Nén lưu trữ**, **Chip** và **Dung lượng pin** trên cả OriginOS 5 & 6, kèm nút khôi phục gốc 1 chạm.
- **Ảnh / Video Thẻ & Hình nền toàn màn hình + Cắt & Xoay:** Chọn Video hoặc Ảnh từ thư viện, kéo/thu phóng/xoay `±90°` thời gian thực với lưới 3×3, nạp poster khung hình đầu 0ms từ RAM không nhấp nháy.
- **Hỗ trợ gộp OriginOS 5 & 6 + Song ngữ EN/VI:** Tự nhận diện ROM, kiểm tra trạng thái mô-đun ngay đầu app kèm nút **Buộc dừng Cài đặt** & **Thông tin Cài đặt**.

### 🚀 Hướng dẫn cài đặt
1. Tải và cài đặt [`AboutPhone_v2.5.6_OS5_OS6_huyzxr.apk`](https://github.com/huyzxr/About-Phone-Video/releases/latest).
2. Mở **LSPosed** → bật mô-đun **About Phone** → tích chọn **Cài đặt hệ thống** (`com.android.settings`).
3. Mở **About Phone**, tùy chỉnh Video/Ảnh, thông số điện thoại, Logo LED RGB hoặc Thẻ Tài khoản vivo RGB theo ý thích.
4. Bấm nút **Buộc dừng Cài đặt** ở đầu app rồi mở lại **Cài đặt** để trải nghiệm ngay!

---

## 👨‍💻 Author & Credits

<div align="center">
  <a href="https://github.com/huyzxr">
    <img src="https://img.shields.io/badge/GitHub-huyzxr-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub huyzxr" />
  </a>
  <br/><br/>
  <sub>Maintained &amp; localized by <a href="https://github.com/huyzxr"><b>huyzxr</b></a> • All-in-one About Phone &amp; Settings RGB module for OriginOS 5 &amp; 6</sub>
</div>
