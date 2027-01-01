# Game-simulation-engine

手柄连手机、连电脑 —— 同一款游戏，随时开玩。

## 仓库结构

| 目录 / 分支 | 说明 |
| --- | --- |
| `assets/` | 设计源文件（图标矢量 `icon.svg`，1024×1024） |
| `mobile/` | 手机端（Android 原生工程） |
| `pc/` | 电脑端（C++ / Qt 工程） |
| `build` 分支 | 打包产物分支，`packages/mobile/`、`packages/pc/` 放安装包 |

## 启动页规格（双端一致）

- 纯白底色，画面居中应用图标
- 图标下方一行标语：**让游戏随时随地，立即开玩**，深蓝色 `#1B2748`
- 停留 2000ms 后自动进入主界面

## 构建

- 手机端：`cd mobile && ./gradlew assembleDebug`（需 Android SDK 34）
- 电脑端：`cd pc && cmake -B build && cmake --build build`（需 Qt 5.15 或 Qt 6，含 Widgets + Svg）
