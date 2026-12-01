<div align="center">

<img src=".github/assets/banner-v21.svg" width="100%" alt="About Phone Video Banner" />

<br/>

[![Android](https://img.shields.io/badge/Android-9.0%2B%20(API%2028%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com/)
[![OriginOS](https://img.shields.io/badge/OriginOS-5%20%26%206-4E8CFF?style=for-the-badge)](#)
[![LSPosed](https://img.shields.io/badge/LSPosed-API%2082%2B-8B6BFF?style=for-the-badge)](https://github.com/LSPosed/LSPosed)
[![Version](https://img.shields.io/badge/Version-v2.1.0-0A0F1F?style=for-the-badge)](#download)
[![Languages](https://img.shields.io/badge/UI-English%20%7C%20Ti%E1%BA%BFng%20Vi%E1%BB%87t-1CC6D6?style=for-the-badge)](#preview)

<p align="center">
  <b>🇬🇧 English</b> &nbsp;|&nbsp; <a href="#-tiếng-việt"><b>🇻🇳 Tiếng Việt</b></a>
</p>

<p align="center">
  A lightweight unified <b>LSPosed module</b> for <b>OriginOS 5 &amp; OriginOS 6</b> that customizes your <b>About Phone</b> banner and full-screen background with <b>looping Videos or custom Images</b>, featuring a built-in real-time <b>Crop &amp; Rotate</b> editor.
</p>

<p align="center">
  <a href="https://github.com/huyzxr/About-Phone-Video/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v2.1.0_(OS5_%26_OS6)-4E8CFF?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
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
  <img src=".github/assets/preview-v21.svg" width="100%" alt="About Phone Video v2.1.0 English, Crop & Rotate Editor, and Vietnamese UI Preview" />
  <br/>
  <sub><i>English UI • Real-Time <b>Crop &amp; Rotate</b> Editor (Videos &amp; Photos) • Tiếng Việt UI</i></sub>
</div>

---

## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🖼️ Video &amp; Photo Support (Card + Background)</h3>
      <ul>
        <li>Pick either a <b>Video</b> or a <b>Photo/Image</b> for both the <b>About Phone Banner</b> and the <b>Full-Screen Background</b>.</li>
        <li>Automatic EXIF orientation fix &amp; safe high-resolution optimization (up to 2160px) for crisp visuals with low RAM footprint.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>✂️ Built-in Crop &amp; Rotate Editor</h3>
      <ul>
        <li>Interactive full-screen editor with <b>3×3 composition grid</b> matching exact card &amp; screen aspect ratios.</li>
        <li><b>1-finger drag</b> to pan, <b>2-finger pinch</b> or slider to zoom (<code>1.00x–4.00x</code>), and instant <b>±90° rotation</b>.</li>
        <li>Non-destructive real-time <b>Matrix transform</b> — zero quality loss and instant saving even for large videos.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🔀 Unified OriginOS 5 &amp; 6 Support</h3>
      <ul>
        <li>Automatically detects ROM architecture in <code>com.android.settings</code> with two isolated hook engines:</li>
        <li><b>OriginOS 5 (<code>Os5Hook</code>):</b> Targets <code>ThemeDeviceFragmentRom15</code> &amp; <code>vv_origin_ocean_card_view</code>.</li>
        <li><b>OriginOS 6 (<code>Os6Hook</code>):</b> Targets <code>VivoAboutPhoneFragment</code> &amp; <code>about_phone_origin_os_rom16</code>.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🟢 Live Module Status &amp; 1-Tap Force Stop</h3>
      <ul>
        <li>Real-time <b>Module Active / Not Active</b> status card at the top of the app with detected OriginOS version.</li>
        <li><b>Force Stop Settings</b> button (<code>su -c am force-stop com.android.settings</code>, with automatic fallback to Settings App Info).</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎛️ Fine-Grained Visual &amp; Audio Controls</h3>
      <ul>
        <li>Independent <b>Enable</b>, <b>Mute</b>, and <b>Volume</b> controls (0–100%) for Card and Background media.</li>
        <li><b>Corner radius</b> (0–36 dp), <b>Dark scrim dim</b> (0–85%), and <b>Info card opacity</b> (0–100%).</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🌐 Bilingual Liquid Glass UI</h3>
      <ul>
        <li>Defaults to <b>English</b> with an instant in-app switcher between <b>English</b> and <b>Tiếng Việt</b>.</li>
        <li>Pure Android SDK build (~105 KB APK), zero bloatware or heavy FFmpeg binaries.</li>
      </ul>
    </td>
  </tr>
</table>

---

<a name="download"></a>

## 🚀 Installation & Usage

1. **Download** [`AboutPhoneVideo_v2.1.0_OS5_OS6_huyzxr.apk`](https://github.com/huyzxr/About-Phone-Video/releases/latest) (or from `release/`) and install it.
2. Open **LSPosed Manager** → **Modules** → enable **About Phone Video**.
3. Select **System Settings** (`com.android.settings`) in the module scope.
4. Open **About Phone Video**, confirm the top card says **Module Active**, then tap **Pick Video** or **Pick Image**.
5. Frame & rotate your media in the **Crop & Rotate** editor and tap **Save**.
6. Tap **Force Stop Settings** at the top, then open **Settings → About phone** to enjoy!

### ⚙️ Recommended Settings

| Setting | Default | Recommended | Notes |
| :--- | :---: | :---: | :--- |
| **Card volume** | `60%` | `0%` (Muted) | Clean, distraction-free system page |
| **Corner radius** | `18 dp` | `18–24 dp` | Matches OriginOS 5 & 6 banner corners |
| **Dark scrim dim** | `35%` | `30–45%` | Improves text contrast on bright clips/photos |
| **Info card opacity** | `75%` | `65–80%` | Balanced translucent glass effect |

---

## 📁 Project Structure

```text
About-Phone-Video/
├── .github/assets/
│   ├── banner-v21.svg             # Custom Liquid Glass repository banner (v2.1.0)
│   └── preview-v21.svg            # 3-screen UI preview (EN + Crop/Rotate Editor + VI)
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml    # Xposed metadata, Activity & ContentProvider
│       ├── assets/xposed_init     # Hook entry point
│       ├── java/com/vivo/aboutphonevideo/
│       │   ├── ConfigStore.java          # SharedPreferences, media files & transform state
│       │   ├── HookEntry.java            # Self-hook + OriginOS 5 / 6 auto-router
│       │   ├── Os5Hook.java              # Dedicated OriginOS 5 hook (ThemeDeviceFragmentRom15)
│       │   ├── Os6Hook.java              # Dedicated OriginOS 6 hook (VivoAboutPhoneFragment)
│       │   ├── MainActivity.java         # Liquid Glass UI + Status + Force Stop + EN/VI
│       │   ├── MediaEditorDialog.java    # Full-screen Crop (Zoom/Pan) & Rotate editor
│       │   ├── MediaHostView.java        # Unified host for VideoSurfaceView & ImageSurfaceView
│       │   ├── VideoSurfaceView.java     # Looping MediaPlayer TextureView with Matrix transform
│       │   ├── ImageSurfaceView.java     # High-res ImageView with Matrix transform
│       │   ├── TransformMath.java        # Pixel-accurate shared crop/rotate/zoom matrix math
│       │   └── MediaBridgeProvider.java  # Cross-process config, video & image FD bridge
│       └── res/                   # Adaptive icon & xposed_scope array
├── release/
│   └── AboutPhoneVideo_v2.1.0_OS5_OS6_huyzxr.apk
└── README.md
```

---

<a name="-tiếng-việt"></a>

## 🇻🇳 Tiếng Việt

**About Phone Video** là mô-đun **LSPosed** gọn nhẹ hỗ trợ **cả OriginOS 5 và OriginOS 6** trong cùng một file APK, cho phép tùy biến ảnh biểu ngữ và hình nền toàn màn hình trong **Cài đặt → Giới thiệu về điện thoại** bằng **Video lặp lại hoặc Ảnh tùy chỉnh**, tích hợp sẵn trình **Cắt & Xoay** thời gian thực.

### ✨ Tính năng nổi bật
- **Hỗ trợ cả Ảnh & Video cho Thẻ và Hình nền:** Chọn Video hoặc Ảnh từ thư viện cho cả 2 mục; tự động chuẩn hóa chiều EXIF và tối ưu dung lượng ảnh.
- **Trình Cắt & Xoay trực quan (`Crop & Rotate` / `Cắt & Xoay`):** Kéo 1 ngón căn vị trí, chụm 2 ngón hoặc dùng thanh trượt thu phóng (`1.00x–4.00x`), xoay `±90°`, xem trước trực tiếp đúng tỷ lệ kèm lưới 3×3 — lưu tức thì cho cả video nặng mà không giảm chất lượng.
- **Hỗ trợ cả OriginOS 5 & OriginOS 6 tự động:** 2 engine độc lập (`Os5Hook` & `Os6Hook`), giữ nguyên chuẩn lề giao diện.
- **Kiểm tra trạng thái kích hoạt & Buộc dừng Cài đặt 1 chạm:** Thẻ xanh/đỏ ngay đầu app kèm nút **Buộc dừng Cài đặt** bằng Root (hoặc tự mở Thông tin Cài đặt).
- **Song ngữ tích hợp sẵn:** Mặc định **English**, nút chuyển nhanh **English / Tiếng Việt** ngay đầu ứng dụng.

### 🚀 Hướng dẫn cài đặt
1. Tải và cài đặt [`AboutPhoneVideo_v2.1.0_OS5_OS6_huyzxr.apk`](https://github.com/huyzxr/About-Phone-Video/releases/latest).
2. Mở **LSPosed** → bật mô-đun **About Phone Video** → tích chọn **Cài đặt hệ thống** (`com.android.settings`).
3. Mở **About Phone Video**, chọn **Video** hoặc **Ảnh**, căn chỉnh trong trình **Cắt & Xoay** rồi bấm **Lưu thay đổi**.
4. Nhấn nút **Buộc dừng Cài đặt** ở đầu app, sau đó mở **Cài đặt → Giới thiệu về điện thoại** để xem kết quả.

---

## 👨‍💻 Author & Credits

<div align="center">
  <a href="https://github.com/huyzxr">
    <img src="https://img.shields.io/badge/GitHub-huyzxr-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub huyzxr" />
  </a>
  <br/><br/>
  <sub>Maintained &amp; localized by <a href="https://github.com/huyzxr"><b>huyzxr</b></a> • Companion module for Vivo Tool (OriginOS 5 &amp; 6)</sub>
</div>
