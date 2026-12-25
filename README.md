# Aster · 星流 4.2.0

**局域网文件流转，快而克制。**

Aster 是一个自研局域网文件互传工具，当前提供桌面端、手机网页端与原生 Android APK：

- **桌面端**：`Aster.exe`，PySide6 原生窗口，内置 HTTP/HTTPS 服务和手机网页。
- **手机端**：电脑托管的网页 + Android 原生 Compose APK；扫码连接，上传/接收文件。

> 命令行版已移除。项目不再构建 `AsterCLI.exe`、TUI 或命令行启动脚本。

![Aster GUI](docs/screenshots/gui-window.png)

## 下载

构建产物体积较大，**不提交到仓库**（已写入 [`.gitignore`](.gitignore)），统一发布在[官网下载页](https://asterdrop.cn/download.html)与 [Releases](https://github.com/JASON-SHEN-0225/Aster/releases)：

| 文件 | 说明 |
|---|---|
| `Aster-Setup-4.2.0.exe` | Windows 安装包，含防火墙规则与资源管理器右键 |
| `Aster.exe` | 免安装桌面端 |
| `Aster-4.2.0-release.apk` | Android APK |
| `SHA256SUMS.txt` | 下载校验值 |

从源码运行或自行打包见 [开发与构建](#开发与构建)。

## 功能

- 电脑 ↔ 电脑、手机 ↔ 电脑文件互传
- 多文件、文件夹、断点续传、SHA-256 校验
- HTTP `47820` / HTTPS `47821` 同时监听
- 自签名 HTTPS，可记住优先协议
- 资源管理器右键 **发送到 Aster**，进入预传输队列
- 接收确认、自动接受、PIN、网页配对码
- 实时速度、进度、平均速度、历史
- 浅色 / 深色主题、托盘、开机自启
- 手机网页 + 原生 APK：air / ink / jade 视觉，浮动玻璃导航
- 桌面端无边框圆角窗口，Windows 11 亚克力（DWM）液态玻璃材质，底部居中胶囊导航（发送 / 传输 / 历史 / 设置），首页直接提供「连接手机」二维码与地址卡片
- 桌面端 4.2.0 底部玻璃胶囊导航升级为指针驱动的 15ms 物理步进：按下先胀大，拖动时标签栏随方向让位，松手继承速度滑向预测槽位并惯性回弹；点按其他标签按「放大—滑行—切换—缩小」序列完成，不再瞬间跳转；保留 ui-moments 风格的果冻主题开关、弹性页面切换与复制成功反馈
- Android 端基于 AndroidLiquidGlass（backdrop）的真实采样液态玻璃：按钮、分段控件、滑块与底部胶囊导航；4.2.0 底部导航改为指针驱动的惯性交互：按住立即放大并随速度拉伸、压扁，标签栏向拖动方向最多让位 5dp；松手预测落点并注入初速度滑行回弹；直接点按先原地放大、再丝滑滑行、抵达后提交切换并缩小；滑过中间「+」落点会吸附到较近标签而不误触快捷选择
- Android 端「+」快捷发送文件、更强的滑块/开关环绕式色散折射光，快捷加号区域在手指滑过时正常显示放大加号与折射；按钮、分段控件、滑块与页面切换均带弹簧/拉伸/飞入动效；设置页可调玻璃强度并实时预览
- 原生 Android APK：系统分享/微信“用其他应用打开”直接加入待发送队列
- APK 设备命名（系统名优先，可改名），网页端显示“网页端设备#随机编号”
- 电脑端右上角深浅色滑块，一键切换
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

### 4.2.0 惯性液态动效

桌面端使用无边框圆角窗口、DWM 亚克力背景与自绘高光，导航为底部居中胶囊；4.2.0 将底座改为带惯性滑行、标签栏让位与「放大—滑行—切换—缩小」点按序列的物理动效，并保留果冻主题开关、弹性页面切换与复制成功反馈。Android 端基于 AndroidLiquidGlass 的 backdrop 方案实现真实背景采样、透镜折射、色散与动态高光，底部导航采用官方 LiquidBottomTabs 风格指示器；4.2.0 新增拖动速度驱动的拉伸/压扁、底栏跟随、松手速度继承与预测落点吸附，点按其他标签先放大再滑行、抵达后才切换并缩小；滑块与开关四周保持更强的 iOS 同款环绕式色散折射光，按钮/分段/滑块与页面切换均有弹簧动效。截图见 `docs/screenshots/`（APK 截图沿用既有真机素材，4.2.0 本轮未做新的真机截图）。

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
├── website/               静态官网（零依赖 HTML/CSS/JS）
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

从[官网下载页](https://asterdrop.cn/download.html)或 OSS `releases/` 下载 `Aster-Setup-4.2.0.exe`，双击安装，UAC 点「是」。安装包**只包含 `Aster.exe`**（开发文档、截图、启动脚本都不打包，也没有组件选择页）。安装器会：

- 安装到 `C:\Program Files\Aster`
- 添加 Windows 防火墙规则：TCP 47820/47821、UDP 47820
- 注册资源管理器右键 **发送到 Aster**
- 创建开始菜单 / 桌面快捷方式
- 保留 `%APPDATA%\Aster` 与 `Downloads\Aster`

免安装也可以直接双击 `Aster.exe`，首次在设置里配置防火墙；从源码运行时用 `python run_gui.py` 或 `start-aster.bat` 启动。

### 连接手机

1. 手机和电脑连同一个 Wi-Fi。
2. 打开 GUI，在首页中部的「连接手机」卡片点「显示二维码」（也可直接点「打开网页」）。
3. 手机扫码，或访问 `http://电脑IP:47820/?pair=配对码`。
4. 首次进入自动配对；HTTPS 需要接受自签名证书。
5. Android 原生 APK 首次启动停在连接页；扫码或输入地址 + 配对码连接。桌面端更新 exe 后不需要重装 APK，重新扫码即可。
6. APK 支持从微信/文件管理器分享文件到 Aster，连接后自动加入手机端待发送队列。

### 资源管理器右键

首次启动 GUI 会自动注册当前用户右键菜单：

- 右键文件/文件夹 → **发送到 Aster**
- Windows 11 收在 **显示更多选项** 内
- 已在运行：直接进入「预传输队列」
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
- 测试：`python -m unittest tests.test_e2e -v`（14 个端到端用例，约 25 秒）
- 3.x WebView APK 曾在 Xiaomi 17 Pro Max / Android 17 实测 2 GB 后台上传；4.2.0 原生 APK 尚未做真机回归
- 本机有系统代理时先设置 `$env:NO_PROXY="127.0.0.1,localhost"`，否则网页用例会走代理超时
- GitHub Actions 会在 Windows 上运行同一套测试，并检查官网的 i18n 与静态资源引用

## 已知限制

- Windows 11 旧式右键菜单默认收在「显示更多选项」
- 免安装版若不安装防火墙规则，手机可能无法发现/访问
- APK 为原生 Compose 应用，电脑端 Aster 必须运行
- APK 启动停在连接页，不自动扫码；扫码按钮可随时调用相机
- HTTPS 为自签名证书，首次需手动接受
- 4.2.0 桌面端为 DWM 亚克力 + 自绘液态玻璃；Windows 10 或系统不支持时退化为半透明玻璃样式
- 原生 APK 的后台传输依赖前台服务；不同厂商省电策略仍可能影响长时间传输
- 4.2.0 原生 APK 已完成编译与签名（versionName 4.2.0 / versionCode 40200，SHA-256 见 `docs/ANDROID.md`；本次覆盖 4.1.1 与更早发布文件）；按约定暂未做真机测试，真机回归待后续通知

## 作者

- 仓库：[JASON-SHEN-0225/Aster](https://github.com/JASON-SHEN-0225/Aster)
- 作者：[JASON-SHEN-0225](https://github.com/JASON-SHEN-0225)
- Email：jasonshen0225@163.com

## License

MIT，详见 [`LICENSE`](LICENSE)。
