# 简彩丨深 Amk 皮肤移植说明（CyIME）

本项目分支 `jiancai-skin` 基于上游 [Cyletix/CyIME](https://github.com/Cyletix/CyIME) 移植百度输入法「简彩丨深 Amk (v220320a)」全套键盘皮肤，采用**独立皮肤模块 + 极简入口 Hook** 架构，保证上游版本更新时可无痛跟进。

## 架构隔离

- **全部新增资源（零上游冲突）**：
  - `app/src/main/assets/skins/jiancai/font.ttf` 与 `icons/*.png`（30 张矢量切割图标）
  - `app/src/main/java/com/kingzcheung/xime/ui/skin/jiancai/`：
    - `JiancaiTheme.kt`：色值令牌、字体与图标加载、280ms 长按 / 28-30f 滑动手势与局部弹窗动画（80ms）
    - `JiancaiActionExecutor.kt`：百度 `F1~F84` / `Z+*` 功能码与 CyIME 桥接
    - `JiancaiSpaceAndDelete.kt`：空格（连续光标拖动 / 上滑 0 / 长按语音）、退格（连删 / 左滑清空 / 上滑全选 / 下滑编辑面板或复制）
    - `JiancaiCandidateBar.kt`：6 图标顶栏、编码条、横向候选流与展开入口
    - `JiancaiQwertyLayout.kt`：中文/英文 26 键（精确权重 104/109/139/138/327/247、Z~M 编辑下滑、声调长按、逗号多向滑动）
    - `JiancaiT9Layout.kt`：中文/英文 9 键（891:153 分栏、自由拂动、编辑下滑、竖排双行回车）
    - `JiancaiNumberLayout.kt`：数字 9 键/26 键（左列运算符、1~9 四向大写/序号及长按角标）
    - `JiancaiStrokeLayout.kt`：五笔画布局（毛笔笔画图标、通配 `*`、分词 `'`、上滑数字）
    - `JiancaiSymbolLayout.kt`：符号分类网格（同步 CyIME `SymbolData` 与 `RecentUsageStore`、左下角锁定键）
    - `JiancaiBaiduPanel.kt`：`baidu.ini` 快捷编辑 + 小数字复合面板
    - `JiancaiKeyboardHost.kt`：设置开关监听与面板调度宿主（日语假名/注音/全屏手写等专用布局自动回落原生 CyIME）

- **上游文件极简 Hook（仅 3 处代码文件）**：
  1. `app/src/main/java/com/kingzcheung/xime/settings/SettingsPreferences.kt`：新增 `KEY_JIANCAI_SKIN`
  2. `app/src/main/java/com/kingzcheung/xime/ui/settings/ThemeSettingsScreen.kt`：主题设置页顶部增加「简彩丨深 Amk 皮肤」总开关
  3. `app/src/main/java/com/kingzcheung/xime/ui/keyboard/KeyboardView.kt`：在主题配色、候选栏、主键盘、二级面板与编辑/符号浮层 5 处极简判断切入

## 如何跟随 CyIME 上游更新

### 方式一：本地一键 Rebase（Windows PowerShell）

```powershell
.\scripts\sync_upstream.ps1
```

如果上游修改了 `KeyboardView.kt` 的对应调用点，只需要解决极简 Hook 几行的冲突，随后执行 `git rebase --continue`。`ui/skin/jiancai/` 与 `assets/skins/jiancai/` 目录永远不会与上游产生合并冲突。

### 方式二：GitHub Fork 自动同步与云端编译 APK

本分支附带工作流 `.github/workflows/jiancai-sync-build.yml`：
1. 将本分支推送到你自己的 GitHub Fork 仓库（建议开启 Actions 读写权限）。
2. 每周自动或手动点击 Actions 中的 **Jiancai Skin Sync & Build** -> **Run workflow**，会自动执行 `git rebase upstream/main`、运行单元测试并构建输出 Debug APK（Artifact 名 `cyime-jiancai-debug-apks`）。
