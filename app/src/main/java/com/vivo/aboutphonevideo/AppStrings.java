package com.vivo.aboutphonevideo;

import java.util.HashMap;
import java.util.Map;

/**
 * Complete 4-language localization dictionary for About Phone:
 * English (en), Vietnamese (vi), Simplified Chinese (zh), Russian (ru).
 */
public final class AppStrings {
    public static final String LANG_EN = "en";
    public static final String LANG_VI = "vi";
    public static final String LANG_ZH = "zh";
    public static final String LANG_RU = "ru";

    private static final Map<String, String> ZH = new HashMap<>(256);
    private static final Map<String, String> RU = new HashMap<>(256);

    static {
        // ===== Main Header & Section Headers / Footers =====
        put("OriginOS 5, 6 & 7 \u2022 Media, Specs & RGB Studio",
                "OriginOS 5、6 与 7 \u2022 媒体、参数与 RGB 工作室",
                "OriginOS 5, 6 и 7 \u2022 Медиа, параметры и RGB");
        put("Live About Phone Preview",
                "关于手机实时预览",
                "Живой предпросмотр «О телефоне»");
        put("Updates live on every slider, switch, or keystroke. Tap \"Pin Top\" to keep it visible while scrolling, or tap the preview for fullscreen.",
                "每次拖动滑块、切换开关或输入文字都会实时同步。点击“置顶”可在滚动时固定预览，点击预览可全屏查看。",
                "Обновляется в реальном времени при каждом изменении. Нажмите «Закрепить» или откройте на весь экран.");
        put("About Phone Media",
                "关于手机媒体",
                "Медиа «О телефоне»");
        put("Supports looping videos or custom images with lossless Crop & Rotate and 0ms poster pre-warming.",
                "支持循环视频或自定义图片，自带无损裁剪旋转与 0ms 首帧预热。",
                "Поддержка видео и фото с обрезкой, поворотом и мгновенным 0ms предзапуском.");
        put("Device Logo & LED Effects",
                "设备标识与 LED 灯效",
                "Логотип и LED-эффекты");
        put("Keep \"Hide stock brand icon\" off to preserve the original iQOO/vivo badge and edit only the model name.",
                "保持关闭“隐藏原厂品牌图标”即可保留原版 iQOO/vivo 标志，仅修改机型名称。",
                "Оставьте «Скрыть значок бренда» выключенным, чтобы сохранить логотип iQOO/vivo и менять только модель.");
        put("Hardware Specifications",
                "硬件参数配置",
                "Характеристики устройства");
        put("Leave any field empty to keep your phone's original specification value.",
                "任意栏留空即可保留手机原厂默认参数。",
                "Оставьте поле пустым, чтобы сохранить исходное значение телефона.");
        put("Settings Homepage",
                "设置首页",
                "Главная настроек");
        put("Each LED layer (Background, Border, Name) runs independently with zero flicker during scroll or multitasking.",
                "背景、边框与名称三层 LED 独立运行，滑动或多任务切换时零闪烁。",
                "Слои LED (фон, рамка, имя) работают независимо без мерцания при прокрутке.");
        put("Vivo Account Page",
                "vivo 账号页面",
                "Страница аккаунта vivo");
        put("Requires checking \"vivo Account\" (com.bbk.account) in LSPosed Module Scope alongside System Settings.",
                "需在 LSPosed 作用域中同时勾选“vivo 账号”(com.bbk.account) 与系统设置。",
                "В LSPosed нужно отметить «vivo Account» (com.bbk.account) вместе с Настройками.");
        put("Guide & About",
                "指南与关于",
                "Инструкция и о модуле");
        put("Apply", "应用", "Применить");

        // ===== Module Status & Actions =====
        put("LSPosed hooked \u2022 OriginOS 7",
                "LSPosed 已生效 \u2022 OriginOS 7",
                "LSPosed активен \u2022 OriginOS 7");
        put("LSPosed hooked \u2022 OriginOS 6",
                "LSPosed 已生效 \u2022 OriginOS 6",
                "LSPosed активен \u2022 OriginOS 6");
        put("LSPosed hooked \u2022 OriginOS 5",
                "LSPosed 已生效 \u2022 OriginOS 5",
                "LSPosed активен \u2022 OriginOS 5");
        put("LSPosed hooked \u2022 Scope: Settings",
                "LSPosed 已生效 \u2022 作用域：设置",
                "LSPosed активен \u2022 Настройки");
        put("Enable in LSPosed for System Settings",
                "请在 LSPosed 中为系统设置启用本模块",
                "Включите модуль в LSPosed для Настроек");
        put("Module Active", "模块已激活", "Модуль активен");
        put("Module Not Active", "模块未激活", "Модуль не активен");
        put("Force Stop Settings", "强行停止设置", "Остановить Настройки");
        put("Settings Info", "设置应用信息", "О Настройках");
        put("Language", "语言", "Язык");

        // ===== Live Preview Controls =====
        put("Live Preview", "实时预览", "Предпросмотр");
        put("Pin Top", "置顶", "Закрепить");
        put("Fullscreen", "全屏", "Во весь экран");
        put("Live Preview (Pinned)", "实时预览（已置顶）", "Предпросмотр (закреплён)");
        put("Unpin", "取消置顶", "Открепить");
        put("\u2715  Close", "\u2715  关闭", "\u2715  Закрыть");

        // ===== Banner & Background Media =====
        put("About Phone Banner", "关于手机顶部横幅", "Баннер «О телефоне»");
        put("Top header banner (OriginOS 5, 6 & 7)",
                "顶部展示横幅（OriginOS 5、6 与 7）",
                "Верхний баннер (OriginOS 5, 6 и 7)");
        put("Enable card media", "启用横幅视频 / 图片", "Включить медиа баннера");
        put("Pick Video", "选择视频", "Выбрать видео");
        put("Pick Image", "选择图片", "Выбрать фото");
        put("Crop & Rotate", "裁剪与旋转", "Обрезка и поворот");
        put("Clear", "清除", "Очистить");
        put("Mute card video", "横幅视频静音", "Без звука (баннер)");
        put("Card volume", "横幅视频音量", "Громкость баннера");
        put("Corner radius", "卡片圆角半径", "Скругление углов");

        put("Full-Screen Background", "全屏背景", "Фон на весь экран");
        put("Looping video or wallpaper behind About Phone",
                "关于手机页面的循环视频或壁纸背景",
                "Видео или обои на фоне «О телефоне»");
        put("Enable background media", "启用全屏视频 / 图片", "Включить фон");
        put("Mute background video", "背景视频静音", "Без звука (фон)");
        put("Background volume", "背景视频音量", "Громкость фона");
        put("Dark scrim dim", "背景暗化遮罩", "Затемнение фона");
        put("Info card opacity", "信息卡片透明度", "Прозрачность карточек");

        // ===== Device Logo & Evolution X LED =====
        put("Device Logo & Evolution X LED",
                "设备标识与 Evolution X 灯效",
                "Логотип и LED Evolution X");
        put("Custom text/PNG logo, RGB fill & white outline wave",
                "自定义文字 / PNG 标志、RGB 填充与白光描边波浪",
                "Текст/PNG логотип, RGB-заливка и белый контур");
        put("Enable custom logo / title", "启用自定义标志 / 名称", "Включить свой логотип");
        put("Text Logo", "文字标志", "Текст");
        put("PNG Image", "PNG 图片", "PNG-фото");
        put("Model text (next to logo)", "机型名称（标志右侧）", "Текст модели (рядом с лого)");
        put("e.g. ", "例如：", "напр. ");
        put("  or  13 Ultra", "  或  13 Ultra", "  или  13 Ultra");
        put("Hide stock brand icon (iQOO / vivo)",
                "隐藏原厂品牌图标（iQOO / vivo）",
                "Скрыть значок бренда (iQOO / vivo)");
        put("1. Brand Logo PNG (iQOO / vivo slot)",
                "1. 品牌图标 PNG（iQOO / vivo 位置）",
                "1. PNG значка бренда (iQOO / vivo)");
        put("2. Model Text PNG", "2. 机型文字 PNG", "2. PNG текста модели");
        put("Pick Brand PNG", "选择品牌 PNG", "PNG бренда");
        put("Pick Text PNG", "选择文字 PNG", "PNG текста");
        put("Logo height", "标志高度", "Высота логотипа");
        put("Pick Brand PNG and/or Model Text PNG above",
                "请在上方选择品牌 PNG 和/或机型文字 PNG",
                "Выберите PNG бренда и/или текста модели выше");
        put("Brand Logo RGB (iQOO / vivo)",
                "品牌标志 RGB（iQOO / vivo）",
                "RGB значка бренда (iQOO / vivo)");
        put("Model Text RGB", "机型文字 RGB", "RGB текста модели");
        put("Brand logo speed", "品牌标志速度", "Скорость RGB бренда");
        put("Brand logo glow", "品牌标志亮度", "Свечение RGB бренда");
        put("Model text speed", "机型文字速度", "Скорость RGB текста");
        put("Model text glow", "机型文字亮度", "Свечение RGB текста");
        put("White LED outline beam", "白色 LED 描边光波", "Белый LED-контур (волна)");
        put("Outline LED speed", "描边光波速度", "Скорость контура");
        put("Outline LED glow", "描边光波亮度", "Яркость контура");
        put("Save Logo", "保存标志", "Сохранить");
        put("Device logo & LED effects saved \u2014 tap Apply to restart Settings",
                "设备标志与灯效已保存 \u2014 请点击“应用”重启设置",
                "Логотип и LED сохранены \u2014 нажмите «Применить»");
        put("Reset", "重置", "Сброс");
        put("Evo X", "Evo X", "Evo X");
        put("Cyber", "赛博", "Кибер");
        put("Fire", "烈焰", "Огонь");
        put("Hollow", "镂空", "Контур");

        // ===== Custom Phone Specs =====
        put("Custom Phone Specs", "自定义手机参数", "Свои характеристики");
        put("All 6 hardware fields on OriginOS 5, 6 & 7",
                "支持 OriginOS 5、6 与 7 全部 6 项硬件参数",
                "Все 6 пунктов на OriginOS 5, 6 и 7");
        put("Enable custom specs", "启用自定义参数", "Включить свои параметры");
        put("Processor", "处理器", "Процессор");
        put("e.g. 4.32 GHz Snapdragon\u00AE 8 Elite",
                "例如：4.32 GHz 骁龙 8 至尊版",
                "напр. 4.32 ГГц Snapdragon\u00AE 8 Elite");
        put("e.g. 16 GB", "例如：16 GB", "напр. 16 ГБ");
        put("Phone storage", "手机存储", "Память телефона");
        put("e.g. 512 GB", "例如：512 GB", "напр. 512 ГБ");
        put("Storage compression", "存储压缩", "Сжатие памяти");
        put("e.g. 50 GB", "例如：50 GB", "напр. 50 ГБ");
        put("e.g. Supercomputing Chip Q2",
                "例如：自研电竞芯片 Q2",
                "напр. Игровой чип Q2");
        put("Battery capacity", "电池容量", "Ёмкость батареи");
        put("e.g. 7000 mAh", "例如：7000 mAh", "напр. 7000 мАч");
        put("Save Specs", "保存参数", "Сохранить");
        put("Reset All", "全部重置", "Сбросить всё");

        // ===== Settings Account Card RGB =====
        put("Vivo Account Card RGB", "vivo 账号卡片 RGB", "RGB карточки аккаунта vivo");
        put("Independent Background, Border & Name LED",
                "独立控制背景、边框与名称三层 LED",
                "Независимые LED фона, рамки и имени");
        put("vivo Account, vivo Cloud, Find My...",
                "vivo 账号、云服务、查找设备...",
                "vivo Account, облако, Поиск...");
        put("Enable RGB account card", "启用账号卡片 RGB", "Включить RGB карточки");
        put("Card Background LED", "卡片背景 LED", "LED фона карточки");
        put("Background speed", "背景流光速度", "Скорость фона");
        put("Background intensity", "背景流光浓度", "Яркость фона");
        put("Card Border LED", "卡片边框 LED", "LED рамки карточки");
        put("Border speed", "边框流光速度", "Скорость рамки");
        put("Border glow", "边框发光强度", "Свечение рамки");
        put("Account Name LED", "账号名称 LED", "LED имени аккаунта");
        put("Name LED speed", "名称 LED 速度", "Скорость LED имени");
        put("Name LED glow", "名称 LED 亮度", "Свечение LED имени");
        put("Rainbow", "彩虹", "Радуга");
        put("White", "纯白", "Белый");

        // ===== Vivo Account Page (com.bbk.account) =====
        put("Vivo Account Background", "vivo 账号页面背景", "Фон аккаунта vivo");
        put("Custom solid color or animated RGB for com.bbk.account",
                "为 vivo 账号页 (com.bbk.account) 自定义纯色、动态 RGB 与毛玻璃",
                "Свой цвет, RGB-фон, размытие и рамки для com.bbk.account");
        put("<  vivo Account", "<  vivo 账号", "<  Аккаунт vivo");
        put("Profile", "个人信息", "Профиль");
        put("Security & Password  \u2022  Avatar",
                "安全与密码  \u2022  头像",
                "Безопасность и пароль  \u2022  Аватар");
        put("vivo Cloud  \u2022  Find  \u2022  Family Sharing",
                "vivo 云服务  \u2022  查找  \u2022  家人共享",
                "vivo Cloud  \u2022  Поиск  \u2022  Семья");
        put("Enable Vivo Account background", "启用 vivo 账号页背景", "Включить фон аккаунта vivo");
        put("Solid Color", "纯色", "Сплошной цвет");
        put("Animated RGB", "动态 RGB", "RGB-анимация");
        put("Color Presets & Custom RGB", "预设色板与自定义 RGB", "Палитра и свой RGB");
        put("Red (R)", "红色 (R)", "Красный (R)");
        put("Green (G)", "绿色 (G)", "Зелёный (G)");
        put("Blue (B)", "蓝色 (B)", "Синий (B)");
        put("Aurora", "极光", "Аврора");
        put("RGB Wave Speed", "RGB 流动速度", "Скорость RGB");
        put("Background Color Intensity", "背景色彩浓度", "Насыщенность фона");
        put("Enable Menu Card Blur", "启用菜单卡片毛玻璃 (Blur)", "Размытие карточек (Blur)");
        put("Menu Card Glass Blur", "菜单卡片毛玻璃强度", "Сила размытия (Blur)");
        put("Menu Card Opacity", "菜单卡片不透明度", "Непрозрачность карточек");
        put("Account Name RGB LED", "账号名称 RGB 炫彩灯效", "RGB LED имени аккаунта");
        put("Name LED Speed", "名称灯效速度", "Скорость LED имени");
        put("Name LED Glow", "名称灯效亮度", "Свечение LED имени");
        put("Menu Card RGB Border", "菜单卡片 RGB 炫彩边框", "RGB-рамка карточек меню");
        put("Border LED Speed", "边框灯效速度", "Скорость RGB-рамки");
        put("Border LED Glow", "边框发光强度", "Яркость RGB-рамки");
        put("Force Stop vivo Account", "强行停止 vivo 账号", "Остановить аккаунт vivo");

        // ===== Battery Health & Charging (com.iqoo.powersaving) =====
        put("Battery Health & Charging", "电池健康与充电", "Состояние батареи и зарядка");
        put("Requires checking \"Battery / Power Saving\" (com.iqoo.powersaving) in LSPosed Module Scope. Values >= 80% automatically clear the low-battery service warning.",
                "需在 LSPosed 中勾选“电池 / 省电管理”(com.iqoo.powersaving)。设置为 ≥ 80% 将自动消除低容量更换电池提示。",
                "Отметьте «Батарея» (com.iqoo.powersaving) в LSPosed. Значения ≥ 80% автоматически убирают предупреждение о замене.");
        put("Fake Maximum Battery Capacity", "伪装电池最大容量", "Подмена макс. ёмкости батареи");
        put("Spoof Battery Health percentage in com.iqoo.powersaving",
                "修改“电池健康与充电”中的最大容量百分比并隐藏低容量提示",
                "Изменяет % ёмкости и скрывает предупреждение в com.iqoo.powersaving");
        put("Maximum battery capacity", "电池最大容量", "Максимальная ёмкость");
        put("Battery capacity is normal. No service warning shown.",
                "当前电池最大容量正常（不显示低容量更换提示）。",
                "Ёмкость батареи в норме (предупреждение скрыто).");
        put("Low battery capacity (< 80%). Service center notice will be shown.",
                "电池容量偏低（< 80%），将显示售后服务提示。",
                "Низкая ёмкость (< 80%). Будет показано предупреждение.");
        put("Enable fake maximum capacity", "启用伪装最大容量", "Включить подмену ёмкости");
        put("Target capacity percentage", "目标最大容量百分比", "Целевой процент ёмкости");
        put("Force Stop Battery App", "强行停止电池管理", "Остановить «Батарея»");
        put("\u2713 Connected to Battery App (com.iqoo.powersaving)",
                "\u2713 已连接电池管理 (com.iqoo.powersaving)",
                "\u2713 Подключено к «Батарея» (com.iqoo.powersaving)");
        put("\u26A0 Not hooked yet \u2014 enable \"Battery\" (com.iqoo.powersaving) in LSPosed",
                "\u26A0 尚未生效 \u2014 请在 LSPosed 中勾选“电池 / 省电管理”(com.iqoo.powersaving)",
                "\u26A0 Не активно \u2014 отметьте «Батарея» (com.iqoo.powersaving) в LSPosed");
        put("Battery app force stopped! Open Settings \u2192 Battery \u2192 Battery health.",
                "已强行停止电池管理！请打开 设置 \u2192 电池 \u2192 电池健康与充电。",
                "Приложение остановлено! Откройте Настройки \u2192 Батарея \u2192 Состояние батареи.");
        put("Cannot open Battery app info", "无法打开电池管理信息", "Не удалось открыть сведения о приложении");

        // ===== Accordion Drawers (v3.7.0) =====
        put("Customization Sections (Tap to Open)", "功能分区（点击展开）", "Разделы настроек (нажмите)");
        put("LIVE", "实时", "LIVE");
        put("ON", "已开", "ВКЛ");
        put("Real-time simulator \u2022 Pin Top & Fullscreen",
                "实时模拟器 \u2022 置顶与全屏预览",
                "Живой симулятор \u2022 Закрепление и полный экран");
        put("Updates live on every slider, switch, or keystroke. Tap \"Pin Top\" to keep it visible while editing other sections!",
                "调整任意参数都会实时同步。点击“置顶”即可一边切换其他分区一边实时预览！",
                "Обновляется мгновенно. Нажмите «Закрепить», чтобы видеть превью при настройке других разделов!");
        put("Banner & Background videos/photos \u2022 Crop & Rotate",
                "横幅与全屏视频/图片 \u2022 裁剪旋转",
                "Видео/фото баннера и фона \u2022 Обрезка и поворот");
        put("Text / Dual-PNG \u2022 Dual RGB & White Outline Wave",
                "文字 / 双 PNG \u2022 双通道 RGB 与白光描边",
                "Текст / 2 PNG \u2022 Двойной RGB и белый контур");
        put("Processor, RAM, Storage, Compression, Chip & Battery",
                "处理器、运存、存储、压缩、芯片与电池",
                "Процессор, ОЗУ, память, сжатие, чип и батарея");
        put("Settings Account Card RGB", "设置页账号卡片 RGB", "RGB карточки в Настройках");
        put("3-Layer LED: Background, 360\u00B0 Border & Name",
                "三层独立灯效：背景、360\u00B0 边框与名称",
                "3 слоя LED: фон, рамка 360\u00B0 и имя");
        put("Solid/RGB BG \u2022 Glass Blur \u2022 Name & Card Borders RGB",
                "纯色/RGB 背景 \u2022 毛玻璃 \u2022 名称与卡片 RGB 边框",
                "Фон/RGB \u2022 Размытие \u2022 RGB имени и рамок");
        put("Fake Maximum Battery Capacity (50%\u2013100%)",
                "伪装电池最大容量（50%\u2013100%）",
                "Подмена макс. ёмкости батареи (50%\u2013100%)");
        put("Setup steps \u2022 v3.7.0 \u2022 @huyzxr",
                "安装教程 \u2022 v3.7.0 \u2022 @huyzxr",
                "Инструкция \u2022 v3.7.0 \u2022 @huyzxr");

        // ===== COUI 17 Theme, Live GitHub Avatar & In-App Direct APK Updater =====
        put("OriginOS 5, 6 & 7 \u2022 COUI 17 Studio",
                "OriginOS 5、6 与 7 \u2022 COUI 17 工作室",
                "OriginOS 5, 6 и 7 \u2022 COUI 17 Студия");
        put("COUI 17 \u2022 Dark", "COUI 17 \u2022 深色", "COUI 17 \u2022 Тёмная");
        put("COUI 17 \u2022 Light", "COUI 17 \u2022 浅色", "COUI 17 \u2022 Светлая");
        put("COUI Accent Color", "COUI 主题强调色", "Акцент COUI 17");
        put("Appearance & Language", "外观与语言", "Оформление и язык");
        put("Dark", "深色", "Тёмная");
        put("Light", "浅色", "Светлая");
        put("Theme", "主题", "Тема");
        put("Update Available", "发现新版本", "Доступно обновление");
        put("New version of About Phone is ready on GitHub",
                "GitHub 上有新的 About Phone 版本可供更新",
                "Новая версия About Phone доступна на GitHub");
        put("Update Now", "立即更新", "Обновить");
        put("Download & Install", "下载并安装", "Скачать и установить");
        put("Install Now", "立即安装", "Установить сейчас");
        put("Downloading update\u2026", "正在应用内下载更新\u2026", "Загрузка обновления\u2026");
        put("Download complete! Opening installer\u2026",
                "下载完成！正在启动安装程序\u2026",
                "Загрузка завершена! Запуск установки\u2026");
        put("Allow \"Install unknown apps\" to install the update",
                "请授予“安装未知应用”权限以安装更新",
                "Разрешите «Установку неизвестных приложений» для обновления");
        put("Grant Install Permission", "授予安装权限", "Разрешить установку");
        put("Download failed: ", "下载失败：", "Ошибка загрузки: ");
        put("Download cancelled", "已取消下载", "Загрузка отменена");
        put("Cancel Download", "取消下载", "Отменить загрузку");
        put("Retry Download", "重新下载", "Повторить загрузку");
        put("APK downloaded & ready to install",
                "APK 已下载完成，随时可安装",
                "APK загружен и готов к установке");
        put("Later", "稍后", "Позже");
        put("Download APK", "下载 APK", "Скачать APK");
        put("View on GitHub", "在 GitHub 查看", "Открыть GitHub");
        put("What's New", "更新内容", "Что нового");
        put("Tap Download & Install to update directly inside the app.",
                "点击“下载并安装”即可直接在应用内下载并更新。",
                "Нажмите «Скачать и установить» для обновления прямо в приложении.");
        put("Check for Updates", "检查更新", "Проверить обновления");
        put("Checking GitHub releases\u2026", "正在检查 GitHub 发布\u2026", "Проверка релизов GitHub\u2026");
        put("You're on the latest version", "当前已是最新版本", "Установлена последняя версия");
        put("Could not check GitHub updates (offline or network error)",
                "无法检查 GitHub 更新（离线或网络错误）",
                "Не удалось проверить обновления GitHub");
        put("GitHub Author \u2022 Live Avatar",
                "GitHub 作者 \u2022 实时头像",
                "Автор GitHub \u2022 Живой аватар");
        put("Synced live from github.com/huyzxr",
                "已从 github.com/huyzxr 实时同步",
                "Синхронизировано с github.com/huyzxr");
        put("Syncing live avatar\u2026",
                "正在同步实时头像\u2026",
                "Загрузка живого аватара\u2026");
        put("Refresh Avatar", "刷新头像", "Обновить аватар");
        put("GitHub avatar updated live", "已实时刷新 GitHub 头像", "Аватар GitHub обновлён");
        put("Setup steps \u2022 Updates \u2022 @huyzxr",
                "使用教程 \u2022 检查更新 \u2022 @huyzxr",
                "Инструкция \u2022 Обновления \u2022 @huyzxr");

        // ===== Guide & About =====
        put("How to Apply", "使用指南", "Как применить");
        put("1. Enable About Phone in LSPosed and select System Settings (com.android.settings).\n"
                + "2. Customize Banner/Background media, Device Logo LED, Hardware Specs, and Account Card RGB.\n"
                + "3. Tap Force Stop Settings (or Apply at the top right), then open Settings.",
                "1. 在 LSPosed 中启用 About Phone，并勾选“系统设置”(com.android.settings) 与“vivo 账号”(com.bbk.account)。\n"
                + "2. 自定义横幅/背景媒体、设备标志 LED、硬件参数与 vivo 账号 RGB/毛玻璃效果。\n"
                + "3. 点击“强行停止设置”（或右上角“应用”），重新打开设置即可生效。",
                "1. Включите About Phone в LSPosed и выберите Настройки (com.android.settings) и Аккаунт vivo (com.bbk.account).\n"
                + "2. Настройте медиа, LED логотипа, характеристики и эффекты аккаунта vivo.\n"
                + "3. Нажмите «Остановить Настройки» (или «Применить» сверху) и откройте Настройки.");
        put("Version", "版本", "Версия");
        put("Developer", "开发者", "Разработчик");
        put("Open GitHub (github.com/huyzxr)",
                "打开 GitHub (github.com/huyzxr)",
                "Открыть GitHub (github.com/huyzxr)");

        // ===== Toasts & Status Labels =====
        put("Brand logo PNG cleared", "已清除品牌标志 PNG", "PNG бренда очищен");
        put("Model text PNG cleared", "已清除机型文字 PNG", "PNG текста очищен");
        put("Restored original device logo \u2014 tap Apply",
                "已恢复原厂设备标志 \u2014 请点击“应用”",
                "Исходный логотип восстановлен \u2014 нажмите «Применить»");
        put("Phone specs saved \u2014 tap Apply to restart Settings",
                "手机参数已保存 \u2014 请点击“应用”重启设置",
                "Параметры сохранены \u2014 нажмите «Применить»");
        put("Restored original phone specs \u2014 tap Apply",
                "已恢复原厂手机参数 \u2014 请点击“应用”",
                "Исходные параметры восстановлены \u2014 нажмите «Применить»");
        put("Pick a video or image first", "请先选择视频或图片", "Сначала выберите видео или фото");
        put("Crop & rotate saved \u2014 tap Apply to restart Settings",
                "裁剪与旋转已保存 \u2014 请点击“应用”重启设置",
                "Обрезка сохранена \u2014 нажмите «Применить»");
        put("Settings force stopped! Open Settings \u2192 About phone.",
                "已强行停止设置！请打开 设置 \u2192 关于手机。",
                "Настройки остановлены! Откройте Настройки \u2192 О телефоне.");
        put("Root not granted \u2014 opening Settings App Info to force stop manually.",
                "未授予 Root 权限 \u2014 正在打开应用信息页以便手动强行停止。",
                "Нет Root-доступа \u2014 открываем сведения о приложении.");
        put("\u2713 Connected to vivo Account (com.bbk.account)",
                "\u2713 已连接 vivo 账号 (com.bbk.account)",
                "\u2713 Подключено к аккаунту vivo (com.bbk.account)");
        put("\u26A0 Not hooked yet \u2014 enable \"vivo Account\" (com.bbk.account) in LSPosed",
                "\u26A0 尚未生效 \u2014 请在 LSPosed 中勾选“vivo 账号”(com.bbk.account)",
                "\u26A0 Не активно \u2014 отметьте «vivo Account» (com.bbk.account) в LSPosed");
        put("vivo Account force stopped! Reopen Settings \u2192 vivo Account.",
                "已强行停止 vivo 账号！请重新打开 设置 \u2192 vivo 账号。",
                "Аккаунт vivo остановлен! Откройте Настройки \u2192 Аккаунт vivo.");
        put("Cannot open vivo Account info", "无法打开 vivo 账号信息", "Не удалось открыть сведения об аккаунте");
        put("Cannot open Settings info", "无法打开设置应用信息", "Не удалось открыть сведения о Настройках");
        put("Cannot open link", "无法打开链接", "Не удалось открыть ссылку");
        put("Card media cleared", "已清除横幅媒体", "Медиа баннера очищено");
        put("Background media cleared", "已清除背景媒体", "Фоновое медиа очищено");
        put("Brand Logo PNG saved \u2014 tap Apply",
                "品牌标志 PNG 已保存 \u2014 请点击“应用”",
                "PNG бренда сохранён \u2014 нажмите «Применить»");
        put("Model Text PNG saved \u2014 tap Apply",
                "机型文字 PNG 已保存 \u2014 请点击“应用”",
                "PNG текста сохранён \u2014 нажмите «Применить»");
        put("Import logo failed: ", "导入标志失败：", "Ошибка импорта лого: ");
        put("Cannot open stream", "无法打开文件流", "Не удалось открыть файл");
        put("Import failed: ", "导入失败：", "Ошибка импорта: ");
        put("Brand Logo PNG ready", "品牌标志 PNG 已就绪", "PNG бренда готов");
        put("No brand logo PNG selected", "未选择品牌标志 PNG", "PNG бренда не выбран");
        put("Model Text PNG ready", "机型文字 PNG 已就绪", "PNG текста готов");
        put("No model text PNG selected", "未选择机型文字 PNG", "PNG текста не выбран");
        put("Image", "图片", "Фото");
        put("Video", "视频", "Видео");
        put("No card video or image selected", "未选择横幅视频或图片", "Медиа баннера не выбрано");
        put("No background video or image selected", "未选择背景视频或图片", "Фоновое медиа не выбрано");

        // ===== MediaEditorDialog =====
        put("Cancel", "取消", "Отмена");
        put("Done", "完成", "Готово");
        put("Crop Card Media", "裁剪横幅媒体", "Обрезка баннера");
        put("Crop Background", "裁剪全屏背景", "Обрезка фона");
        put("Drag to pan \u2022 Pinch or slide to zoom",
                "拖动调整位置 \u2022 双指捏合或滑动缩放",
                "Перетаскивайте \u2022 Щипок или ползунок для зума");
        put("Zoom", "缩放", "Масштаб");
        put("\u27F2 -90\u00B0", "\u27F2 左转 90\u00B0", "\u27F2 -90\u00B0");
        put("\u27F3 +90\u00B0", "\u27F3 右转 90\u00B0", "\u27F3 +90\u00B0");

        // ===== AboutPhoneLivePreview =====
        put("About phone", "关于手机", "О телефоне");
        put("No card video / photo", "未选择横幅视频 / 图片", "Нет видео / фото баннера");
        put("Device name  \u203A", "设备名称  \u203A", "Имя устройства  \u203A");
        put("  Phone storage", "  手机存储", "  Память телефона");
        put("Storage compression", "存储压缩", "Сжатие памяти");
        put("Supercomputing Chip Q1", "自研电竞芯片 Q1", "Игровой чип Q1");
        put("Battery capacity", "电池容量", "Ёмкость батареи");
    }

    private AppStrings() {}

    private static void put(String en, String zh, String ru) {
        ZH.put(en, zh);
        RU.put(en, ru);
    }

    public static String normalize(String lang) {
        if (LANG_VI.equals(lang) || LANG_ZH.equals(lang) || LANG_RU.equals(lang)) {
            return lang;
        }
        return LANG_EN;
    }

    public static int langToIndex(String lang) {
        if (LANG_VI.equals(lang)) return 1;
        if (LANG_ZH.equals(lang)) return 2;
        if (LANG_RU.equals(lang)) return 3;
        return 0;
    }

    public static String indexToLang(int idx) {
        if (idx == 1) return LANG_VI;
        if (idx == 2) return LANG_ZH;
        if (idx == 3) return LANG_RU;
        return LANG_EN;
    }

    public static String tr(String lang, String en, String vi) {
        if (LANG_VI.equals(lang)) {
            return vi;
        }
        if (LANG_ZH.equals(lang)) {
            String zh = ZH.get(en);
            return zh != null ? zh : en;
        }
        if (LANG_RU.equals(lang)) {
            String ru = RU.get(en);
            return ru != null ? ru : en;
        }
        return en;
    }
}
