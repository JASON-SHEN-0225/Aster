# AGENTS.md — Aster 项目交接与协作规范

> 最后更新：2027-01-01（Aster 4.2.1 已发布到 GitHub，双向图标）
> 位置：项目根目录 `AGENTS.md`
> 本文件是给**所有接手本项目的 AI 与开发者**的总入口。开始任何工作前先完整阅读本文件、`README.md`、`更新日志.txt` 与相关 `docs/`。

---

## 0. 给接手 AI 的最高优先级规则（必须遵守）

1. **先读再动**：动手前读 `AGENTS.md`、`README.md`、`更新日志.txt`、`docs/ARCHITECTURE.md` / `docs/ANDROID.md` / `docs/TESTING.md` 以及即将修改的文件。不要凭记忆或旧总结假设现状。
2. **不确定就先问用户**：用户明确要求“有问题先问”。涉及版本号、是否覆盖、是否推送 GitHub、是否动桌面端/Android/官网、真机测试安排等，先确认。
3. **每次接手或完成工作后，必须把自己的贡献追加到本文件第 10 节「贡献日志」**：
   - 写清日期、负责 AI/会话（可用“接手 AI / 日期 / 任务名”）、版本号、做了什么、改了哪些文件、验证了什么、发布/OSS/GitHub 状态、遗留问题。
   - **只追加，不删除、不覆盖别人的历史贡献**；如果发现前人记录有误，另起一条“更正”说明。
   - 提交代码或交付前更新本文件；如果只做分析没有改代码，也记录分析结论与待办。
4. **不要泄露机密**：`android/keystore.properties`、keystore 文件、GitHub token、阿里云/OAuth 凭证均不在仓库内；不要读取后写进回答、日志或 AGENTS.md。需要签名/发布时使用本机已有文件或请用户操作。
5. **本文件描述的“当前状态”以文首日期和贡献日志为准**；项目最新版本统一以 `aster/__init__.py`、`android/app/build.gradle.kts`、`installer/Aster.iss`、`website/assets/js/config.js` 为准，并应保持同步。
6. **未完成/暂停事项不要擅自开工**：目前用户已明确说“先不用做”的事项见 §9.3（解包酷安 APK 并移植液态玻璃）。除非用户明确重启该任务，否则不要开始。

### 用户工作偏好（历次明确要求）

- 使用中文沟通；用户会自己用真机测试，**没有明确要求时不要让用户等真机测试，也不要声称已做真机测试**。当前约定：原生 APK 仅构建、签名、zipalign 与静态检查，真机实测等用户通知。
- 每次发版交付物：
  1. `Aster.exe`
  2. Windows 安装包 `Aster-Setup-<version>.exe`
  3. Android APK `Aster-<version>-release.apk`
  4. `website/` 里直接改好（**不要打 zip 压缩包**）
  5. `更新日志.txt`（**覆盖旧版**，不保留历史版本文件）
- **不要保留旧版本发布文件**：根目录、`website/releases/`、OSS `releases/`、GitHub Release 都只保留当前版本（旧版可删除；用户明确“之后更新不需要留原来版本，直接覆盖原先版本即可”）。
- **官网全部重传太麻烦**：每次发版最后要告诉用户 **OSS 需要替换/新增/删除哪些文件**（相对路径清单），尽量只传变更项。过去还生成过 `build/oss-update/` 暂存目录和清单供核对。
- 需要 GitHub 时：`git push` 并创建/更新 GitHub Release，**Release 名称与 tag 均为 `V<version>`**（如 `V4.2.0`）；用户没让推时不要擅自 push（例如 4.0.1 阶段明确不让推，4.1.0/4.1.1/4.2.0 则要求推）。
- 视觉上用户很在意细节，尤其 Android 底部导航的液态玻璃/折射/惯性动效；会提供参考视频、参考仓库，甚至提出解包酷安 APK 对照。不要用“已经实现了”敷衍，要明确说明哪些做到、哪些没验证。
- 版本号必须**单调递增**：4.1.0 → 4.1.1 → 4.2.0 正常；历史上出现过 4.0.0→4.1.0→4.1.1 后用户原想 4.1.1 但实际升到 4.2.0 的情况。以后不要降版本，否则更新器 `is_newer` 不会提示升级。

---

## 1. 项目速览

- **Aster · 星流**：局域网文件互传工具（电脑 ↔ 电脑、手机 ↔ 电脑），无云、无账号，局域网直连，HTTP + HTTPS 双端口、断点续传、SHA-256 校验。
- 仓库：https://github.com/JASON-SHEN-0225/Aster （本地 remote `origin`，分支 `main`）
- 官网：https://asterdrop.cn （静态站托管在阿里云 OSS，bucket `aster-drop`，地域 `oss-cn-hongkong`）
- 作者：JASON-SHEN-0225，Email：jasonshen0225@163.com
- 协议：MIT（见 `LICENSE`）
- 当前版本：**4.2.1**（Android `versionCode 40201`），已推送 GitHub 并创建 `V4.2.1` Release；OSS 尚未上传。
- 主要语言/栈：Python 3.10 + PySide6 桌面端；Android Kotlin 2.0.21 + Jetpack Compose（原生 UI，`io.github.kyant0:backdrop:1.0.1`）；官网零依赖 HTML/CSS/JS；PyInstaller + Inno Setup 6 打包。

### 1.1 当前交付（2027-01-01，4.2.1）

Codex 已完成 Windows、原生 APK、手机网页和官网改版，选定 B 版双向传输图标，4.2.1 / 40201 覆盖本地测试版。随后用户要求先上传 GitHub；本工作区 AI 已将 Codex 的改动提交并推送到 `origin/main`，打 tag 并创建 GitHub Release `V4.2.1`，上传 3 个产物附件。已有 4.2.1 客户端需手动覆盖安装。根目录与 dist 目录、官网 releases 已同步。官网仍不进 Git。OSS 未上传（线上仍是 4.2.0），本次仅本地核对配置/产物，未在线复核 OSS。后文 4.2.0 的产物、配色与动画常量属于历史示例。

| 文件 | 字节 | SHA-256 |
|---|---:|---|
| Aster.exe | 48,863,482 | BF1B39320DC3B22A6C6471311517F70797F1ED6849C749F92E1DFAEBE1FB8275 |
| Aster-Setup-4.2.1.exe | 50,374,853 | 29AF49A29B88DE445B1E3FF5BB59E5A7E4A609EA27A1DE0887F66AF50A77A2E0 |
| Aster-4.2.1-release.apk | 12,702,693 | 7FFAE4FB8392CEAF7754F9F7555F177FEE4B8978CE5FFBA2C6E7B6F6CF90DD2F |

- `tools/make_icon.py` 保存 B 版双向传输图标的矢量路径，生成桌面、Android 和手机网页资源。官网存在时同步标识，随后用 `website/tools/make_assets.py` 生成网站图标及截图。
- Windows 在 `aster/gui/lens.py` 使用 Pillow 对局部图文分通道折射，BottomNav 以 12 ms 定时器更新。`aster/gui/motion.py` 管理滑动惯性、按钮和设置开关。颜色与缓存图标在切换主题时主动同步，保留选择与待发队列。已验证打包实窗，交付时保持关闭。
- Android 由 `NativeComponents.kt` 分层采样背景、底栏、图标和加号，`NavigationMotion.kt` 处理落点。`DragDynamics.kt` 和 `ControlMotion.kt` 分开真实选值与视觉回弹。主题填充移到 Compose 背景层。42 项 JVM 测试及发布构建和静态校验通过，未做真机或模拟器验证。第三方 APK 解包提议仍暂停。
- 手机网页使用 `dock.js` 和 `aster-shell-v12-4.2.1`。官网提供四个桌面页面的深浅色预览，`assets/video/dock.mp4` 是桌面组件模拟指针演示。`build/oss-update/` 为增量目录，`build/OSS-4.2.1.txt` 为相对路径清单。GitHub Release 已发布，`website/version.json` 的 `github.release` 已补为 `https://github.com/JASON-SHEN-0225/Aster/releases/tag/V4.2.1`，并同步到 `build/oss-update/version.json`；尚未上传 OSS。

### 1.2 上次对外发布记录（4.2.0，历史快照）

| 产物 | 位置 | 大小（字节） | SHA-256 |
|---|---|---:|---|
| `Aster.exe` | 根目录 / `dist/Aster.exe` / `website/releases/` | 49,362,458 | `BEDB7B06D6A321BAB087525EB7CF29A1635DF3D672E2FF3EC3920558670B2C81` |
| `Aster-Setup-4.2.0.exe` | 根目录 / `installer/dist/` / `website/releases/` | 50,986,449 | `E4C4C14C4724A0A4B8189AE2DEDF1145D11CDBB45F6447A1592ECF8310288F3C` |
| `Aster-4.2.0-release.apk` | 根目录 / `android/dist/` / `website/releases/` | 12,904,501 | `5DC3DB6BB8C42C534856994429106DC3271978C79736A42275FA070E99105E7D` |

- Git：`main` 已推到 `origin/main`，HEAD `02903bd fix: 4.2.0 instant drag release and desktop topbar switch clicks`；相关提交 `eb55219 release: Aster 4.2.0 inertial dock gestures and motion upgrades`。
- Tag：`V4.2.0` 已存在。GitHub Release `V4.2.0`：https://github.com/JASON-SHEN-0225/Aster/releases/tag/V4.2.0 ，发布于 2026-12-25T11:42:57Z，包含 3 个附件：`Aster.exe`、`Aster-Setup-4.2.0.exe`、`Aster-4.2.0-release.apk`。
- OSS：`https://asterdrop.cn` 已是 4.2.0；20 个更新文件上传并校验通过，旧 `releases/Aster-Setup-4.1.0.exe`、`releases/Aster-4.1.0-release.apk` 已删除；`version.json` 为 4.2.0。
- 发布 4.2.0 时本机 `build/` 为空（构建临时产物不保留）；根目录保留 3 个发布产物。`AGENTS.md` 当时尚未提交、尚未推送（4.2.1 已入库）。

---

## 2. 目录结构与关键文件

```text
D:\.dsh_localsend\
├── AGENTS.md                 本文件：交接规范 + 贡献日志
├── README.md                 项目说明（当前 4.2.1）
├── 更新日志.txt              当前版本更新日志（发版时整体覆盖）
├── build.ps1                 PyInstaller 打包 Aster.exe
├── run_gui.py                源码 GUI 启动入口
├── requirements.txt          运行/打包依赖（qrcode, cryptography, PySide6-Essentials, pyinstaller, pillow）
├── requirements-dev.txt      额外打包依赖（pyinstaller, pillow）
├── start-aster.bat / 启动 Aster.bat
├── aster/                    桌面端与手机网页服务端
│   ├── __init__.py           VERSION（当前 "4.2.1"）、PROTOCOL_VERSION=1、客户端 UA
│   ├── server.py             HTTP/HTTPS 服务、协议端点
│   ├── discover / client / tls / update / updater / config / history / queue / firewall / shellmenu / single_instance
│   ├── gui/                  PySide6 桌面界面
│   │   ├── app.py            QApplication / 启动
│   │   ├── glass.py          Windows DWM 系统背景、圆角、TitleBar 命中测试
│   │   ├── main_window.py    主窗口、四页、标题栏、导航、主题、复制/更新/托盘等
│   │   ├── lens.py           导航镜片分色与折射采样
│   │   ├── motion.py        拖动速度、镜片急停回弹、按钮与设置开关
│   │   ├── widgets.py        BottomNav、NavTabButton、SchemeSwitch、ThemeSwitch、WindowButton 等自绘控件
│   │   ├── theme.py          浅/深色配色与 QSS
│   │   ├── icons.py / dialogs.py
│   └── webui/                电脑托管的手机网页（index.html、app.js、style.css、theme-4.css、sw.js）
├── android/                  Android 原生 Compose APK（Gradle/Kotlin）
│   ├── app/build.gradle.kts  versionName/versionCode、依赖、release 签名
│   ├── keystore.properties.example（实际 keystore.properties/keystore 文件不入库）
│   ├── dist/                 Aster-4.2.1-release.apk + SHA256SUMS.txt
│   └── app/src/main/java/com/aster/app/
│       ├── MainActivity.kt 等  旧 WebView 壳、下载/更新/分享/服务代码（部分仍被原生 UI 复用）
│       └── nativeui/         当前 4.x 原生 Compose UI：NativeActivity、MainScaffold、
│                             ConnectScreen、SendScreen、ReceiveScreen、HistoryScreen、
│                             SettingsScreen、NativeComponents、LiquidGlass、NativeTheme、
│                             NativeModels/Repo/Api/Storage/Share、TransferCards、
│                             NativeTransferHub/Service、NativeUpdates
├── installer/
│   ├── Aster.iss             Inno Setup 6 脚本（版本号硬编码在 #define MyAppVersion）
│   ├── build-installer.ps1   调用 ISCC 并写 SHA256SUMS.txt
│   └── dist/                 Aster-Setup-4.2.1.exe + SHA256SUMS.txt
├── assets/                  桌面打包图标/素材（aster.ico、aster.png 等）
├── docs/                     ANDROID.md、ARCHITECTURE.md、BENCHMARK.md、PROTOCOL.md、TESTING.md、design/、screenshots/
├── tests/                    test_e2e.py、test_update.py（unittest）
├── tools/                    gui_smoke.py、gui_e2e.py、benchmark.py、offer_e2e.py、
│                             test_https.py、apk_shots.ps1、design_shot.js、make_icon.py
├── website/                  ★ 静态官网（仅本地存在，不进 Git，详见 §3.5、§5.5）
│   ├── index.html、download.html、download/index.html、404.html
│   ├── version.json、site.webmanifest、sitemap.xml、robots.txt
│   ├── assets/css/{style.css,refresh-4.css}
│   ├── assets/js/{config.js,i18n.js,site.js}
│   ├── assets/img/           截图 WebP、og.png、favicon、icon-*.png、mobile-*.webp 等
│   ├── releases/             Aster.exe、Aster-Setup-4.2.1.exe、Aster-4.2.1-release.apk、README.txt、SHA256SUMS.txt
│   └── tools/{make_assets.py,check-site.js,cdp-shot.js}
└── .github/workflows/ci.yml  Python 测试 + website 检查（注意 §7 第 2 条的 CI 差异）
```

### 2.1 不入库/忽略规则（重要）

- `.gitignore` 忽略：`build/`、`dist/`、`Aster.exe`、`Aster-Setup-*.exe`、`installer/dist/`、`android/dist/`、`*.apk`、`*.aab`、`website/releases/*`（`README.txt` 除外）、keystore、`keystore.properties`、`local.properties`、`.gradle/`、`app/build/`、Python 缓存等。
- 本机 `.git/info/exclude` 额外排除 `website/`。**官网从未进入 GitHub 仓库**（`git ls-files website` 为空，`origin/main` 也没有 website 树）。因此：
  - 另一个 AI 如果重新 `git clone`，**不会拿到 website/**；必须直接接管本工作区或由用户拷贝 `website/`。
  - 对官网的修改不会出现在 `git status` / `git diff` 中，需要单独检查 `website/`。
- `build/` 下临时截图、测试脚本、`oss-update/` 暂存目录都可能被清理；不要把长期信息只写在 `build/` 里，要写进 `docs/`、本文件或提交信息。

---

## 3. 技术架构

### 3.1 桌面端运行时（`aster/`）

- 入口：`run_gui.py` → `aster.gui.app`；打包后 `Aster.exe` 单文件 pyinstaller。
- 核心 `AsterNode`（`aster/__init__.py` / `server.py` 等）：
  - `DEFAULT_PORT=47820`，`DEFAULT_HTTPS_PORT=47821`；HTTP 与 HTTPS **同时监听**；`prefer_https` 只决定首选 URL/二维码/对等传输协议，不影响另一个端口可用。
  - UDP 组播发现 `239.255.42.99`（`discovery.py`）；`PROTOCOL_VERSION=1`。
  - 对等传输：offer/accept/confirm、offset 断点续传、SHA-256 校验；文件先写 `.part` 再落盘。
  - 手机网页配对 `web_pair` / `web_pair_code`，可生成 6 位码、二维码；APK 与网页端共用配对逻辑。
  - 更新：`aster/update.py` 请求 `https://asterdrop.cn/version.json`（失败回退 GitHub API `releases/latest`）；`parse_version` 按数字元组比较；`updater.py` 下载校验后安装，安装版使用 `/SILENT /ASTERUPDATE`，便携版可替换重启。
- 配置与数据目录（`aster/config.py`）：
  - `default_data_dir()`：`ASTER_DATA_DIR` 环境变量，否则 `%APPDATA%\Aster`。
  - 文件：`config.json`、`history.json`、`inbox/`、`tmp/`、`tls/`。
  - 默认接收目录 `%USERPROFILE%\Downloads\Aster`。
  - `ConfigStore` 字段（当前）：`device_id, alias, port, download_dir, auto_accept, pin, web_pairing, web_pair_code, request_timeout(180), theme, prefer_https, https_port, created_at, last_seen_version`。改动字段时注意旧配置兼容。
- 其他模块：`firewall.py`（管理员权限添加 TCP 47820/47821 + UDP 47820 规则）、`shellmenu.py`（资源管理器右键“发送到 Aster”）、`single_instance.py`（单实例 + 冷启动入队）、`tls.py`（自签名证书）、`queue.py`、`history.py`、`util.py`。
- 详细架构与协议以 `docs/ARCHITECTURE.md`、`docs/PROTOCOL.md` 为准。

### 3.2 桌面端 GUI（PySide6）

- `MainWindow`（`aster/gui/main_window.py`）：
  - 无边框圆角窗口：标题栏 + 底部居中胶囊导航（**发送 / 传输 / 历史 / 设置**，4 个页面）+ 首页“连接手机”卡片（二维码、打开网页、地址、复制）。
  - 页面在 `QStackedWidget`；`show_page(index)` 负责切换，带弹性/淡入过渡；`apply_theme(theme)`、`toggle_theme(dark)`、`_apply_icons()` 负责浅/深色与图标刷新。
  - 关键方法：`_build_ui`、`_refresh_web_state`、`_set_page_titles`、`_copy`、`resizeEvent`、`closeEvent`（关闭窗口仍驻留托盘）。
  - **4.2.0 修复**：`SchemeSwitch`、`ThemeSwitch` 接受鼠标按下/抬起；`glass.TitleBar.mousePressEvent` 必须忽略子控件 objectName 为 `SchemeSwitch` / `ThemeSwitch` 的点击，否则开始系统拖窗会吞掉点击。不要回退。
- `glass.py`：
  - `apply_system_backdrop(hwnd, dark)`：Windows 11 22H2+ 用 `DwmSetWindowAttribute`：`DWMWA_SYSTEMBACKDROP_TYPE=38` 设为 `DWMSBT_TRANSIENTWINDOW(3)`、`DWMWA_WINDOW_CORNER_PREFERENCE=33` 设为 `DWMWCP_ROUND`、`DWMWA_USE_IMMERSIVE_DARK_MODE=20`。不支持时退化。
  - `TitleBar`：自绘标题栏与窗口按钮区域；`hit_test_window` 处理无边框窗口命中测试（缩放边、标题栏拖动）。
  - 曾研究过 `SetWindowCompositionAttribute` 亚克力、`QtFramelessKit`、`DwmExtendFrameIntoClientArea`、`SetWindowRgn` 等方案，最终 4.x 采用 **DWM 系统背景材质 + 自绘圆角/高光**；不要在未验证情况下大改，Windows 10/11 与 Win32 坐标需真机验证。
- `widgets.py` 关键控件：
  - `WindowButton`（最小化/最大化/关闭自绘图标，46×34 按钮，12px 线条）。
  - `SchemeSwitch`（HTTP/HTTPS 分段胶囊，约 x=244..347、中心 y≈42 在 1160×780 实窗内；**离屏与实窗布局坐标可能不同**）。
  - `ThemeSwitch`（支持点按和拖动，主题轨道立即换色，滑块按速度回弹）。
  - `BottomNav` / `NavTabButton`：4.2.0 指针驱动物理步进（15ms 定时器），指标胶囊按下胀大、拖动时横向拉伸/纵向压扁、标签栏向拖动方向最多让位 5dp、松手继承速度+预测落点，点按按“放大→滑行→切换页面→缩小”完成；`_FLY_K=460`、`_FLY_Z=0.66`，到达条件 `abs<0.035 && abs(vel)<1.6 && elapsed>0.06` 或超时 0.34s。`_preview_index` 用于滑行中把目标标签设为高对比文本；不要恢复瞬间跳转或 ~1s 延迟。
  - `motion.ActionButton`（按钮自身绘制按压与高光）、`motion.PreferenceSwitch`、`HeroLogo`（双向传输标识）、`Toast`、`DropZone`、`DeviceCard`、`ProgressOrb`、`TransferCard`、`FileRow`、`EmptyHint`。
- `theme.py`：`palette(theme)` 提供 `bg/bg_alt/card/card_alt/border/border_strong/text/text2/text3/accent/accent_soft/mint/mint_soft/danger/danger_soft/on_accent` 等；`build_qss(theme, ...)` 输出 QSS。QSS 里大量 `QPushButton#Ghost`、`QFrame#Card` 等 objectName 选择器；改动控件属性/样式前先读 `theme.py`，避免键名不存在导致 `QColor` 无效、背景变透明或文字看不清。
- 主题约定：顶部 `在线` 玉色胶囊；`HTTP/HTTPS` 分段控件选中项要有高对比填充；4.2.1 底部选中项使用带蓝色图文的玻璃镜片；页面背景保留 DWM 亚克力通透感。
- 参考风格：用户提供了 https://github.com/guanmo-ai/ui-moments 作为按钮/滑块/分段/页面切换动效参考；4.1.1 开始吸收其果冻/弹簧/弹性手感。当前用户对 Android 液态玻璃仍不满意（见 §9.3），后续可能进一步重写。

### 3.3 Android 原生端（`android/`）

- 构建：AGP 8.7.3、Kotlin 2.0.21、Compose BOM `2025.11.01`、`compileSdk=35`、`minSdk=26`、`targetSdk=35`、`applicationId="com.aster.app"`、JVM 17、`isMinifyEnabled=false`。
- 依赖：`io.github.kyant0:backdrop:1.0.1`（AndroidLiquidGlass）、ZXing 4.3.0、coroutines 1.9.0 等。
- 发布签名：`android/app/build.gradle.kts` 读取 `android/keystore.properties`（`storeFile=keystore/aster-release.jks`、`storePassword`、`keyAlias=aster`、`keyPassword`）；keystore 与 properties 不入库。证书 SHA-256：`C8:14:01:C6:67:9E:84:00:34:4C:2F:4D:A2:36:F1:E0:EC:AD:B2:26:E9:E5:9C:1D:95:A9:12:B4:13:AC:1E:1C`。**不要更换签名**，否则无法覆盖安装。
- 原生 UI（`nativeui/`，4.x 当前实际界面）：
  - `NativeActivity` 承载 Compose；启动先进入连接页（不自动扫码），连接后进入 `MainScaffold`。
  - `MainScaffold.kt`：`ConnectionStrip` + 页面区 + `FloatingBottomNav`；4.2.0 的底栏为 5 个槽位：发送 / 接收 / +（快捷发送文件选择）/ 历史 / 设置。
  - 页面：`ConnectScreen`、`SendScreen`（文件、文件夹、文本、剪贴板、连接手机、快捷待发队列）、`ReceiveScreen`、`HistoryScreen`、`SettingsScreen`（连接、安全、玻璃强度等），大量使用 `LiquidGlass*` 控件。
  - 原生传输/更新服务：`NativeTransferHub`/`NativeTransferService`（前后台传输、通知栏进度/取消）、`NativeUpdates`（自研下载、校验、安装）、`NativeShare`（系统分享入队）、`NativeStorage`/`NativeRepo`/`NativeApi`。
- `LiquidGlass.kt`：
  - `LocalGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }`；`GlassTuning(initialStrength=0.75f)`（全局 `strength` 可在设置页调）；`GlassCapsule = RoundedCornerShape(percent=50)`。
  - `Modifier.liquidGlass(shape, surface, backdrop=null, blur=6.dp, refractionHeight=20.dp, refractionAmount=28.dp, vibrancy=true, chromaticAberration=true, highlight, shadow, innerShadow, layerBlock, overlay)`：基于 `com.kyant.backdrop` 的 `layerBackdrop` / `drawBackdrop` / `blur` / `lens` / `vibrancy` / `Highlight` / `Shadow` / `InnerShadow` / `rememberCombinedBackdrop` 做真实背景采样、透镜折射与色散；无 host backdrop 时有 fallback。
  - 控件：`LiquidGlassButton`（primary/secondary，弹簧按压缩放）、`LiquidGlassIconButton`、`LiquidGlassSegmented`（分段控件带选中滑块）、私有 `GlassTrack`（轨道+滑块双 backdrop）、`LiquidGlassProgress`、`LiquidGlassSlider`（iOS 风格常驻折射/色散亮边）。
- `NativeComponents.kt`：
  - `NativeTab` 枚举；`FloatingBottomNav`（行 221 起）为 4.2.0 核心：指针输入（`awaitEachGesture`）、按下立即放大（不等长按）、拖动拉伸/压扁、整排标签随拖动方向最多让位 5dp、松手立即提交预测槽位并启动 fling 惯性回弹、点击其它标签执行“放大→滑行→抵达→提交切换→缩小”，中断时可从当前位置接管；`NavSlotsRow`、`NavTabSlot`、`QuickSendSlot`（中间“+”滑动经过时显示放大加号与折射，不可误触发文件选择）。
  - 4.2.1 将主题填充放在 Compose 背景层，避免依赖折射缓存刷新。`DragDynamics.kt` 以真实指针时距采样，`ControlMotion.kt` 让导航、分段选项和玻璃强度滑块在快速停顿时独立回弹，`NavigationMotion.kt` 继续管理导航落点。
  - 相关常量（4.2.0 修复后）：Android fling `dampingRatio=0.66f, stiffness=560f, visibilityThreshold=0.025f`，返回 `dampingRatio=0.74f, stiffness=520f, visibilityThreshold=0.01f`；拖动预测/提交逻辑在 `FloatingBottomNav` 内，修改前通读。
  - 还有 `ScreenHeader`、`BackHeader`、`GlassTextField`、`TransientBanner`、`CounterIcon`。
- `NativeTheme.kt`：色彩、字体和按钮/ink 组件；4.1.1 起包含 `InkButton` 等（支持 leading icon、flight key、pressed 状态）。
- 旧 `MainActivity`/`AsterShell`/WebView 代码仍在仓库用于兼容分享/服务等，不要误以为它们是当前 UI；当前原生 UI 通过 `NativeActivity`。以 `docs/ANDROID.md` 最新章节为准。
- 原生 APK 启动后连接桌面端，使用同一套 HTTP/HTTPS 协议；APK 不内嵌桌面服务。

### 3.4 手机网页（`aster/webui/`）

- 由桌面端内置服务提供，支持扫码配对、上传/接收、文本/剪贴板、历史、设置、HTTPS、PWA 资源；`aster/webui/sw.js` 有缓存版本号，改静态资源发布时注意 bump `CACHE_NAME`（当前为 `aster-shell-v12-4.2.1`，随版本递增）。
- 与官网 `website/` 是两套独立前端，不要混淆；桌面端更新后手机网页自动用新版，APK 需另发。

### 3.5 官网（`website/`）

- 零依赖静态站，部署到 `https://asterdrop.cn`；`website/README.md` 说明预览与部署（其中版本号示例可能滞后于发版，以实际文件为准）。
- `assets/js/config.js`：`version`、`releaseDate`、`base:"releases/"`、`sumsUrl`、`files.setup/gui/apk` 的 `name/size/sha256`、`versionLabel`；下载页与主页动态读取。
- `assets/js/i18n.js`：中英文词典（`zh` / `en`）；**必须中英同步**，修改时核对键一致、文案结构正确；别只改其中一种语言导致中文段落变成英文（历史上发生过一次并在后续修正）。
- `index.html`：主页 Hero、功能、动效、速度、手机、图库（`gui-home.webp` 等）、隐私、FAQ、底部 CTA；`download.html`：Windows 安装包/便携版/APK 下载卡片、安装步骤、系统要求、更新日志、校验命令。
- `assets/img/`：`gui-home.webp`、`gui-dark.webp`、`gui-history.webp`、`gui-settings.webp`、`gui-transfers.webp`（`gui-devices.webp` 已不再使用，4.2.0 已删除/don't re-add）、`mobile-*.webp`、`apk-*.webp`、`og.png`、`favicon.ico`、`icon-32/180/192/512.png`。桌面截图由 `docs/screenshots/gui-*.png` 经 `make_assets.py` 生成；APK 截图自 4.0.1 起沿用用户提供的真机图，4.2.0 未重新拍真机图。
- `tools/make_assets.py`：重新生成 `website/assets/img` 的 WebP/OG/图标；`tools/check-site.js`：检查 i18n key、重复 ID、资源引用；`tools/cdp-shot.js`：Edge 无头截图/诊断/点击脚本。
- `sw.js` / `site.js` 的缓存版本、下载清单若新增字段，记得同时更新 `config.js`、`version.json`、`README.txt`、`SHA256SUMS.txt` 与文档。

---

## 4. 运行、构建与测试

### 4.1 本机工具链（已验证）

- OS：Windows 11；工作目录 `D:\.dsh_localsend`
- Python `3.10.6`；Node `v24.22.1`；JDK `D:\Android\jdk-17`（OpenJDK 17.0.21）；Android SDK `D:\Android\sdk`（platform 35 / build-tools 35.0.0 / 34.0.0 / cmdline-tools / adb；无模拟器）。
- PowerShell 里设置 `$env:JAVA_HOME="D:\Android\jdk-17"` 与 `$env:ANDROID_HOME="D:\Android\sdk"` 后构建 Android。
- 本机 `gh` CLI **未安装**；GitHub Release 通过 `git push` + GitHub API/网页管理（公开信息可用 `Invoke-RestMethod https://api.github.com/repos/JASON-SHEN-0225/Aster/...`）。

### 4.2 源码运行

```powershell
python -m pip install -r requirements.txt -r requirements-dev.txt
python run_gui.py
# 或 start-aster.bat
```

### 4.3 构建桌面端与安装包

```powershell
# 先停掉正在运行的 Aster.exe（单文件 exe 被占用时链接/覆盖会失败）
powershell -ExecutionPolicy Bypass -File build.ps1
# 产物：dist\Aster.exe + 根目录 Aster.exe

powershell -ExecutionPolicy Bypass -File installer\build-installer.ps1
# 产物：installer\dist\Aster-Setup-4.2.0.exe + installer\dist\SHA256SUMS.txt
```

- 若外层包装器把 PyInstaller stderr 当 NativeCommandError，可在 `cmd /c` 里跑：`cmd /c "powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1"`。退出码 0 且产物时间/哈希更新才算成功。
- 生成安装包前必须先更新 `installer/Aster.iss` 与 `installer/build-installer.ps1` 里的版本号，否则产物名仍为旧版。脚本内部硬编码 `4.2.0` / `Aster-Setup-4.2.0.exe` 的检查。
- 根目录 `Aster-Setup-*.exe`、旧版 exe 需要手动复制/清理；发布前保证根目录只留当前版本的 3 个产物。
- 安装版行为：装到 `C:\Program Files\Aster`，注册防火墙、右键菜单、快捷方式，保留 `%APPDATA%\Aster` 与 `Downloads\Aster`，支持 `/ASTERUPDATE` 自更新。

### 4.4 构建 Android APK

```powershell
$env:JAVA_HOME = "D:\Android\jdk-17"
$env:ANDROID_HOME = "D:\Android\sdk"
cd android
.\gradlew.bat --stop          # 若遇到 classes.dex 被占用时先停 daemon
.\gradlew.bat assembleRelease
# 产物：android\app\build\outputs\apk\release\app-release.apk
```

- 构建后应复制为 `android\dist\Aster-<version>-release.apk`、根目录 `Aster-<version>-release.apk`、`website\releases\Aster-<version>-release.apk`，并更新各处 `SHA256SUMS.txt`、`website\assets\js\config.js`、`website\version.json`、`docs\ANDROID.md`、`更新日志.txt`。
- 静态校验：`aapt dump badging` / `apkanalyzer`（若可用）确认 `versionName`、`versionCode`；`apksigner verify --print-certs`；`zipalign -c -v 4` 校验（具体 build-tools 路径 `D:\Android\sdk\build-tools\35.0.0\`）。
- **真机策略**：当前无真机/模拟器环境；按用户约定，原生 APK 只做编译/签名/静态校验，不宣称真机通过。用户需要时会主动通知做测试。
- 已知问题：Gradle 偶发 `classes.dex` 文件占用；`gradlew --stop` 后重试。锁屏/厂商后台策略未在 4.2.0 验证。

### 4.5 测试与验收

- 端到端：`$env:NO_PROXY="127.0.0.1,localhost"; python -m unittest tests.test_e2e -v`（`docs/TESTING.md` 记录 14 个用例、3.1 时约 16–25s；4.2.0 发版时做过编译/冒烟/真实鼠标点击验证，但不要假定全量套件已每次重跑）。
- 更新：`python -m unittest tests.test_update -v`（解析官网 manifest、版本比较、更新判定）。
- GUI 离屏：`tools/gui_smoke.py`；历史/本轮还使用过 `build/tmp/ui_driver.py`、`input_test_420.py`、`real_click_test.py` 等临时脚本（build 已清理，可重新编写）。离屏窗口坐标/字体与真实窗口可能不同——真实点击验证必须用实窗截图定位。
- 官网：`node website/tools/check-site.js`（本机验证静态页）；`python website/tools/make_assets.py` 重生成图片资源；用 `python -m http.server` 或 `cdp-shot.js` 检查页面渲染/i18n/下载链接；线上用 `Invoke-WebRequest` 校验 `version.json`、`config.js`、release 文件 SHA-256 与旧 URL 404。
- 桌面真实点击经验：启动新 `Aster.exe` 后截屏定位控件（离线 `mapTo` 的 x 可能和实窗不同），测试 HTTPS/主题等至少点击一次并保存前后截图；确保没有旧进程占用/单实例拦截，否则你点到的可能是旧版窗口。

---

## 5. 版本与发布流程（发版 Runbook）

### 5.1 版本号同步清单

发版前统一修改并全文搜索确认（以当前 4.2.0 为基准）：

| 文件 | 需改内容 |
|---|---|
| `aster/__init__.py` | `VERSION = "x.y.z"`（桌面端版本/UA/更新检测） |
| `android/app/build.gradle.kts` | `versionName = "x.y.z"`、`versionCode = 4xxyy`（如 4.2.0 → 40200，4.2.1 → 40201；确保大于旧版） |
| `android/app/src/main/res/values/strings.xml` 等 | 若版本号/关于文案有 hardcode 一并搜索 |
| `installer/Aster.iss` | `#define MyAppVersion "x.y.z"` 及注释/输出名 |
| `installer/build-installer.ps1` | 期望的 `Aster-Setup-x.y.z.exe`、旧版清理（如有） |
| `docs/ANDROID.md` | 版本、versionCode、APK 哈希、行为说明 |
| `docs/TESTING.md` 等 | 仅在有新测试结论时更新，不要伪造已测项 |
| `website/assets/js/config.js` | `version`、`versionLabel`、`releaseDate`、`files.*.name/size/sha256`、`sumsUrl` |
| `website/version.json` | desktop/android 版本、URL、sha256、size、versionCode、releaseDate、notes 等（更新器实际读取） |
| `website/index.html` / `download.html` / `assets/js/i18n.js` / `site.webmanifest` / `sitemap.xml` | 版本号、更新日志文案、下载文件名、校验值/大小、日期、页脚版本 |
| `README.md`、`更新日志.txt` | 版本标题、功能描述、构建/下载文件名、已知限制、当前哈希 |
| 根目录/安装器/android 产物名 | 改为新版本号并删除旧版产物（用户要求不保留旧版） |

- 更新器 `is_newer`：`website/version.json` 的版本必须严格大于线上旧版本，否则客户端不会提示更新。4.1.1 → 4.2.0 正常；以后务必递增。
- 改完版本后全局搜索 `4.2.0`、`40200`、`V4.2.0` 检查遗漏（包括 `docs/`、`website/tools/make_assets.py` 中的输出/文案、`网站 README` 等历史示例按需更新）。

### 5.2 构建与产物校验

1. 停掉正在运行的 `Aster.exe` / 旧安装器。
2. 跑 `build.ps1` 与 `installer\build-installer.ps1`；跑 Android `assembleRelease`。
3. 计算新产物 SHA-256 与大小（PowerShell `Get-FileHash -Algorithm SHA256`），与 `SHA256SUMS.txt`、`config.js`、`version.json`、文档、更新日志保持一致。
4. 复制产物到：
   - 根目录：`Aster.exe`、`Aster-Setup-<ver>.exe`、`Aster-<ver>-release.apk`（只留当前版本）
   - `website/releases/`：`Aster.exe`、`Aster-Setup-<ver>.exe`、`Aster-<ver>-release.apk`、`README.txt`、`SHA256SUMS.txt`
   - `android/dist/`：APK + `SHA256SUMS.txt`；`installer/dist/`：安装包 + `SHA256SUMS.txt`
   - 临时 OSS 暂存目录（如 `build/oss-update/`）：按官网目录结构放变更文件（旧版删除清单单独记）。
5. 启动实窗验证能显示新版本号；测试关键交互（至少发版清单里的修复项）；APK 静态验证版本/签名/zipalign。

### 5.3 官网、截图与文档

- 运行 `python website/tools/make_assets.py` 更新截图 WebP/图标/OG（若本轮截图更新）；APK 截图无真机新图时沿用既有素材并在日志说明。
- 同步更新 `website/README.md`（若需要）、`README.md`、`docs/ANDROID.md`、`更新日志.txt`。**更新日志直接覆盖为当前版本**，不要追加保留旧版本的 changelog 文件（用户要求“更新日志也覆盖就行了”）；但 Git 历史/Release 中旧版记录不删。
- 运行官网检查：`node website/tools/check-site.js`；本地起服务或 `cdp-shot.js` 截图确认首页/下载页/中英文渲染无错；重点检查 `i18n.js` 中英 blocks、`config.js` 哈希、下载按钮链接、更新日志卡片。
- `website/` 不打包 zip；用户要求改完留在 `website/` 文件夹里。
- 更新 `aster/webui/sw.js` 缓存版本（如果改了内置手机网页静态资源）。

### 5.4 Git、GitHub Release

- 仅当用户要求 push/release 时执行；用户明确“直接覆盖更新”时：
  - 工作树检查后提交相关源码/文档（**不要提交** ignore 的 exe/apk/build/website/releases/keystore；`website/` 本身也不在 git）。
  - 若覆盖同一版本（如 4.2.0 bugfix 重发），把新提交推到 `main`，**移动既有 tag** 并 force-push：`git tag -f V<ver>`、`git push -f origin V<ver>`（注意：这会重写该 tag 指向；需用户已知情/授权）。若是新版本则直接打新 tag 并 push。
  - GitHub Release 名称与 tag 均为 `V<version>`；附件替换为新的 `Aster.exe`、`Aster-Setup-<ver>.exe`、`Aster-<ver>-release.apk`（旧附件删除）。`gh` 未安装时可用 GitHub 网页/API；没有 token 时请用户在已登录浏览器完成或提供不落盘的方式。
  - 更新完成后再确认 Release 页面 URL、tag、附件大小与网站/本地一致。
- 不把 `AGENTS.md` 里的贡献记录当作提交日志的替代；提交信息写清版本/修复点。

### 5.5 OSS 更新流程（官网发布）

官网托管在阿里云 OSS：bucket `aster-drop`（地域 `oss-cn-hongkong`，公网域名 `aster-drop.oss-cn-hongkong.aliyuncs.com`，自定义域名 `https://asterdrop.cn`），控制台 `https://oss.console.aliyun.com/bucket/oss-cn-hongkong/aster-drop/object`。

**原则：只上传变更文件，最后给用户替换清单；绝不重新上传整个 website（用户嫌麻烦）。**

1. 准备一个保持官网目录结构的暂存目录（历史上是 `build/oss-update/`），把变更文件按相对路径放入：
   - 根文件：`index.html`、`download.html`、`README.md`、`site.webmanifest`、`version.json`、`404.html` 等
   - `assets/js/`、`assets/css/`、`assets/img/`、`tools/`、`releases/`
2. 控制台进入 bucket 根目录 `aster-drop/` → 点「上传文件」。
   - **根目录文件**：在文件选择器中多选（Windows 文件名框可粘贴带引号的多路径）→ 页面列表的“文件目录”为空 → 上传。
   - **子目录**：点「扫描文件夹」选择暂存目录下对应子文件夹，例如 `.../oss-update/assets`、`.../oss-update/tools`、`.../oss-update/releases`。浏览器会弹出“是否将 N 个文件上传到此站点”，点“上传”。**不要选整个 `website` 文件夹**——扫描文件夹会把所选目录名作为前缀（上传到 `website/...`），路径会错；也不要选暂存根目录的父级；每个子目录单独扫描。
   - 队列显示 20 个文件/合计大小后点底部「上传文件」，等待任务列表出现 **上传成功(N)**。
3. 删除旧版本：进入 `releases/`，勾选旧版安装包/APK（以及之前遗留的旧版文件），点删除并确认；保留当前 `Aster.exe`、`Aster-Setup-<ver>.exe`、`Aster-<ver>-release.apk`、`README.txt`、`SHA256SUMS.txt`。`assets/img/gui-devices.webp` 若线上仍存在且新站点未引用，也应删除。删除线上文件不可恢复，先截图/核对名称与版本号。
4. 验证线上：
   ```powershell
   (Invoke-WebRequest 'https://asterdrop.cn/version.json' -UseBasicParsing).Content
   (Invoke-WebRequest 'https://asterdrop.cn/assets/js/config.js' -UseBasicParsing).Content
   # 对 3 个 release 文件计算 SHA256 与本地比对；检查旧版本 URL 返回 404；检查首页/下载页 HTML 含新版本号
   ```
   Cloudflare/浏览器缓存可能导致延迟，`?v=时间戳` 可绕过；最终要与本地/配置一致。
5. 最后给用户的 OSS 更新清单至少包含：
   - **替换/新增的相对路径**（根文件、`assets/js/...`、`assets/img/...`、`tools/...`、`releases/...`）
   - **需删除的旧路径**（旧 release 文件、废弃图片）
   - **未变化、无需上传的文件**（说明其余可不动）
   - 线上验证结果、当前版本与 3 个 SHA-256（前 8–12 位即可，用户可能只需摘要）。
6. 本机 Edge 已登录 OSS 时，可以手工操作或通过 Windows UI 自动化（Win32 鼠标/剪贴板/截屏；本次会话 `mcp__wincu__windows_computer_use_*` 因 `WCU_DISABLED_IN_SESSION` 不可用，但 Edge 的浏览器插件可能在线）。**不要**在仓库/日志中记录 cookie/token。

### 5.6 交付回复检查清单

- [ ] `Aster.exe`、`Aster-Setup-<ver>.exe`、`Aster-<ver>-release.apk` 已更新且版本号一致、旧版已删
- [ ] `website/` 已改（版本、哈希、文案、截图/资源、release 文件、changelog）
- [ ] `更新日志.txt` 已覆盖为当前版本（含 SHA-256/大小/修复点）
- [ ] 文档与 AGENTS.md 贡献日志已更新
- [ ] 实际验证结果写清楚（构建/测试/屏幕/真机是否未测）
- [ ] 若用户要求：Git commit/push/tag/Release 完成并核对
- [ ] OSS：上传/删除/线上校验完成，并给出「需要替换哪些文件」清单
- [ ] 未泄露密钥/凭证/keystore 内容

---

## 6. 视觉、交互与液态玻璃现状

- 桌面端：
  - 无边框圆角窗口 + DWM `DWMSBT_TRANSIENTWINDOW` 亚克力系统背景 + 自绘玻璃卡片/高光/描边；底栏为居中浮起胶囊，4 个标签（发送/传输/历史/设置），激活态墨黑（浅色）/白（深色）胶囊；首页“连接手机”卡片。
  - 4.2.0 指针驱动导航交互见 §3.2；`SchemeSwitch`/`ThemeSwitch` 点击已修复。
  - 参考 `guanmo-ai/ui-moments` 的按钮/滑块/分段/页面切换弹簧动效。
- Android 端：
  - 以 `AndroidLiquidGlass`（`backdrop` 库）做真实背景采样折射、透镜/色散/高光；主要玻璃控件见 §3.3。
  - 当前 4.2.0 的底栏：5 槽位（发送/接收/+/历史/设置），按下立即放大，拖动带惯性/速度拉伸/标签栏跟手位移，松手立即提交预测槽位并回弹，点击其它标签先放大再滑行切换后缩小；中间“+”滑过显示放大加号与折射且不误触。
  - 滑块/开关：`GlassTrack`/`LiquidGlassSlider`/`LiquidGlassSwitch` 使用常驻折射与 iOS 风格边缘色散；设置页可调玻璃强度。
  - 4.0.0/4.1.0 旧版 Android 曾基于 `AndroidLiquidGlass` 的官方 `LiquidBottomTabs` 模式做过 4 槽指示器（页面+图标层合成 backdrop），4.1.1 换成 5 槽加号与更多动效；历史实现可在 git log / 旧提交查看或 `git show`。
- **用户满意度现状**：4.1.0/4.1.1/4.2.0 均按参考视频调整过 Android 底栏液态玻璃与惯性，但 2027-01-01 用户表示“现在做的这一版我还是不满意”，询问能否**解包酷安 APK 找到液态玻璃实现并移植**；随后说“你先不用做这个”，先写本交接文件。若未来重启该任务：
  - 先向用户索要酷安 APK（路径/版本）并确认 Android-only / 桌面端是否同步、版本号、真机测试安排。
  - 可做逆向分析定位其渲染实现（可能涉及 AGSL/RuntimeShader、RenderEffect、自定义 View/Compose Backdrop、模糊/折射/色散参数等），但**应以重写等价实现为主，不直接搬运/再分发其混淆私有代码与素材**；用户个人使用也需注意版权与可维护性。此任务目前**没有任何代码/文件产出**。

---

## 7. 已知限制与坑（更新于 4.2.0）

1. **官网不在 Git、不在克隆内**：新接手 AI 必须使用本工作区或让用户拷贝 `website/`；`git pull/clone` 不会包含官网。`.git/info/exclude` 仅在当前克隆生效，别误以为 `.gitignore` 有 website。
2. **CI 的 website job 与现状不一致**：`.github/workflows/ci.yml` 有 `website` job 运行 `node website/tools/check-site.js`，但 origin 仓库没有 `website/`；本地未跟踪所以 push 不会带上去。不要擅自删 job/改架构，发版前注意并在需要时向用户确认；本地需单独跑 `node website/tools/check-site.js`。
3. **无 `gh` CLI / 无 OSS 密钥**：GitHub API 公开读取可用；发布/上传需用用户已登录的浏览器或用户提供授权方式，不要把 token 写入仓库。Edge 已登录 OSS；OSS 上传可用控制台或自动化 UI。
4. **构建锁**：运行中的 `Aster.exe`/安装器会锁文件，构建前先停；`classes.dex` 被占用时 `gradlew --stop` 后再 `assembleRelease`。
5. **PowerShell 包装器**：`build.ps1` 直接调用时可能把 PyInstaller 进度/stderr 当作 `NativeCommandError`；用 `cmd /c "powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1"` 验证退出码 0 与产物更新。
6. **版本号硬编码多处**：`installer/Aster.iss`、`installer/build-installer.ps1`、`website/assets/js/config.js`、`version.json`、`i18n.js`、`index/download.html`、文档、root 产物名都可能残留旧版本；发版后全局搜索。
7. **更新器版本比较**：`website/version.json` 是更新源；版本必须递增（40200 对应 4.2.0）。若只改 exe 不改 `version.json`，旧客户端不会提示升级（4.0.1 曾因版本号小于 4.1.0 出现过问题）。
8. **不要保留旧版本文件**：根目录、`website/releases/`、OSS、GitHub Release 只留当前版本；用户明确要求直接覆盖，更新日志也覆盖当前文件。
9. **OSS 路径陷阱**：上传目录时若选择到 `website` 根文件夹，对象会带 `website/` 前缀，导致官网链接失效；必须按暂存目录里的根文件多选 + 子目录分别扫描，或逐文件上传，并在控制台核对“上传到”列。
10. **官网 i18n 与缓存**：`i18n.js` 中英文结构要同步；改静态资源或发布后考虑 `sw.js` 缓存版本与页面版本 query；验证页面无 404/Console error（可用 `cdp-shot.js`）。
11. **截图与真实 UI**：离屏/旧 APK 截图可能滞后；4.2.0 桌面截图与 `docs/screenshots/gui-*.png` 已更新；`docs/screenshots/apk-*.png` 仍沿用旧真机图（APK 新 UI 未重新真机截图）；`assets/img/gui-devices.webp` 已废弃。`make_assets.py` 会从 `docs/screenshots` 生成 WebP，确保源图更新后再跑。
12. **Win32 实窗/坐标**：离屏测试的控件 `mapTo` 坐标与真实窗口可能差几十像素（字体/布局差异），真实点击验证请以实窗截屏坐标为准；桌面窗口 DWM 背景在 `window.grab()` 中不能体现，需截屏看真实效果。
13. **Android 真机**：无真机/模拟器环境，4.2.0 原生 APK 未做真机回归；不要声称已验证；小米等厂商后台限制仍需真机确认。旧 3.x WebView 真机记录见 `docs/TESTING.md`，不代表当前原生 UI。
14. **颜色键/QSS**：`theme.py` 修改后 QSS 内 `{p['...']}` 键必须存在；`QColor` 无效会静默变透明导致文字读不清（历史上 4.2.0 开发中 `bg_alt` 缺失导致分段控件异常）。
15. **桌面标题栏拖拽拦截**：`TitleBar.mousePressEvent` 必须放行 `SchemeSwitch`/`ThemeSwitch` 子控件，否则点击被系统移动窗口吞掉（4.2.0 已修）。
16. **Windows 10 / 不支持 DWM 背景**：回退为半透明玻璃，不保证与 Win11 相同；自签名 HTTPS 首次需手动信任；防火墙未配置时手机可能发现/访问不到。
17. **官网发布后的旧 release 链接**：旧版直接从 OSS 删除后旧链接 404 属预期；用户明确不保留旧版，但不再提醒时要确认。
18. **不要动用户环境/账号**：若需操作系统设置、关闭窗口、登录 GitHub/OSS，先说明；自动化避免影响用户的远程控制/浏览器会话；不得删除非项目文件或历史发布之外的对象。
19. **许可证与第三方代码**：项目 MIT；Android 使用 `AndroidLiquidGlass`/`backdrop` 开源库；`ui-moments` 仅作参考；酷安 APK 为第三方专有软件，解包分析/移植须谨慎，不直接复制其专有资产/代码。
20. **本文件的贡献日志是交接核心**：每次工作（无论是否改代码、是否发版）都要追加记录；否则下一位 AI 无法知道你做过什么。

---

## 8. 常用命令速查

```powershell
# 运行 / 测试
python run_gui.py
$env:NO_PROXY="127.0.0.1,localhost"; python -m unittest tests.test_e2e -v
python -m unittest tests.test_update -v

# 桌面构建
powershell -ExecutionPolicy Bypass -File build.ps1
powershell -ExecutionPolicy Bypass -File installer\build-installer.ps1

# Android 构建
$env:JAVA_HOME="D:\Android\jdk-17"; $env:ANDROID_HOME="D:\Android\sdk"
cd android; .\gradlew.bat --stop; .\gradlew.bat assembleRelease

# 官网
python website/tools/make_assets.py
node website/tools/check-site.js
python -m http.server 8080 -d website

# 线上检查
(Invoke-WebRequest 'https://asterdrop.cn/version.json' -UseBasicParsing).Content
(Invoke-WebRequest 'https://asterdrop.cn/assets/js/config.js' -UseBasicParsing).Content
Invoke-RestMethod 'https://api.github.com/repos/JASON-SHEN-0225/Aster/releases/latest'

# 哈希
Get-FileHash .\Aster.exe -Algorithm SHA256
```

---

## 9. 4.2.0 交接时的待办 / 暂停事项 / 下一步线索

### 9.1 已交付（4.2.0）
- 双端指针驱动底部导航惯性动效、桌面端开关点击修复；构建了新版 exe/安装包/APK；更新文档/官网/根目录产物；Git push 并创建 `V4.2.0` Release；OSS 20 文件上传校验 + 删除旧 4.1.0 发布文件，最终清单已交付用户。

### 9.2 仍需人工/用户参与
- **4.2.0 原生 APK 真机回归**：用户表示“真机实测你先不用管 我到时候找你你再做测试”；等用户通知。重点回归小米 17 Pro Max 上的底栏拖动/点按、加减速、中间“+”滑过、文件选择、分享入口、前后台传输、覆盖安装。
- 用户可能对 4.2.0 Android 液态玻璃/底栏视觉仍不满意，后续需要继续根据参考视频或酷安 APK 调整。

### 9.3 暂停中：解包酷安 APK 并移植液态玻璃（不要擅自开始）
- 用户原话（2027-01-01）：“你现在做的这一版我还是不满意 我把酷安的apk给你 你能自己解包找到实现液态玻璃的代码并移植过来吗”；随后：“你先不用做这个 你在工作区新建一个AGENTS.md 把这个项目的一切写进去 我准备让另外一个ai接手这个项目 但是我还是会使用你 所以你要求之后工作的每个ai都把自己对项目的贡献写进去 方便随时接手”。
- 当前没有酷安 APK 文件，没有开始任何解包/移植。未来若用户重启：
  1. 索要 APK 路径、版本、架构；确认是否仅 Android、版本号策略、真机测试安排。
  2. 反编译分析（jadx/apktool 等，本机是否安装需检查）定位液态玻璃实现；注意常见实现可能在 AGSL/RuntimeShader、`RenderEffect`、`Backdrop`、自定义 View/Compose 动态模糊/折射/色散，以及可能混淆的类名；不要承诺一定能完整提取。
  3. 目标是理解原理后在 Aster 项目重写有效实现，避免直接复制专有代码/资源；实现后须重新构建 APK、官网、更新日志与 OSS/GitHub（按用户当次要求）。

---

## 10. 贡献日志（所有接手 AI 必须追加，只增不删）

### 10.1 追加规则

每次工作结束（或阶段节点）在本节末尾追加一条记录，使用以下模板；如果只做阅读/分析也要记录。禁止删除/改写既有条目。若更新了项目关键信息，同时更新正文相应章节并修改文首“最后更新”日期。

```markdown
### YYYY-MM-DD — 版本/主题 — 负责 AI
- 任务来源：用户原话摘要/需求链接
- 改动范围：桌面端 / Android / 官网 / 文档 / 发布 / 仅分析
- 关键改动：
  - ...
- 涉及文件：
  - `path` — 说明
- 验证：
  - 构建 / 测试 / 截图 / 真机（未测要写明）
- 发布状态：
  - Git commit/tag/push：...
  - GitHub Release：...
  - OSS：上传/删除/线上校验/给用户的替换清单...
  - 版本号：...
- 遗留 / 待用户确认：
  - ...
```

### 10.2 历史贡献记录

> 早期 2.0–3.1.1 的提交者为前序 AI/作者（Git 记录用户名 `JASON-SHEN-0225`，本文件无法区分具体 AI 身份，按时间与版本归档）。4.1.0 起为当前工作区内的 AI 协作产出。

#### 2026-11-21 ~ 2026-12-11 — Aster 2.0 → 4.0.0 — 前序 AI / 作者
- 从 Initial commit（2.0）迭代到 3.0.0/3.0.1/3.1.1：WebView 手机端、手机分享、后台上传、取消任务、更新检查/本地安装、透明图标、官网 OSS 下载与 SHA256。
- 4.0.0：air/ink 重设计、Android 原生 Compose UI、桌面端 PySide6 新界面、更新器、全局历史删除、下载页/图标/截图；后续 4.0.1 修复。
- 关键提交（见 `git log`）：`df764f0`、`24abb9e`、`0f8c521`、`db12ca8`、`2dc74fa` 等；详细测试见 `docs/TESTING.md`。

#### 2026-12-20 — Aster 4.1.0 — 本工作区 AI
- 桌面端：无边框圆角窗口 + Windows DWM 系统亚克力背景、去掉原生标题栏、底部居中胶囊导航（发送/传输/历史/设置）、“连接手机”卡片并入首页、移除设备独立页、浅/深色自绘控件与主题图标重做。
- Android：接入 `AndroidLiquidGlass`（`backdrop`）做按钮/分段/滑块/底栏玻璃效果；底部导航改为 4 槽 LiquidBottomTabs 风格放大镜指示器（页面+图标层合成 backdrop、按压放大、拖动跟手、松手回弹）；调高边缘折射/色散；版本 4.1.0 / versionCode 40100。
- 官网/文档/更新日志同步；构建 exe/安装包/APK；Git push，新增 tag 与 Release `V4.1.0`；官网 OSS 全量更新并告知用户替换清单（历史，后续版本已覆盖）。
- 验证：桌面离屏/实窗截图与点击检查；APK 编译/签名/zipalign；真机由用户测试。

#### 2026-12-25 — Aster 4.0.1 → 4.1.1 — 本工作区 AI
- 4.0.1：修复历史表头配色/对比度、加大窗口按钮并重画清晰图标、HTTP/HTTPS 开关与主题滑块 QSS/QColor 热修（修复不可读/不可用）、发送首页压缩布局/手机连接卡片、移除设备页、补充按钮弹簧/页面过渡；Android 修复底栏放大镜加号空白、真机/滑动验证；覆盖发布 4.0.1（用户未要求 push）。
- 4.1.1（用户纠正版本号）：边缘折射增强、触点瞬间展开不等长按、中间加号区域滑动时正常显示放大加号与折射；桌面端参考 `guanmo-ai/ui-moments` 重做底部导航（指针驱动/弹簧/标签让位/按下胀大）、果冻主题开关、弹性页面切换、复制反馈；Android 修复分段控件/滑块/按钮/底栏动效与加载；构建并发布 4.1.1，更新官网/Changelog/OSS/GitHub Release `V4.1.1`；用户确认“这次版实现挺好的”但后续仍要求改进。
- 验证：桌面离屏驱动 + 真实点击；Android assembleRelease/签名/zipalign（无真机）。

#### 2026-12-25 — Aster 4.2.0 — 本工作区 AI
- 依据用户提供的酷安导航演示视频（`7572.mp4`，及此前 `7561.mp4`）实现“松手/停止拖动惯性 + 拖动时底栏小范围同向移动 + 点按序列（放大→丝滑滑行→抵达后缩小）”；参考 `guanmo-ai/ui-moments` 精修按钮/滑块/分段/页面过渡。
- Android：`NativeComponents.kt` 重写 `FloatingBottomNav` 指针驱动交互（按下即放大、速度拉伸/压扁、底栏让位 5dp、fling 惯性、点击切换序列、中间“+”是快捷文件选择）；`LiquidGlass.kt` 调整折射/色散及滑块/开关玻璃层；`MainScaffold.kt` 页面弹簧/淡入切换；`NativeTheme.kt` 按钮/ink 组件支持 leading icon/flight key/pulse；`SendScreen.kt` 快捷加号回传文件选择；版本 4.2.0 / versionCode 40200。
- 桌面端：`widgets.py` 的 `BottomNav` 重写为 15ms 物理步进（按下胀大、拖动拉伸+标签让位、松手惯性预测回弹、点击先放大再滑行并提交后缩小）；`ThemeSwitch` 果冻化；`PressFeedbackFilter`/`Toast`/`main_window.py` 页面过渡、`SchemeSwitch`/`ThemeSwitch` 点击修复与 `glass.TitleBar` 忽略子控件；底部导航保持 4 标签。
- 上传 OSS：20 个更新文件（根文件 5、assets 9、tools 1、releases 5）上传校验成功，删除旧 `Aster-Setup-4.1.0.exe`、`Aster-4.1.0-release.apk`；线上 `version.json` 4.2.0。
- Git：`eb55219`（4.2.0 发布）+ `02903bd`（松手立即提交/桌面顶栏点击修复）；push main，tag/Release `V4.2.0`，Release 附件 3 个产物；根目录/installer/android dist/website/releases/docs/更新日志同步 4.2.0 哈希。
- 验证：桌面离屏驱动、真实窗口点击 HTTPS/主题截图、安装包/EXE/APK 哈希校验；APK 编译/签名/zipalign（未真机）。`docs/TESTING.md` 未重写全部测试记录，后续接手需补测/说明。
- 遗留：用户对 Android 视觉仍不满意（见 §9.3）；4.2.0 原生 APK 真机回归待用户通知。

#### 2027-01-01 — 文档交接：新增 AGENTS.md — 本工作区 AI
- 任务来源：用户要求“在工作区新建一个 AGENTS.md 把这个项目的一切写进去 我准备让另外一个ai接手这个项目 … 要求之后工作的每个ai都把自己对项目的贡献写进去 方便随时接手”；酷安 APK 解包任务暂缓（用户：“你先不用做这个”）。
- 改动范围：仅文档（新增根目录 `AGENTS.md`），未改任何产品代码/构建产物/版本号，未重新构建、未改动 Git/OSS/GitHub。
- 内容：项目概览、当前 4.2.0 状态与哈希、目录/模块架构、构建与测试、完整发版 Runbook、OSS 更新与验证流程、已知坑、视觉交互现状、待办与贡献日志规则；汇总了历史版本（4.0.0→4.2.0）与本工作区 AI 的贡献。
- 验证：人工核对关键事实与路径（`aster/__init__.py` 4.2.0、Android 40200、installer 4.2.0、Git HEAD `02903bd`、GitHub Release V4.2.0、website 4.2.0 配置）；`AGENTS.md` 尚为未跟踪文件，未 commit/push。
- 遗留：其他 AI 接手前可直接阅读本文件；若后续发版，请按 §5 更新正文与文首日期，并在本节追加新的贡献条目。

---

*本文件由当前接手 AI 维护。若你（下一个 AI）完成了任何工作，请立即在 §10 末尾追加你的贡献记录，再交付给用户。*

#### 2027-01-01 — Aster 4.2.0 项目阅读与交接 — Codex
- 用户要求先了解项目信息。本次阅读了交接文件、README、更新日志、架构、协议、Android、测试、测速与官网说明，仅在 `AGENTS.md` 第 10 节追加此记录。
- 本地核对了桌面、安装器、Android 和官网的版本配置，均为 4.2.0（Android 40200）。根目录三个发布文件的 SHA-256 与 `website/version.json` 和 `website/releases/SHA256SUMS.txt` 一致。本地 `main` 和标签 `V4.2.0` 指向 `02903bd`。
- Android 入口为 `nativeui.NativeActivity`，原生端通过 `NativeApi.kt` 访问桌面端接口。架构与测试文档含旧版内容，官网目录未纳入 Git，CI 仍引用其中的检查脚本。
- 未构建、运行测试或进行真机验证，未提交、推送、改动或在线核验 GitHub Release 与 OSS。真机回归和暂停中的液态玻璃任务均待用户通知。


#### 2027-01-01 — Aster 4.2.1 四端改版与本地交付 — Codex
- 用户要求根据参考视频重做液态玻璃，审美参考苹果官网，统一 Windows、APK、内置手机网页和官网。用户确认本地覆盖、暂不对外发布，测试后保持 Aster 关闭。
- 桌面改动涉及 `aster/gui/app.py`、`theme.py`、`widgets.py`、`main_window.py`、`dialogs.py`、新增 `lens.py`、依赖清单和 `tools/nav_smoke.py`。重排发送页与设备区，改进小窗口、地址复制、二维码对比、深浅主题、导航采样与回弹。
- Android 改动涉及 `NativeTheme`、`NativeComponents`、`NavigationMotion`、`LiquidGlass`、`MainScaffold`、`ConnectScreen`、`SendScreen`、`aster_prism.xml` 和导航单测，调整扫码与发送层级，按手指速度双向形变，分离磨砂轨道和图标采样，保留中央加号快捷操作。
- 手机网页更新 `aster/webui/index.html`、`theme-4.css`、`manifest.webmanifest`、`sw.js`，新增 `dock.js` 与 `icons/prism.svg`。官网换用新截图和中英文文案，重排首页、下载页、404，补上 SHA-256 复制事件，加入桌面动效演示。品牌星芒由项目内矢量路径绘制，未调用 DeepSeek，未使用外部密钥。
- 同步 `aster/__init__.py`、Android Gradle、安装器两个脚本、README、`docs/` 架构、Android 和测试说明、截图、`更新日志.txt` 和本地官网配置。根目录、dist、website/releases 只留本次版本。
- 验证通过：Python 19 项，Android JVM 36 项，Qt 离屏深浅主题及导航、最小窗口与队列、打包实窗鼠标消息触发协议和主题开关及切页，内置网页配对、上传与接收邀请，Android aapt、原签名与 zipalign。官网两种语言各 233 个词条，检查窄屏换行、切换预览、视频、模拟剪贴板及本地下载三件套 SHA-256，旧下载地址本地返回 404。
- 发布状态：仅本地 4.2.1，Android 40201。未 commit、tag、push，未更新 GitHub Release 或 OSS。`build/OSS-4.2.1.txt` 按原本地官网对比列出新增 4、替换 28、删除 2，`build/oss-update/` 仅暂存 32 个上传项。未打 zip。
- 未做 Android 真机或模拟器测试，未执行 Windows 系统安装。APK 实际折射、手感及厂商后台表现仍待用户通知，旧真机截图已在官网标明。未启动暂停中的第三方 APK 解包工作。

#### 2027-01-01 — Aster 4.2.1 同版本本地修订与双向标识 — Codex
- 用户反馈 Android 主题切换后卡片和控件仍保留旧色，要求删去装饰性标题、统一品牌并增加随速度和急停变化的滑块惯性。用户从四版中选定 B 双向，上下交错传输线，确认 4.2.1 / 40201 覆盖本地测试版，暂不发布。
- `tools/make_icon.py` 从矢量路径生成石墨底双向图标，覆盖 `assets/`、Android 启动及通知资源、手机网页图标与官网标识。对照用户提供的 awesome-design-md 和 Motion，使用项目原生实现。未调用外部绘图 API，未使用用户密钥。
- Android 改动涉及 `NativeTheme.kt`、`NativeComponents.kt`、`LiquidGlass.kt`、`MainScaffold.kt`、连接、发送、接收、历史和设置页面，新增 `ControlMotion.kt`、`DragDynamics.kt` 及 `DragDynamicsTest.kt`。主题底色由内容层同步绘制，按压高光、拖动速度与减速回弹独立于真实选值。设置页仅保留功能名，修正断线时电脑名称的回退显示。
- Windows 更新 `aster/__init__.py`、`aster/gui/main_window.py`、`widgets.py`、`theme.py`、`dialogs.py`，新增 `motion.py`，扩展 `tools/nav_smoke.py`。处理主题切换后图标与行内颜色，增加拖动、急停和按压反馈。测试中发现自定义图形特效绘制可能崩溃，移除该方案，改由按钮直接绘制，按压与释放复测通过。
- 手机网页更新 `aster/webui/` 的页面、主题、app.js、dock.js、manifest 和 sw.js。底栏、发送类型及外观选项共用指针处理，缓存改为 `aster-shell-v12-4.2.1`。本地 `website/` 更新首页、下载、404、样式、脚本、双语文案、图标、截图、导航演示、校验工具和版本清单。补齐四个桌面页面的八种主题预览。同步 README、更新日志、架构、Android 与测试文档、截图和本交接文件。
- 验证通过。Python 端到端及更新测试 19 项，Qt 离屏交互、停用定时更新后切换主题、设备和队列保留、按钮与导航测试、打包实窗 HTTP/HTTPS 和深浅色切换及设置页。Android 发布构建、42 项 JVM 测试、aapt、原签名证书、zipalign 通过。Edge 本机配对、512 KiB 上传、接收邀请、主题和触摸拖动通过。官网中英文各 233 键，抽查 320 至 1440 像素宽度，检查预览、视频、模拟复制完整校验值、本地下载和两条旧路径 404。
- 交付状态。根目录、各 dist、官网 releases、更新日志、下载配置、增量目录的三件套及 SHA-256 已核对。`build/OSS-4.2.1.txt` 以本机 4.2.0 快照为基准，新增 7、替换 34、待删 2，`build/oss-update/` 暂存 41 项。未制作官网压缩包，未 commit、tag、push 或更新 GitHub Release，未上传、删除或核验线上 OSS。交付时 Aster 关闭。
- 未做 Android 真机或模拟器测试，仍需实机确认截图中的混色问题、折射及手感。官网 Android 区保留已注明的早期真机截图。未执行 Windows 系统安装，未启动暂停的第三方 APK 解包事项。

#### 2027-01-01 — Aster 4.2.1 上传 GitHub 并发布 Release — 本工作区 AI
- 任务来源：用户要求查看 Codex 接手后的 4.2.1 更新并把最新版先上传 GitHub（“把他最新更新的一版先上传GitHub”）；仅发布 GitHub，未要求上传 OSS。
- 改动范围：发布 / 文档；未改产品代码、资源或版本号，未重新构建产物。
- 关键改动：
  - 核对 Codex 的 81 个文件改动、版本配置（桌面 4.2.1、Android 40201、installer 4.2.1、官网 config/version.json）与本地三个产物哈希；无构建产物或密钥进入提交。
  - 更新 README、`更新日志.txt`、`docs/TESTING.md` 与 `AGENTS.md` 的发布状态为“已推送 GitHub 并创建 V4.2.1 Release，OSS 尚未上传”；`website/version.json` 与 `build/oss-update/version.json` 补齐 GitHub Release 链接；`build/OSS-4.2.1.txt` 注明 GitHub 已发布。
  - 提交并推送 `main`；创建 annotated tag `V4.2.1` 并推送；通过 GitHub API 创建 Release `V4.2.1` 并上传三件产物。
- 涉及文件：
  - `README.md`、`更新日志.txt`、`docs/TESTING.md`、`AGENTS.md` — 发布状态与贡献记录。
  - `website/version.json`、`website/assets/...`、`build/oss-update/`、`build/OSS-4.2.1.txt` — 本地官网/增量目录，均不在 Git 中。
- 验证：
  - `git diff --check` 通过；`python -m unittest tests.test_update tests.test_e2e -v` 共 19 项通过（首次一项回环连接偶发 WinError 10053，单独重跑 14/14 通过）；`node website/tools/check-site.js` 通过（中英各 233 键）。
  - APK：`aapt` 确认 4.2.1 / 40201 / minSdk 26 / targetSdk 35；`apksigner` 为原 CN=Aster 证书（SHA-256 `c8:14:01:c6:...`）；`zipalign` 通过。
  - GitHub API 公开核对：Release id `506263527`，name/tag 均为 `V4.2.1`，非 draft/非 prerelease；3 个附件状态 `uploaded`，大小与 GitHub 计算的 sha256 摘要均与本地一致：`Aster.exe` 48,863,482 B / `bf1b3932…fb8275`，`Aster-Setup-4.2.1.exe` 50,374,853 B / `29af49a2…77a2e0`，`Aster-4.2.1-release.apk` 12,702,693 B / `7ffae4fb…90dd2f`。
  - Android 42 项 JVM 测试、Qt/Edge 实窗与官网渲染验证沿用 Codex 记录，本次未重跑；未做 Android 真机/模拟器测试，未执行 Windows 系统安装。
- 发布状态：
  - Git：`a0485fb release: Aster 4.2.1 four-platform redesign, bidirectional icon and motion polish`（81 files）→ `89e130f docs: mark Aster 4.2.1 published to GitHub`（README/更新日志）；tag `V4.2.1` 指向 `89e130f` 并已推送，`origin/main` 在 `89e130f`。本贡献日志为随后单独提交的文档记录。
  - GitHub Release：https://github.com/JASON-SHEN-0225/Aster/releases/tag/V4.2.1 （2027-01-01T08:14:01Z 发布，3 附件：`Aster.exe`、`Aster-Setup-4.2.1.exe`、`Aster-4.2.1-release.apk`）。
  - OSS：未上传、未删除任何对象；线上仍为 4.2.0。`build/OSS-4.2.1.txt` 与 `build/oss-update/`（新增 7、替换 34、待删 2）保留供后续 OSS 发布；未给用户新的线上替换清单（与 4.2.1 本地暂存一致）。
  - 版本号：4.2.1 / Android versionCode 40201。
- 遗留 / 待用户确认：
  - OSS 官网尚未更新；当前 4.2.1 与先前本地测试版同版本号，已有 4.2.1 客户端不会自动提示升级，需手动覆盖安装。
  - 4.2.1 Android 真机/模拟器回归、Windows 安装程序实测仍待用户通知；本次不涉及时暂停的第三方 APK 解包任务。
