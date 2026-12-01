<div align="center">

<img src=".github/assets/banner.svg" width="100%" alt="About Phone Video Banner" />

<br/>

[![Android](https://img.shields.io/badge/Android-9.0%2B%20(API%2028%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com/)
[![OriginOS](https://img.shields.io/badge/OriginOS-6-4E8CFF?style=for-the-badge)](#)
[![LSPosed](https://img.shields.io/badge/LSPosed-API%2082%2B-8B6BFF?style=for-the-badge)](https://github.com/LSPosed/LSPosed)
[![Version](https://img.shields.io/badge/Version-v1.0.0-0A0F1F?style=for-the-badge)](#download)
[![Languages](https://img.shields.io/badge/UI-English%20%7C%20Ti%E1%BA%BFng%20Vi%E1%BB%87t-1CC6D6?style=for-the-badge)](#preview)

<p align="center">
  <b>🇬🇧 English</b> &nbsp;|&nbsp; <a href="#-tiếng-việt"><b>🇻🇳 Tiếng Việt</b></a>
</p>

<p align="center">
  A lightweight <b>LSPosed module</b> for <b>OriginOS 6</b> that replaces the <b>About Phone</b> banner image with a looping video and plays a full-screen ambient video background with translucent Liquid Glass info cards.
</p>

<p align="center">
  <a href="https://github.com/huyzxr/About-Phone-Video/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v1.0.0_(69_KB)-4E8CFF?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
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
  <img src=".github/assets/preview.svg" width="92%" alt="About Phone Video English and Vietnamese UI Preview" />
  <br/>
  <sub><i>Instant in-app language switcher: <b>English</b> (Default) &amp; <b>Tiếng Việt</b> — Liquid Glass dark theme</i></sub>
</div>

---

## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🎬 About Phone Image Video</h3>
      <ul>
        <li>Replaces the stock <code>about_phone_origin_os_rom16</code> banner with any looping video.</li>
        <li>Independent <b>Enable / Disable</b> toggle.</li>
        <li><b>Mute toggle</b> &amp; fine-grained <b>Volume</b> control (0–100%).</li>
        <li>Adjustable <b>Corner radius</b> (0–36 dp) to match OriginOS card styling.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🌌 Full-Screen Background Video</h3>
      <ul>
        <li>Plays a smooth looping video behind the entire <b>About phone</b> page.</li>
        <li>Independent <b>Mute</b> &amp; <b>Volume</b> controls (0–100%).</li>
        <li><b>Dark scrim dim</b> slider (0–85%) for crisp readability on bright videos.</li>
        <li><b>Info card opacity</b> slider (0–100%) for frosted glass cards.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🌐 Built-in Bilingual UI</h3>
      <ul>
        <li>Defaults to <b>English</b>, with a one-tap glass pill switcher between <b>English</b> and <b>Tiếng Việt</b>.</li>
        <li>Retains the original <b>About Phone Video</b> branding across all languages.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>⚡ Lightweight &amp; Clean Architecture</h3>
      <ul>
        <li>Zero external UI libraries — pure Android SDK (~69 KB APK).</li>
        <li>Streams local video files safely into <code>com.android.settings</code> via <code>MediaBridgeProvider</code>.</li>
      </ul>
    </td>
  </tr>
</table>

---

<a name="download"></a>

## 🚀 Installation & Usage

1. **Download** [`AboutPhoneVideo_v1.0.0_huyzxr.apk`](release/AboutPhoneVideo_v1.0.0_huyzxr.apk) (or from the **Releases** tab) and install it.
2. Open **LSPosed Manager** → **Modules** → enable **About Phone Video**.
3. Select **System Settings** (`com.android.settings`) in the module scope.
4. Open **About Phone Video**, choose your language (**English** / **Tiếng Việt**), and pick your **Card Video** and/or **Background Video**.
5. **Force stop Settings** (`com.android.settings`), then open **Settings → About phone** to apply.

### ⚙️ Recommended Settings

| Setting | Default | Recommended | Notes |
| :--- | :---: | :---: | :--- |
| **Card volume** | `60%` | `0%` (Muted) | Clean, distraction-free system page |
| **Corner radius** | `18 dp` | `18–24 dp` | Matches OriginOS 6 banner corners |
| **Dark scrim dim** | `35%` | `30–45%` | Improves text contrast on bright clips |
| **Info card opacity** | `75%` | `65–80%` | Balanced translucent glass effect |

---

## 📁 Project Structure

```text
About-Phone-Video/
├── .github/assets/
│   ├── banner.svg                 # Custom Liquid Glass repository banner
│   └── preview.svg                # Bilingual UI preview mockup
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml    # Xposed metadata, Activity & ContentProvider
│       ├── assets/xposed_init     # Hook entry point
│       ├── java/com/vivo/aboutphonevideo/
│       │   ├── ConfigStore.java          # SharedPreferences & video file storage
│       │   ├── HookEntry.java            # Xposed hooks for VivoAboutPhoneFragment
│       │   ├── MainActivity.java         # Liquid Glass UI + EN/VI switcher + About card
│       │   ├── MediaBridgeProvider.java  # Cross-process config & video FD bridge
│       │   └── VideoSurfaceView.java     # Looping MediaPlayer TextureView surface
│       └── res/                   # Adaptive icon & xposed_scope array
├── release/
│   └── AboutPhoneVideo_v1.0.0_huyzxr.apk
└── README.md
```

---

<a name="-tiếng-việt"></a>

## 🇻🇳 Tiếng Việt

**About Phone Video** là mô-đun **LSPosed** gọn nhẹ dành cho **OriginOS 6**, giúp thay thế ảnh biểu ngữ mặc định trong mục **Cài đặt → Giới thiệu về điện thoại** bằng video lặp lại và thêm hình nền video toàn màn hình kết hợp thẻ kính mờ.

### ✨ Tính năng chính
- **Video ảnh thẻ (Card Video):** Thay ảnh `about_phone_origin_os_rom16` mặc định bằng video lặp lại, hỗ trợ bật/tắt, tắt tiếng, âm lượng (`0–100%`) và bo góc (`0–36 dp`).
- **Video nền toàn màn hình (Background Video):** Phát video lặp lại phía sau trang *Giới thiệu về điện thoại*, tùy chỉnh độ tối lớp phủ nền (`0–85%`) và độ mờ thẻ thông tin (`0–100%`).
- **Song ngữ tích hợp sẵn:** Ngôn ngữ gốc là **English**, có thanh chuyển nhanh **English / Tiếng Việt** ngay đầu ứng dụng.
- **Nhẹ & mượt:** Chỉ ~69 KB, giao diện **Liquid Glass** tối giản, có mục **Giới thiệu ứng dụng** tích hợp sẵn liên kết GitHub.

### 🚀 Hướng dẫn cài đặt
1. Tải và cài đặt [`AboutPhoneVideo_v1.0.0_huyzxr.apk`](release/AboutPhoneVideo_v1.0.0_huyzxr.apk).
2. Mở **LSPosed** → bật mô-đun **About Phone Video** → tích chọn **Cài đặt hệ thống** (`com.android.settings`).
3. Mở **About Phone Video**, chọn **Video ảnh thẻ** và/hoặc **Video nền**.
4. **Buộc dừng Cài đặt** rồi mở **Cài đặt → Giới thiệu về điện thoại** để xem kết quả.

---

## 👨‍💻 Author & Credits

<div align="center">
  <a href="https://github.com/huyzxr">
    <img src="https://img.shields.io/badge/GitHub-huyzxr-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub huyzxr" />
  </a>
  <br/><br/>
  <sub>Maintained &amp; localized by <a href="https://github.com/huyzxr"><b>huyzxr</b></a> • Companion module for Vivo Tool (OriginOS 6)</sub>
</div>
