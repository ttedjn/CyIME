<p align="center">
  <img src="docs/icon_jiancai.png" alt="简彩输入法 JiancaiIME 图标" width="128" height="128">
</p>

<h1 align="center">简彩输入法（JiancaiIME）</h1>

<p align="center">
  基于 <a href="https://github.com/Cyletix/CyIME">Cyletix/CyIME</a>（GPL-3.0）的个人修改版（Fork）<br>
  移植并深度适配「简彩丨深 Amk」全套键盘皮肤与交互优化
</p>

> [!IMPORTANT]
> **非官方版本声明**
>
> - 本项目是 [Cyletix/CyIME](https://github.com/Cyletix/CyIME)（上游基于 [Xime](https://github.com/ximeiorg/Xime)）的 **非官方修改版（Fork）**，遵循 **GPL-3.0** 协议开源。
> - 本仓库构建的安装包**不是** CyIME 官方发布版，已更换独立的应用名、包名、图标与版本号，可与官方 CyIME 共存。
> - 使用本修改版遇到任何问题（皮肤、布局、手势、动画、崩溃或安装包问题），**请到 [本仓库 Issues](https://github.com/ttedjn/CyIME/issues) 反馈，请勿向 CyIME 上游提交问题**，以免困扰原作者。

## 与官方 CyIME 的身份区分

| 项目 | 简彩输入法（本修改版） | 官方 CyIME |
| --- | --- | --- |
| 应用名称 | `简彩输入法` / `JiancaiIME` | `CyIME` |
| 包名（`applicationId`） | `io.github.ttedjn.jiancaiime` | `com.cyletix.cyime` |
| 版本号 / `versionCode` | `1.0.0-jc.1613` / `10001638` | `1.16.13` / `20261638` |
| 上游基线版本 | `CyIME 1.16.13` | — |
| 应用图标 | 独立深色键帽矩阵图标（`docs/icon_jiancai.png`） | 官方图标 |
| APK 文件名 | `JiancaiIME-<版本>-<架构>.apk` | `CyIME-<版本>-<架构>.apk` |
| 支持架构 | `arm64-v8a`、`armeabi-v7a`、`universal` | `arm64-v8a` |
| 源码仓库 | [ttedjn/CyIME](https://github.com/ttedjn/CyIME)（`jiancai-skin` 分支） | [Cyletix/CyIME](https://github.com/Cyletix/CyIME) |

> 说明：为保持与上游 `git merge` 的长期低冲突兼容，内部源码 `namespace` 仍保留 `com.kingzcheung.xime`，语音转写等插件标识沿用原有兼容 ID；对外安装身份、应用名称、桌面图标、`DEV_LEARNING` 广播 Action 及更新提示链接均已独立。

## 主要修改内容

在完整保留 CyIME（Rime 引擎、雾凇拼音、多语言、离线语音/手写/OCR、实时字幕、插件扩展等）能力的基础上，本修改版主要做了以下改动（架构细节见 [JIANCAI_SKIN.md](JIANCAI_SKIN.md)）：

### 1. 移植「简彩丨深 Amk」全套皮肤
- **独立模块与资源**：新增 `ui/skin/jiancai/` 与 `assets/skins/jiancai/`（专用字体、30 枚矢量切割图标、字母图集），采用独立皮肤模块 + 极简入口 Hook 架构。
- **全键盘覆盖**：中文/英文 26 键、9 键（891:153 分栏、自由拂动、竖排双行回车）、数字 9 键/26 键、五笔画、符号分类网格（同步 `SymbolData` 与 `RecentUsageStore`）、`baidu.ini` 快捷编辑 + 小数字复合面板。
- **候选与浮层**：悬浮拼音胶囊、纯净横向候选流、展开多行候选词网格；日语假名、注音、合并 14 键、全屏手写等专用布局自动回落原生 CyIME 界面。

### 2. 独立配置域与单入口设置托管
- 新增独立 `jiancai_*` 偏好域，**不修改** CyIME 原生配置默认值，开启简彩皮肤时在「设置 › 主题与外观」集中管理：
  - **独立外观**：简彩皮肤总开关、彩色工具栏、点按气泡、键面滑动角标。
  - **独立键位与手势**：长按空格语音、退格跳过联想、Shift 点按循环切换、输入态左侧键形态变形，并附带与原生设置的差异对照表。
- 在「设置首页」「键盘布局与显示」「按键与手势」「候选词」等页面以极简提示条标示当前由简彩皮肤接管的状态，避免误改无效项。

### 3. 语音浮层高帧率动画
- 长按空格语音浮层（`JiancaiVoiceOverlay.kt`）升级为 `withFrameNanos` 驱动的 60/90/120Hz 平滑插值动画，避免逐帧 Compose 重组：包含待机呼吸波纹、扩散涟漪环、卡片入场曲线、识别中波形与上滑取消平滑过渡。

### 4. 空格上滑防误触优化
- 修复在输入法页面从空格键直接上滑切换应用时误插空格的问题：抬手判定同时检查 `moved`、`dx`、`dy` 与事件消费状态，并提前在手势已被消费时中断释放处理。

### 5. 热路径性能优化
- `JiancaiTheme.kt`：字体加载加锁、26 键索引 O(1) 查表、回调持有器避免 `JiancaiKeyCap` 反复创建闭包。
- `JiancaiT9Layout.kt` / `JiancaiCandidateBar.kt` / `JiancaiExpandedCandidatesPanel.kt` / `JiancaiNumberLayout.kt` / `JiancaiStrokeLayout.kt`：下沉状态读取、缓存词表与回调、复用滚动 Runnable、将静态 `LazyColumn` 替换为轻量 `Column`。

### 6. 构建与架构适配
- 打包 `armeabi-v7a`、`arm64-v8a` 与 `universal` 三种架构 Release APK（开启 v1 + v2 签名，兼容 vivo OriginOS 等严格检查 v1 证书的系统）。
- 若未提供正式 `app/keystore.properties`，Release 构建自动回落至本机 `debug.keystore` 并将其 SHA-256 注入 `BuildConfig.SELF_SIGNER_SHA256`，仅信任自身签名。

## 安装、迁移与签名说明

### 安装
1. 要求 Android 9.0（API 28）及以上。
2. 从 [本仓库 Releases](https://github.com/ttedjn/CyIME/releases) 或 Actions 构建产物下载对应架构的安装包（常见新手机选 `arm64-v8a`）：
   - `JiancaiIME-1.0.0-jc.1613-arm64-v8a.apk`
   - `JiancaiIME-1.0.0-jc.1613-armeabi-v7a.apk`
   - `JiancaiIME-1.0.0-jc.1613-universal.apk`
3. 安装后在系统设置中启用 **简彩输入法**，并设为当前输入法；可在「设置 › 主题与外观」中调整简彩皮肤各项开关。

### 从旧版迁移
- 本版使用独立包名 `io.github.ttedjn.jiancaiime`，系统会将其视为**新应用**，可以与官方 CyIME（`com.cyletix.cyime`）或更早使用旧包名的修改版**并存安装**，不会直接覆盖旧版。
- 如需保留原有设置与词库，请先在旧版「备份与恢复」中导出备份，再于 **简彩输入法** 中导入恢复。

### 签名核验
- 可使用 **MT 管理器** 查看 APK 的「签名信息」进行核对。
- 注意：不同构建环境生成的自签名密钥不同——**本地编译包**（使用本机 `debug.keystore`）与 **GitHub Actions 云端编译包**（每次 runner 生成临时密钥）的签名证书 SHA-256 不一致，彼此无法直接覆盖升级；如需长期覆盖升级，建议固定同一把签名密钥并妥善备份（切勿将 `*.jks`、`*.keystore` 或 `keystore.properties` 提交到仓库）。
- 如需核验官方 CyIME 安装包，请以其 [官方仓库](https://github.com/Cyletix/CyIME) 公布的 SHA-256 证书为准。

## 跟随上游更新与构建

### 同步上游 CyIME
本分支采用 `git merge` 策略跟进上游更新（尽量减少冲突，保留本地提交历史）：

```powershell
# Windows PowerShell 一键同步上游
.\scripts\sync_upstream.ps1
```

也可在 GitHub Actions 中手动触发 **Jiancai Skin Sync & Build** 工作流（`.github/workflows/jiancai-sync-build.yml`），按需勾选 `sync_upstream` 完成同步、测试与编译。

### 本地构建

需要 JDK 17+（推荐 JDK 21）与 NDK `29.0.14206865`，Windows 下建议在纯 ASCII 路径（或 `subst` 虚拟盘符）中执行构建：

```powershell
# 单元测试
.\gradlew.bat :app:testDebugUnitTest --tests "com.kingzcheung.xime.ui.skin.jiancai.JiancaiPreferencesAndBridgeTest" -x prepareOfflineTranslateLibraries

# 编译 Release APK（跳过离线翻译大模型下载）
.\gradlew.bat :app:assembleRelease -x prepareOfflineTranslateLibraries --no-daemon
```

> 若需要离线模型或完整版构建，请参考上游 CyIME 文档与 `app/build-logic/` 构建脚本。

## 鸣谢与许可证

本项目遵循 **[GPL-3.0](LICENSE)** 协议开源，衍生作品同样必须以 GPL-3.0 开源，并保留上游版权声明与 `app/src/main/assets/NOTICE.txt`。

感谢以下项目与作者（完整第三方清单见上游 `README.en.md` / 应用内「设置 › 关于 › 鸣谢」及 `app/src/main/assets/NOTICE.txt`）：

- **[CyIME](https://github.com/Cyletix/CyIME)**（Cyletix）— 上游输入法项目（GPL-3.0）
- **[Xime](https://github.com/ximeiorg/Xime)**（Kingz Cheung）— CyIME 基础来源（GPL-3.0）
- **[Rime / librime](https://github.com/rime/librime)**、[雾凇拼音](https://github.com/iDvel/rime-ice)、[sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx)、[ONNX Runtime](https://github.com/microsoft/onnxruntime) 等上游核心依赖
- 百度输入法「简彩丨深 Amk」原皮肤设计作者

> [!NOTE]
> - 源码与新增皮肤适配代码遵循 GPL-3.0；官方 CyIME 品牌资产（名称、图标等）不随本修改版沿用。
> - 若想支持上游核心开发与模型训练，请前往 [Cyletix/CyIME](https://github.com/Cyletix/CyIME) 查看原作者支持方式。
