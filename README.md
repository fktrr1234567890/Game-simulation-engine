# Game-simulation-engine

手柄连手机、连电脑 —— 同一款游戏，随时开玩。

## 仓库结构

| 目录 / 分支 | 说明 |
| --- | --- |
| `assets/` | 设计源文件（图标矢量 `icon.svg`，1024×1024） |
| `mobile/` | 手机端（Android 原生工程，Java） |
| `pc/` | 电脑端（C++17 / Qt Widgets + Svg） |
| `build` 分支 | 打包产物分支，`packages/mobile/`、`packages/pc/` 放安装包 |

## 启动页规格（双端一致）

- 纯白底色 `#FFFFFF`，画面居中应用图标
- 图标下方一行标语：**让游戏随时随地，立即开玩**，深蓝色 `#1B2748`
- 停留 2000ms 后自动进入；手机端首次启动先进权限页

## 首次进入的权限流程（手机端）

`SplashActivity → PermissionActivity（首次）→ MainActivity`

进页先实时扫描七项权限，再逐项调起真实系统入口：

| 权限 | 真实授权方式 |
| --- | --- |
| 存储 | Android 11+ 跳「所有文件访问」系统页；旧版本走系统授权弹窗 |
| 位置信息 | 系统运行时授权弹窗（精确定位 + 模糊定位） |
| 麦克风 | 系统运行时授权弹窗 |
| 悬浮窗 | 跳系统「显示在其他应用上层」设置页 |
| 相机 | 系统运行时授权弹窗 |
| 读取日历 | 系统运行时授权弹窗 |
| 创建快捷方式 | 系统「添加到主屏幕」确认框（Android 8+ 无需单独授权） |

用户选了「不再询问」时，直接跳应用详情页，不在应用内自弹假弹窗。第一次流程完成后写入 `gamesim_prefs/permission_flow_done`，主界面顶部仍留有「权限检查」入口可随时重扫。

## 构建

- 手机端：用 Android Studio 打开 `mobile/` 目录直接运行（compileSdk 34 / minSdk 24）；本机已装 Gradle 时也可 `cd mobile && gradle assembleDebug`。工程未内置 wrapper jar，首次用 Android Studio 会自动补齐。
- 电脑端：`cd pc && cmake -B build && cmake --build build`（需 Qt 5.15 或 Qt 6，含 Widgets + Svg 模块）
