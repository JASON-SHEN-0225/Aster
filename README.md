# Aster · 星流 4.2.1

**局域网文件互传**

在同一局域网内连接两台电脑，或用手机扫描电脑上的二维码，直接传输文件、文件夹和文本。Windows 桌面端内置手机网页，Android 版另支持系统分享与后台传输。

> 命令行版已移除。项目不再构建 `AsterCLI.exe`、TUI 或命令行启动脚本。

![Aster GUI](docs/screenshots/gui-window.png)

## 下载

4.2.1 已发布到 GitHub，覆盖此前的本地同版本构建。已有 4.2.1 不会收到同版本升级提示，请手动覆盖安装。构建产物不提交到仓库，可从 [GitHub Releases](https://github.com/JASON-SHEN-0225/Aster/releases/tag/V4.2.1) 获取；官网下载页以 https://asterdrop.cn/download.html 线上内容为准。

| 文件 | 说明 |
|---|---|
| `Aster-Setup-4.2.1.exe` | Windows 安装包，含防火墙规则与资源管理器右键 |
| `Aster.exe` | 免安装桌面端 |
| `Aster-4.2.1-release.apk` | Android APK |
| `SHA256SUMS.txt` | 下载校验值 |

本次本地构建的 SHA-256 见 [更新日志](更新日志.txt)。从源码运行或自行打包见 [开发与构建](#开发与构建)。

## 功能

- 电脑 ↔ 电脑、手机 ↔ 电脑文件互传
- 多文件、文件夹、断点续传、SHA-256 校验
- HTTP `47820` / HTTPS `47821` 同时监听
- 自签名 HTTPS，可记住优先协议
- 资源管理器右键 **发送到 Aster**，进入待发队列
- 接收确认、自动接受、PIN、网页配对码
- 实时速度、进度、平均速度、历史
- 浅色 / 深色主题、托盘、开机自启
- Windows 首页并排显示文件投放和手机连接，支持选取文件、文件夹、文本与剪贴板
- 手机网页与 Android 提供扫码配对、文件选择与传输进度，Android 中间的「+」可快速选择文件
- Windows 和 Android 的底部导航支持点按、拖动和松手回弹，手机网页使用可拖动的三项底栏
- 原生 Android APK：系统分享/微信“用其他应用打开”直接加入待发送队列
- APK 设备命名（系统名优先，可改名），网页端显示“网页端设备#随机编号”
- 电脑端右上角的主题开关支持点按和拖动
- 传输任务取消 / 取消全部，覆盖发送、接收和等待确认
- APK 退后台继续传输，通知中心显示进度、速度并支持取消
- 桌面端与 APK 启动自动检查更新，设置内可手动检查
- 更新包本地下载、SHA-256 校验后安装，完成后自动重启（桌面/APK）
- 电脑端更新按钮固定宽高，长进度不再挤压文字

## 预览

| 桌面端 | 手机端 |
|---|---|
| ![GUI](docs/screenshots/gui-home.png) | ![手机](docs/screenshots/mobile-home.png) |

| 手机设置 | 接收 |
|---|---|
| ![手机设置](docs/screenshots/mobile-settings.png) | ![接收](docs/screenshots/mobile-offer.png) |

### 4.2.1 界面与导航

Windows、Android、手机网页和官网采用统一的蓝色操作按钮、冷白与石墨灰底色、石墨底双向传输标识。Windows 按系统可用字体回退，Android 沿用系统中文字体并调整标题字重与行距。

桌面端使用 Qt 绘制两层导航图文，Pillow 网格仅对镜片覆盖的区域变形、分色。Android 使用 Compose 和 backdrop，分别记录页面、磨砂底栏、图标和快捷加号。网页端使用 CSS 背景模糊和裁剪放大。平台之间的渲染能力和触摸手感存在差异。

主题切换时，按钮、图标、文字和卡片同步换色，待发队列和设备选择保持不变。导航和滑块按实际拖动速度与减速幅度回弹。玻璃强度由手指位置决定，惯性只影响镜片显示。

截图见 `docs/screenshots/`。桌面和手机网页使用测试数据，APK 为历史真机素材。4.2.1 已发布到 GitHub；官网 OSS 部署状态以 https://asterdrop.cn 线上内容为准。

## 仓库结构

```text
Aster/
├── aster/                 桌面端（GUI、HTTP/HTTPS 服务、协议、TLS、Web UI）
│   ├── gui/               PySide6 窗口、控件与主题
│   └── webui/             手机网页（PWA）
├── android/               Android 原生 Compose APK（Gradle / Kotlin）
├── assets/                桌面端图标与打包素材
├── docs/                  协议、架构、测试、测速、安卓说明、设计稿与截图
├── installer/             Inno Setup 安装包脚本
├── tests/                 端到端测试（unittest）
├── tools/                 基准测试、GUI 冒烟、浏览器探针等开发工具
├── website/               本地静态官网（该目录未纳入 Git）
├── build.ps1              打包 Aster.exe
├── run_gui.py             源码启动入口
├── requirements.txt       运行依赖
├── requirements-dev.txt   打包依赖
├── start-aster.bat        Windows 启动器
└── LICENSE
```

构建产物（`Aster.exe`、`installer\dist\`、`android\dist\`）不参与版本控制，见上文「下载」。

## 快速开始

### 安装

核对校验值后运行 `Aster-Setup-4.2.1.exe`。安装包**只包含 `Aster.exe`**（开发文档、截图、启动脚本都不打包，也没有组件选择页）。安装器会：

- 安装到 `C:\Program Files\Aster`
- 添加 Windows 防火墙规则：TCP 47820/47821、UDP 47820
- 注册资源管理器右键 **发送到 Aster**
- 创建开始菜单 / 桌面快捷方式
- 保留 `%APPDATA%\Aster` 与 `Downloads\Aster`

免安装也可以直接双击 `Aster.exe`，首次在设置里配置防火墙；从源码运行时用 `python run_gui.py` 或 `start-aster.bat` 启动。

### 连接手机

1. 手机和电脑连同一个 Wi-Fi。
2. 打开 GUI，在首页的「连接手机」卡片点「显示二维码」（也可直接点「打开网页」）。
3. 手机扫码，或访问 `http://电脑IP:47820/?pair=配对码`。
4. 首次进入自动配对；HTTPS 需要接受自签名证书。
5. Android 原生 APK 首次启动停在连接页；扫码或输入地址 + 配对码连接。手机网页随桌面端更新，原生界面更新需要安装新版 APK。
6. APK 支持从微信/文件管理器分享文件到 Aster，连接后自动加入手机端待发送队列。

### 资源管理器右键

首次启动 GUI 会自动注册当前用户右键菜单：

- 右键文件/文件夹 → **发送到 Aster**
- Windows 11 收在 **显示更多选项** 内
- 已在运行：直接进入「待发队列」
- 未运行：自动启动 GUI 并入队
- 设置页「资源管理器右键」可重新注册

## 接收与下载

- 手机点「接收」后 **自动开始下载并保存**，不需要再点一次「保存」
- 接收卡片显示实时进度、速度、剩余时间
- 下载中可点「取消下载」，服务端会立即关闭传输流
- Android APK 的 HTTP/HTTPS 下载统一走自研前台下载服务：避开系统 `DownloadManager` 先快后停，并支持进度/取消清理；网页一次触发多个文件时会排队保存
- 电脑接收由 GUI 写入接收目录，默认 `%USERPROFILE%\Downloads\Aster`

## 速度显示

- 传输中：实时平滑速度
- 传输完成：保留平均速度，不再显示 0
- 小文件也会用平均速度兜底
- 小文件速度包含连接/确认/校验耗时，数字会偏低；大文件接近实际吞吐

## 目录

| 内容 | 路径 |
|---|---|
| 配置 / 历史 / 证书 | `%APPDATA%\Aster` |
| 接收文件 | `%USERPROFILE%\Downloads\Aster` |
| 右键队列 | `%APPDATA%\Aster\inbox` |
| 临时分片 | `%APPDATA%\Aster\tmp` |

## 开发与构建

需要 Windows 10/11 与 Python 3.10+（GUI、防火墙和右键菜单依赖 Windows）。

```powershell
python -m pip install -r requirements.txt -r requirements-dev.txt
python run_gui.py
powershell -ExecutionPolicy Bypass -File build.ps1
powershell -ExecutionPolicy Bypass -File installer\build-installer.ps1
```

- `build.ps1` 只构建桌面端 `Aster.exe`，产物在根目录与 `dist\`
- 安装包脚本在 `installer\`，产物写入 `installer\dist\`（不提交）
- APK 构建与已知限制见 [`docs/ANDROID.md`](docs/ANDROID.md)；release 签名读取 `android/keystore.properties`（不提交，模板见 [`android/keystore.properties.example`](android/keystore.properties.example)）
- 测试：`python -m unittest tests.test_e2e -v`，另运行 python -m unittest tests.test_update -v 和 python tools/nav_smoke.py
- 3.x WebView APK 曾在 Xiaomi 17 Pro Max / Android 17 实测 2 GB 后台上传；4.2.1 原生 APK 尚未做真机回归
- 本机有系统代理时先设置 `$env:NO_PROXY="127.0.0.1,localhost"`，否则网页用例会走代理超时
- 官网使用 node website/tools/check-site.js 本地检查。GitHub Actions 的 website 任务仍引用这个未入库的目录

## 已知限制

- Windows 11 旧式右键菜单默认收在「显示更多选项」
- 免安装版若不安装防火墙规则，手机可能无法发现/访问
- APK 为原生 Compose 应用，电脑端 Aster 必须运行
- APK 启动停在连接页，不自动扫码；扫码按钮可随时调用相机
- HTTPS 为自签名证书，首次需手动接受
- 4.2.1 桌面端为 DWM 亚克力 + 自绘液态玻璃；Windows 10 或系统不支持时退化为半透明玻璃样式
- 原生 APK 的后台传输依赖前台服务；不同厂商省电策略仍可能影响长时间传输
- 4.2.1 原生 APK 沿用原签名和 versionCode 40201，尚未做真机回归。验证记录见 `docs/ANDROID.md`。

## 作者

- 仓库：[JASON-SHEN-0225/Aster](https://github.com/JASON-SHEN-0225/Aster)
- 作者：[JASON-SHEN-0225](https://github.com/JASON-SHEN-0225)
- Email：jasonshen0225@163.com

## License

MIT，详见 [`LICENSE`](LICENSE)。
