# 简彩丨深 Amk 皮肤移植说明（CyIME）

本项目分支 `jiancai-skin` 基于上游 [Cyletix/CyIME](https://github.com/Cyletix/CyIME) 移植百度输入法「简彩丨深 Amk (v220320a)」全套键盘皮肤，采用**独立皮肤模块 + 极简入口 Hook** 架构，保证上游版本更新时可无痛跟进。

## 架构隔离

- **全部新增资源与独立配置域（零上游冲突）**：
  - `app/src/main/assets/skins/jiancai/font.ttf` 与 `icons/*.png`（30 张矢量切割图标）与字母图集 `en26d_n.png` / `en26dd_n.png`
  - `app/src/main/java/com/kingzcheung/xime/ui/skin/jiancai/`：
    - `JiancaiPreferences.kt` 与 `JiancaiSettingsSection.kt`：独立 `jiancai_*` 配置域（皮肤总开关、彩色工具栏、点按气泡、键面滑动角标、长按空格语音、退格跳过联想）与设置页集中托管区（不改动/不破坏 CyIME 原生配置）
    - `JiancaiTheme.kt`：色值令牌、字体与图标加载、280ms 长按 / 28-30f 滑动手势与局部弹窗动画（80ms）
    - `JiancaiActionExecutor.kt`：百度 `F1~F84` / `Z+*` 功能码与 CyIME 桥接
    - `JiancaiSpaceAndDelete.kt`：空格（连续光标拖动 / 上滑 0 / 长按语音）、退格（连删 / 左滑清空 / 上滑全选）
    - `JiancaiCandidateBar.kt`：悬浮拼音胶囊、纯净横向候选流、展开与关闭入口
    - `JiancaiExpandedCandidatesPanel.kt`：三点/下拉展开后的多行候选词网格面板
    - `JiancaiVoiceOverlay.kt`：长按空格“正在语音输入”与“松手取消”声波浮层
    - `JiancaiQwertyLayout.kt`：中文/英文 26 键（精确权重 104/109/139/138/327/247、Z~M 编辑下滑、声调长按、逗号多向滑动）
    - `JiancaiT9Layout.kt`：中文/英文 9 键（891:153 分栏、自由拂动、编辑下滑、竖排双行回车）
    - `JiancaiNumberLayout.kt`：数字 9 键/26 键（左列运算符、1~9 四向大写/序号及长按角标）
    - `JiancaiStrokeLayout.kt`：五笔画布局（毛笔笔画图标、通配 `*`、分词 `'`、上滑数字）
    - `JiancaiSymbolLayout.kt`：符号分类网格（同步 CyIME `SymbolData` 与 `RecentUsageStore`、左下角锁定键）
    - `JiancaiBaiduPanel.kt`：`baidu.ini` 快捷编辑 + 小数字复合面板
    - `JiancaiKeyboardHost.kt`：设置开关监听与面板调度宿主（日语假名/注音/合并 14 键/全屏手写等专用布局自动回落原生 CyIME）

- **上游文件修改点（严格控制在最小必要范围）**：
  1. `app/src/main/java/com/kingzcheung/xime/settings/SettingsPreferences.kt`：仅新增 `KEY_JIANCAI_SKIN`（不修改 CyIME 原生设置默认值）
  2. `app/src/main/java/com/kingzcheung/xime/ui/settings/ThemeSettingsScreen.kt`：主题设置页挂载 `JiancaiSettingsSection`（含独立外观、独立键位与手势、以及原生差异对照），并在开启简彩时收起原生外观设置以避免误操作混淆
  3. `app/src/main/java/com/kingzcheung/xime/ui/settings/SettingsMainScreen.kt`、`LayoutDisplaySettingsScreen.kt` 与 `KeyGestureSettings.kt`：分别以极简 1~5 行状态/提示条标记“主题与外观”当前状态及“键盘布局 / 按键与手势 / 候选词”接管提示
  4. `app/src/main/java/com/kingzcheung/xime/ui/keyboard/KeyboardView.kt`：在主题配色、候选栏、主键盘、二级面板与编辑/符号浮层切入简彩宿主
  5. `app/src/main/java/com/kingzcheung/xime/ui/keyboard/CandidateBar.kt` 与 `FloatingKeyboardContainer.kt`：支持 `colorfulToolbar` 与 `forceFlatTop` 样式标记
  6. `app/src/main/java/com/kingzcheung/xime/service/ImeKeyRouter.kt` 与 `FeedbackManager.kt`：全拼联想防闪延迟、读取 `JiancaiPreferences.effectiveDeleteSkipsAssociation` 与按键延迟优化
  7. `app/build.gradle.kts` 与 `app/src/main/java/com/kingzcheung/xime/security/InstallIntegrity.kt`：仅编译 `armeabi-v7a` / `arm64-v8a` 并在无正式 keystore 时允许自签名 Release 包通过完整性校验

## 如何跟随 CyIME 上游更新

### 方式一：本地一键 Merge 同步（Windows PowerShell）

```powershell
.\scripts\sync_upstream.ps1
```

如果上游修改了上述 9 个上游文件里的对应调用点，只需要解决极简 Hook 几行的冲突，随后执行 `git commit`。`ui/skin/jiancai/` 与 `assets/skins/jiancai/` 目录永远不会与上游产生合并冲突。

### 方式二：GitHub Fork 自动同步与云端编译 APK

本分支附带工作流 `.github/workflows/jiancai-sync-build.yml`：
1. 将本分支推送到你自己的 GitHub Fork 仓库（建议开启 Actions 读写权限）。
2. 每周自动或手动点击 Actions 中的 **Jiancai Skin Sync & Build** -> **Run workflow**（可按需勾选 `sync_upstream`），会自动执行 `git merge --no-edit upstream/main`、运行核心与简彩单元测试并构建输出 APK。
