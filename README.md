<div align="center">

<img src=".github/assets/banner-v2.svg" width="100%" alt="About Phone Video Banner" />

<br/>

[![Android](https://img.shields.io/badge/Android-9.0%2B%20(API%2028%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com/)
[![OriginOS](https://img.shields.io/badge/OriginOS-5%20%26%206-4E8CFF?style=for-the-badge)](#)
[![LSPosed](https://img.shields.io/badge/LSPosed-API%2082%2B-8B6BFF?style=for-the-badge)](https://github.com/LSPosed/LSPosed)
[![Version](https://img.shields.io/badge/Version-v2.0.1-0A0F1F?style=for-the-badge)](#download)
[![Languages](https://img.shields.io/badge/UI-English%20%7C%20Ti%E1%BA%BFng%20Vi%E1%BB%87t-1CC6D6?style=for-the-badge)](#preview)

<p align="center">
  <b>🇬🇧 English</b> &nbsp;|&nbsp; <a href="#-tiếng-việt"><b>🇻🇳 Tiếng Việt</b></a>
</p>

<p align="center">
  A lightweight unified <b>LSPosed module</b> for <b>OriginOS 5 &amp; OriginOS 6</b> that replaces the <b>About Phone</b> banner image with a looping video and plays a full-screen ambient video background with translucent Liquid Glass styling.
</p>

<p align="center">
  <a href="https://github.com/huyzxr/About-Phone-Video/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v2.0.1_(OS5_%26_OS6)-4E8CFF?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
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
  <img src=".github/assets/preview-v2.svg" width="92%" alt="About Phone Video English and Vietnamese UI Preview" />
  <br/>
  <sub><i>Live LSPosed module status card, 1-tap Force Stop Settings, and instant <b>English</b> / <b>Tiếng Việt</b> switcher</i></sub>
</div>

---

## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🔀 Unified OriginOS 5 &amp; 6 Support</h3>
      <ul>
        <li>Automatically detects ROM architecture inside <code>com.android.settings</code> with strictly isolated engines:</li>
        <li><b>OriginOS 5:</b> Dedicated <code>Os5Hook</code> targeting <code>ThemeDeviceFragmentRom15</code> &amp; <code>vv_origin_ocean_card_view</code>.</li>
        <li><b>OriginOS 6:</b> Preserved <code>Os6Hook</code> targeting <code>VivoAboutPhoneFragment</code> &amp; <code>about_phone_origin_os_rom16</code>.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🟢 Live Module Status &amp; 1-Tap Apply</h3>
      <ul>
        <li>Built-in <b>Module Active / Not Active</b> status card right at the top of the app (with detected OriginOS version).</li>
        <li><b>Force Stop Settings</b> button (uses Root <code>su -c am force-stop com.android.settings</code>, with automatic fallback to Settings App Info).</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎬 About Phone Image Video</h3>
      <ul>
        <li>Replaces the stock OriginOS 5 / 6 banner with any looping video.</li>
        <li>Independent <b>Enable / Disable</b> toggle, <b>Mute</b>, <b>Volume</b> (0–100%), and <b>Corner radius</b> (0–36 dp).</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🌌 Full-Screen Background Video</h3>
      <ul>
        <li>Plays a smooth full-screen looping video behind the entire <b>About phone</b> page.</li>
        <li>Independent <b>Mute</b> &amp; <b>Volume</b> controls, <b>Dark scrim dim</b> (0–85%), and <b>Info card opacity</b> (0–100%).</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🌐 Built-in Bilingual UI</h3>
      <ul>
        <li>Defaults to <b>English</b> with an instant in-app switcher between <b>English</b> and <b>Tiếng Việt</b>.</li>
        <li>Retains original <b>About Phone Video</b> branding with a Liquid Glass dark interface.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>⚡ Lightweight &amp; Pure Android SDK</h3>
      <ul>
        <li>Tiny ~81 KB APK, zero third-party UI bloatware.</li>
        <li>Streams local video files safely into System Settings via <code>MediaBridgeProvider</code>.</li>
      </ul>
    </td>
  </tr>
</table>

---

<a name="download"></a>

## 🚀 Installation & Usage

1. **Download** [`AboutPhoneVideo_v2.0.1_OS5_OS6_huyzxr.apk`](https://github.com/huyzxr/About-Phone-Video/releases/latest) (or from `release/`) and install it.
2. Open **LSPosed Manager** → **Modules** → enable **About Phone Video**.
3. Select **System Settings** (`com.android.settings`) in the module scope.
4. Open **About Phone Video** — verify the top status card shows **Module Active**, choose your language (**English** / **Tiếng Việt**), and pick your **Card Video** and/or **Background Video**.
5. Tap **Force Stop Settings** right at the top of the app, then open **Settings → About phone** to enjoy!

### ⚙️ Recommended Settings

| Setting | Default | Recommended | Notes |
| :--- | :---: | :---: | :--- |
| **Card volume** | `60%` | `0%` (Muted) | Clean, distraction-free system page |
| **Corner radius** | `18 dp` | `18–24 dp` | Matches OriginOS 5 & 6 banner corners |
| **Dark scrim dim** | `35%` | `30–45%` | Improves text contrast on bright clips |
| **Info card opacity** | `75%` | `65–80%` | Balanced translucent glass effect |

---

## 📁 Project Structure

```text
About-Phone-Video/
├── .github/assets/
│   ├── banner-v2.svg              # Custom Liquid Glass repository banner
│   └── preview-v2.svg             # Bilingual v2.0.1 UI preview mockup
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml    # Xposed metadata, Activity & ContentProvider
│       ├── assets/xposed_init     # Hook entry point
│       ├── java/com/vivo/aboutphonevideo/
│       │   ├── ConfigStore.java          # SharedPreferences & video file storage
│       │   ├── HookEntry.java            # Self-hook + OriginOS 5 / 6 auto-router
│       │   ├── Os5Hook.java              # Dedicated OriginOS 5 hook (ThemeDeviceFragmentRom15)
│       │   ├── Os6Hook.java              # Dedicated OriginOS 6 hook (VivoAboutPhoneFragment)
│       │   ├── MainActivity.java         # Liquid Glass UI + Status + Force Stop + EN/VI
│       │   ├── MediaBridgeProvider.java  # Cross-process config & video FD bridge
│       │   └── VideoSurfaceView.java     # Looping MediaPlayer TextureView surface
│       └── res/                   # Adaptive icon & xposed_scope array
├── release/
│   └── AboutPhoneVideo_v2.0.1_OS5_OS6_huyzxr.apk
└── README.md
```

---

<a name="-tiếng-việt"></a>

## 🇻🇳 Tiếng Việt

**About Phone Video** là mô-đun **LSPosed** gọn nhẹ hỗ trợ **cả OriginOS 5 và OriginOS 6** trong cùng một file APK, giúp thay thế ảnh biểu ngữ mặc định trong mục **Cài đặt → Giới thiệu về điện thoại** bằng video lặp lại và thêm hình nền video toàn màn hình cực đẹp.

### ✨ Tính năng nổi bật
- **Hỗ trợ cả OriginOS 5 & OriginOS 6 tự động:** Tự nhận diện phiên bản ROM với 2 engine hook độc lập (`Os5Hook` cho OriginOS 5 và `Os6Hook` cho OriginOS 6), không xung đột, giữ nguyên chuẩn lề giao diện.
- **Kiểm tra trạng thái kích hoạt mô-đun ngay đầu app:** Hiển thị trực quan **Mô-đun đã kích hoạt / chưa kích hoạt** cùng chế độ OriginOS đang chạy.
- **Nút Buộc dừng Cài đặt 1 chạm:** Tự động chạy lệnh Root (`am force-stop com.android.settings`) hoặc mở nhanh Thông tin ứng dụng Cài đặt nếu chưa cấp Root.
- **Video ảnh thẻ & Video nền toàn màn hình:** Tùy chỉnh bật/tắt độc lập, tắt tiếng, âm lượng, bo góc (`0–36 dp`), độ tối lớp phủ nền (`0–85%`) và độ mờ thẻ thông tin (`0–100%`).
- **Song ngữ tích hợp sẵn:** Mặc định **English**, nút chuyển nhanh **English / Tiếng Việt** ngay đầu ứng dụng.

### 🚀 Hướng dẫn cài đặt
1. Tải và cài đặt [`AboutPhoneVideo_v2.0.1_OS5_OS6_huyzxr.apk`](https://github.com/huyzxr/About-Phone-Video/releases/latest).
2. Mở **LSPosed** → bật mô-đun **About Phone Video** → tích chọn **Cài đặt hệ thống** (`com.android.settings`).
3. Mở **About Phone Video**, kiểm tra thẻ đầu app báo **Mô-đun đã kích hoạt**, rồi chọn **Video ảnh thẻ** và/hoặc **Video nền**.
4. Nhấn nút **Buộc dừng Cài đặt** ở ngay đầu app, sau đó vào **Cài đặt → Giới thiệu về điện thoại** để xem kết quả.

---

## 👨‍💻 Author & Credits

<div align="center">
  <a href="https://github.com/huyzxr">
    <img src="https://img.shields.io/badge/GitHub-huyzxr-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub huyzxr" />
  </a>
  <br/><br/>
  <sub>Maintained &amp; localized by <a href="https://github.com/huyzxr"><b>huyzxr</b></a> • Companion module for Vivo Tool (OriginOS 5 &amp; 6)</sub>
</div>
