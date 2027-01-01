# Aster 4.2.1 本地验证（2027-01-01）

- `python -m unittest tests.test_e2e tests.test_update -v` 通过 19 项。Python 编译检查通过。
- Qt 离屏覆盖 1160×780 和 1040×700 两种窗口。停止定时刷新后，逐次切换深浅主题，检查设备、待发队列、卡片、开关与已选设备。回归主按钮按下和松开的绘制。`python tools/nav_smoke.py` 覆盖底栏点按、拖动、切页时机、中途接管、急停和慢拖、左右方向、主题开关拖动与即时换色。
- 使用独立数据目录运行打包后的便携版。确认 ping 版本、内置网页资源、HTTP 与 HTTPS 切换、深浅色开关和设置页。对实际窗口发送鼠标消息并截图。测试后已退出。Inno Setup 安装包检查版本和 SHA-256，未执行系统安装。
- Android JVM 42 项通过。发布构建、aapt、apksigner v2 原证书及 `zipalign -c 4` 通过。未做真机或模拟器验证。JVM 验证手势计算和弹簧位移，无法代替实际设备上主题切换、玻璃折射及触摸表现的验证。
- Edge 无头浏览器访问本机回环服务。配对、上传 512 KiB、显示接收邀请、设置抽屉均通过。390×844 视口用模拟触摸快拖和慢拖 121 CSS 像素，急停后镜片继续移动约 12 像素，慢拖停住时未观察到明显偏移，松手均选中接收。分别来回拖动文件与文本、浅色与深色。三次切换主题后，抽查控件即时颜色和 420 ms 后的颜色一致。
- 官网中英文各 233 个词条。检查 320 至 1440 像素视口、四个桌面页面的两种主题、快速切换预览、手机预览、FAQ 及 8.4 秒导航演示播放。模拟剪贴板核对三个完整 SHA-256。通过回环 HTTP 下载三件套并与根目录、各 dist、官网清单和暂存文件逐字节核对哈希。两个 4.2.0 旧路径在本地返回 404。截图使用演示数据。视频由 Qt 控件离屏录制，使用模拟指针。
- 4.2.1 已推送 GitHub（tag / Release `V4.2.1`），尚未上传 OSS。以下仅保留 3.1 的历史记录。

# 测试记录（Aster 3.1）

测试环境：Windows 11 专业版 10.0.26300、Python 3.10.6、Node 24、PySide6 6.12、Microsoft Edge（无头 CDP 驱动，390×844 手机视口）、JDK 17、Android SDK 35。

## 1. 自动化端到端测试

```powershell
python -m unittest tests.test_e2e -v
```

结果：**14/14 通过，约 16 秒**。

| 用例 | 覆盖点 | 结果 |
|---|---|---|
| `test_file_text_roundtrip` | 文件 + 文本、SHA-256、历史、剪贴板记录 | 通过 |
| `test_folder_dedup_and_empty` | 文件夹相对路径、同名去重、零字节文件 | 通过 |
| `test_resume_from_offset` | 只传一半后按 offset 续传、完整性 | 通过 |
| `test_reject_then_pin` | 手动拒绝、错误 PIN、正确 PIN + 手动接受 | 通过 |
| `test_web_pair_upload_and_offer_download` | 配对码、手机上传、offer、Range 下载 | 通过 |
| `test_web_offer_cancel_download` | 手机端取消 offer 下载、服务端状态与关闭流 | 通过 |
| `test_web_upload_cancel_and_cancel_all` | 上传中取消、取消全部、临时分片清理、410 拒绝续传 | 通过 |
| `test_web_device_client_and_rename` | APK/网页 client 字段、服务端改名 | 通过 |
| `test_cancel_transfer_event_registry` | 按任务 ID 取消注册表 | 通过 |
| `test_update_manifest_and_compare` | 官网 manifest 解析、版本比较、更新判定 | 通过 |
| `test_discovery_announce` | UDP announce 发现 | 通过 |
| `test_peer_hello_and_history` | hello 手动连接、历史 | 通过 |
| `test_text_only_auto_complete` | 纯文本自动完成 | 通过 |
| `test_https_web_and_peer_transfer` | HTTPS ping/静态页、网页 HTTPS 偏好、HTTPS 对等传输 | 通过 |

另做过端口冲突验证：同一端口第二个 `AsterNode` 会明确报“端口被占用”，不会静默抢占。

## 1.1 Android JVM 单测（3.0）

```powershell
cd android
$env:JAVA_HOME="D:\Android\jdk-17"
.\gradlew.bat :app:testDebugUnitTest
```

结果：**33 个测试，0 失败**。覆盖原有地址解析/下载文件名，以及新增的设备名清洗与随机回退、分享文件名清洗、版本比较。

## 1.2 桌面 GUI 离屏冒烟

`tools/gui_smoke.py` 在 offscreen 模式下渲染发送/传输/历史/设置/深色 5 张截图；3.0 另用 build 内临时脚本验证了右上角主题滑块、任务级取消与“取消全部”按钮显隐、更新状态卡片和发现新版本提示。

## 1.3 Android 真机回归（2026-11-27）

设备：Xiaomi 17 Pro Max（`2509FPN0BC`），Android 17，1200 × 2608 @480dpi，无线 adb。

结果：

- 从 2.0.0 `adb install -r` 覆盖升级到 3.0.0 成功，签名一致；
- 启动停在连接页，不自动扫码；动态星标动画正常；
- 手机网页连接成功，设备名显示 `Xiaomi 17 Pro Max`；
- 系统分享文本自动填入文本发送框；真实分享 3.26 MB 图片进入确认文件队列；
- 200 MB 上传 3 秒完成（61.3 MB/s），接收端 SHA-256 一致；
- 2 GB 上传：通知栏 `2% · 66.8 MB/s`、后台 `66% · 70.5 MB/s`；前台进度/速度/剩余时间/取消按钮正常；接收端 SHA-256 一致（`A7C744C1…EA51`），64.9 MB/s / 32 秒；
- 退后台传输继续；**发现并修复“从桌面图标回到 App 会跳回连接页并中断上传”**，修复版复测：回到 App 时 31% 继续，随后完成；
- 未覆盖：小米以外机型、Android 8–12、锁屏/杀进程恢复、通知栏“取消”按钮点击。

真机截图：`docs/screenshots/apk-connect.png`、`apk-share.png`、`apk-transfer.png`、`apk-notification.png`。

## 2. 手机网页真实浏览器测试

启动 `Aster.exe`（或 `python run_gui.py`）后，用 Puppeteer + Edge 在 **390×844、2x DPR、移动/触屏模式** 下执行：

1. 带 `?pair=xxxxxx` 打开页面，自动完成配对；
2. 手机发送文本，电脑剪贴板收到并写入历史；
3. 选择 6 MB 文件，限速 1.5 MB/s 上传，观察进度；
4. 服务端落盘并比对 SHA-256；
5. 切换浅色/深色主题、打开设置抽屉、打开历史抽屉；
6. 打开 HTTPS 开关 → 跳转到 HTTPS 端口（自签名证书警告由用户接受）→ 自动重新配对。

结果：

- 无 `console error`，无失败请求；
- 6 MB 上传 SHA-256 一致：
  `2fb40c0ef3808743b2310c83764ed5588f32132f0c845087ac78945e0ade5705`
- 进度、速度、完成态、历史正确渲染；
- 新配色、首页星轨动画、HTTPS 开关均可见；
- 截图见 `docs/screenshots/mobile-*.png`。

## 3. 电脑 → 手机 offer 测试

用 Python 启动真实 `AsterNode`，再用 Puppeteer 打开网页配对；电脑端调用 `send_to_web` 推文件，手机网页：

1. 出现「待你接收」卡片；
2. 点「接收文件」；
3. 点「保存」，浏览器下载；
4. 下载文件 SHA-256 与源文件一致，offer 状态变为 `completed`。

结果：**通过**，无控制台错误。

## 4. GUI 离屏 / 实际窗口测试

- Qt offscreen 实例化 + 截图：发送页、传输页、历史页、设置页、浅/深主题；
- 实际 `Aster.exe` 启动：窗口标题 `Aster · 星流`、系统托盘、端口 48160/48161 监听；
- GUI E2E：
  - 设备卡片识别第二台电脑；
  - 选择文件 → 目标 → 发送，接收端落盘；
  - 第二台电脑向 GUI 发文件，GUI 弹出接收确认并接受，文件落盘；
  - 关闭窗口后进程仍驻留托盘（未退出）。
- 截图见 `docs/screenshots/gui-*.png`。

## 5. 桌面端打包验收

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

- `Aster.exe`：46 MB，窗口 GUI（无控制台），PySide6 单文件。
- 启动后 HTTP / HTTPS 同时监听，窗口正常渲染。
- 资源管理器右键注册、预传输队列、单实例冷启动入队均已实测。
- 安装包通过 `installer\build-installer.ps1` 重打，包含最新 exe、右键菜单和防火墙规则。

## 6. 大文件测速

1 GiB / 4 GiB，loopback，均做 SHA-256：

| 模式 | 大小 | 耗时 | 吞吐 |
|---|---:|---:|---:|
| HTTP | 1 GiB | 1.31 s | 782.9 MiB/s |
| HTTP | 4 GiB | 5.75 s | 711.8 MiB/s |
| HTTPS | 1 GiB | 2.15 s | 475.6 MiB/s |
| HTTPS | 4 GiB | 8.74 s | 468.4 MiB/s |

结论：HTTPS 不会提速，本次慢约 34–39%。详见 `docs/BENCHMARK.md`。

## 7. 已知限制

1. **防火墙规则需要管理员权限**：安装包会自动添加；免安装版首次打开 GUI 后，在「设置 → 配置 Windows 防火墙」里授权。规则包含 TCP 47820/47821、UDP 47820。
2. **HTTP + PWA 限制**：局域网 `http://IP:47820` 不是安全上下文，浏览器会跳过 Service Worker 和完整 PWA 安装；「添加到主屏幕」只是快捷方式。页面功能不受影响。
3. **HTTPS 自签名**：手机首次访问会提示“连接不是专用连接”，需要点「高级 → 继续访问」。证书不做 CA 校验。
4. **APK**：已生成 debug/release APK；构建步骤见 `docs/ANDROID.md`。
5. **手机端上传不做浏览器端全文件 SHA**：只做长度校验；电脑端对等传输有 SHA-256。
6. **大文件测速是 loopback 上限**：真实 Wi-Fi 受路由器/频段/AP 隔离影响会低很多。
7. **手机端视觉**：已切换为 LocalSend 风格布局，配色与桌面端统一。

## 8. 截图

| 页面 | 文件 |
|---|---|
| GUI 实际窗口 | `docs/screenshots/gui-window.png` |
| GUI 发送 | `docs/screenshots/gui-home.png` |
| GUI 设备选择 | `docs/screenshots/gui-devices.png` |
| GUI 设置/更新 | `docs/screenshots/gui-settings.png` |
| GUI 深色 | `docs/screenshots/gui-dark.png` |
| GUI 传输/取消 | `docs/screenshots/gui-transfers.png` |
| 手机首页 | `docs/screenshots/mobile-home.png` |
| 手机任务取消 | `docs/screenshots/mobile-transfers.png` |
| 手机设置 | `docs/screenshots/mobile-settings.png` |
| 手机更新 | `docs/screenshots/mobile-update.png` |
| 电脑发来 | `docs/screenshots/mobile-offer.png` |
| 手机深色 | `docs/screenshots/mobile-dark.png` |
| APK 连接页/动态星标 | `docs/screenshots/apk-connect.png` |
| APK 系统分享 | `docs/screenshots/apk-share.png` |
| APK 传输中 | `docs/screenshots/apk-transfer.png` |
| APK 后台通知 | `docs/screenshots/apk-notification.png` |
| 下载取消 | `tests/test_e2e.py::test_web_offer_cancel_download` |
| LocalSend 风格设计稿 | `docs/design/mobile-localsend-design.png` |
