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
- 停留 2000ms 后自动进入主界面
- 手机端：`SplashActivity` 2000ms 后启 `MainActivity`
- 电脑端：`SplashWindow` 2000ms 后发 `finished()` 切主窗口

## 构建

- 手机端：用 Android Studio 打开 `mobile/` 目录直接运行（compileSdk 34 / minSdk 24）；本机已装 Gradle 时也可 `cd mobile && gradle assembleDebug`。工程未内置 wrapper jar，首次用 Android Studio 会自动补齐。
- 电脑端：`cd pc && cmake -B build && cmake --build build`（需 Qt 5.15 或 Qt 6，含 Widgets + Svg 模块）
