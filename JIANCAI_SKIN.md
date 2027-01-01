# 简彩丨深 Amk 皮肤移植说明（CyIME）

本项目分支 `jiancai-skin` 基于上游 [Cyletix/CyIME](https://github.com/Cyletix/CyIME)（当前基线标签 `1.16.14`）移植百度输入法「简彩丨深 Amk (v220320a)」全套键盘皮肤，采用**独立皮肤模块 + 极简入口 Hook** 架构，便于长期用 `git merge` 跟进上游。

## 关键约定

- **仅个人自用，不对外发布**：保留原包名 `com.cyletix.cyime`、应用名 `CyIME`、版本号（跟随上游）与原版 `README.md`，确保可直接覆盖升级并避免与上游合并冲突。
- **仅保留自定义桌面图标**：仅在 `AndroidManifest.xml` 中替换默认图标为 `@mipmap/jiancai_launcher`（配深色背景 `#141519`）。
- **独立配置域**：简彩开关全部隔离在 `jiancai_*` 偏好键中，不改动 CyIME 原生配置默认值；设置集中在「主题与外观」。
- **仅打包 `arm64-v8a`**：不编译/不打包 `armeabi-v7a` 与 `universal`（AGP 9 禁止 `ndk.abiFilters` 与 `splits.abi` 重复声明，仅保留 `splits.abi`）。
- **Git 提交规范**：`app/src/main/assets/rime` 与 `librime*` 子模块因构建期源码补丁常显 modified，提交时一律使用 `git add -- <explicit paths>`；严禁提交 `app/keystore.properties`、`*.jks`、`*.keystore`。

## 新增目录与资产（零上游冲突）

- **皮肤资产**：`app/src/main/assets/skins/jiancai/`（`font.ttf`、30 张 `icons/*.png`、字母图集 `en26d_n.png` / `en26dd_n.png`）
- **图标资产**：`docs/icon_jiancai.png`、`app/src/main/res/drawable-nodpi/jiancai_launcher_full.png`、`mipmap-anydpi-v26/jiancai_launcher.xml`、`mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/jiancai_launcher.png`、`values/colors_jiancai.xml`
- **皮肤代码**：`app/src/main/java/com/kingzcheung/xime/ui/skin/jiancai/`
  - `JiancaiTemplate.kt`、`JiancaiTemplatePlugins.kt`、`JiancaiTemplateCard.kt`：首次设置时可选的简彩预设、插件准备和首屏卡片。
  - `JiancaiPreferences.kt` / `JiancaiSettingsSection.kt`：独立 `jiancai_*` 偏好域（总开关、彩色工具栏、点按气泡、滑动角标、长按空格语音、退格跳过联想、Shift 点按循环、输入态左侧键变形）与设置页 3 卡片布局及 `JiancaiTakeoverBanner`
  - `JiancaiClipboard.kt`：简彩剪贴板局部配色，雾蓝灰（默认）、暖灰、跟随原版。设置与搜索接入 `jiancai_clipboard_theme` 和独立图片斜纹开关 `jiancai_clipboard_hatch`（默认开启）。关闭简彩后恢复原版显示。
  - `JiancaiShowMotion.kt`：小米 Android 11+ 竖屏固定键盘弹出回弹补偿，识别到 HyperOS 4 时默认开启。独立开关 `jiancai_show_rebound`，按实际绘制时间补偿弹出末段。尝试将不透明窗口底边下移，按实测越界量抵消卡片位移。补边随 decor 布局变化贴底，结束时一并移除监听和补边。日志 JiancaiShow 记录绘制幅度和实际/请求越界量。
  - `JiancaiSettingsSearch.kt`：按皮肤状态生成设置搜索索引，隐藏的原生外观项定位到简彩总开关，桌面图标独立可用。
  - `JiancaiTheme.kt`：字体与图标缓存、`JiancaiKeyCallbackHolder`、原生 `ViewOverlay` 气泡和 `graphicsLayer()` 单键重绘隔离。26 键、数字、符号、编辑及展开候选五处 Esc 共用 `esc_green` 和 17 dp 图标高度。
  - `JiancaiKeyType.kt`：26 键和气泡共用字形绘制。大写复用简彩普通及按压图集，每张只解码一次，按源矩形直接绘制。小写及数字角标用随皮肤提供的 Google Sans，小写 a 使用单层字形。按键按内框限幅并缓存画笔、基线与绘制矩形。
  - JiancaiCursor.kt：拼音左右按钮使用编辑器支持的相对步数 -1 / 1。简彩 26 键从字母区起滑，横向超过 20 dp 且超过纵向两倍时移动第一格，继续拖动沿用原版步长和反向累计。无需更改原生光标设置，空格、退格及功能键保留各自的手势。
  - `JiancaiActionExecutor.kt`：百度 `F1~F84` / `Z+*` 动作桥接与长按语音会话控制
  - `JiancaiSpaceAndDelete.kt`：空格（光标拖动、上滑 `0`/切换、长按语音、上滑切应用防误触 `shouldTapSpaceOnRelease`）、退格（连删、左滑清空、上滑全选），均带 `graphicsLayer()` 隔离
  - `JiancaiCandidateBar.kt`：双态 `JiancaiPreeditPopup`（常规打字为 `28.dp` 紧凑圆角小签 + 铅笔图标，点击编辑展开为百度风格 `40.dp` 全宽深色条 + `CaretPinyinTextView` 竖线光标 + `<`/`>` 光标微调按钮）；横向候选栏去协程抖动与去逐项 `clip`/ripple 分配，接入长按候选词回调（仅组词候选）
  - `JiancaiExpandedCandidatesPanel.kt`：展开候选词网格面板
  - `JiancaiVoiceOverlay.kt`：`withFrameNanos` 驱动的 60/90/120Hz 声波浮层（待机呼吸、涟漪扩散、平滑取消过渡，零逐帧重组）
  - `JiancaiLandscape.kt`：横屏悬浮 26 键的默认宽度、中缝和双 G 排列，`JiancaiLandscapeTest.kt` 和 `JiancaiLandscapeTouchTest.kt` 覆盖宽度、分组和两个 G 键的点按。
  - `JiancaiQwertyLayout.kt`：26 键（英文 `ShiftMode.OFF` 时切换小写字母显示，Shift/Caps 或中文显示大写字母）
  - `JiancaiT9Layout.kt`：9 键（音节列表改用轻量 `Column + verticalScroll`，`@Immutable JiancaiT9DigitKey` 缓存回调，空格下沉 `candidateState` 读取，接入自定义侧栏）
  - `JiancaiNumberLayout.kt` / `JiancaiStrokeLayout.kt`：接入 `SideSymbolTarget.NUMBER` / `STROKE` 自定义侧栏（未自定义保留简彩默认，长短语单行省略并完整上屏）
  - `JiancaiSymbolLayout.kt` / `JiancaiBaiduPanel.kt` / `JiancaiKeyboardHost.kt`：符号网格、快捷编辑 + 小数字复合面板与布局调度宿主（假名/注音/合并 14 键/全屏手写回落原生）
- **新增测试与脚本**：
  - `JiancaiTemplateTest.kt`：向导首屏选择、配置读回、手势、资源目录、内置包和插件失败隔离。
  - `JiancaiShowMotionTest.kt`：侧边栏搜索弹出后窗口变高、缩回，以及关闭后再次显示时补边监听与尺寸隔离。
  - 简彩测试目录下的 JiancaiCursorTest.kt 和 JiancaiLetterGestureTest.kt：相对步数、拖动换向、整盘手势共存、角标与松手防误输入。
  - `app/src/test/java/com/kingzcheung/xime/ui/skin/jiancai/JiancaiPreferencesAndBridgeTest.kt`
  - `app/src/test/java/com/kingzcheung/xime/service/ImeHostDisplayHeightTest.kt`
  - `scripts/sync_upstream.ps1`、`.github/workflows/jiancai-sync-build.yml`

## 上游文件修改清单（对照 `1.16.14`）

| 文件 | 改动摘要 |
| --- | --- |
| `app/src/main/java/com/kingzcheung/xime/ui/settings/SetupWizardScreen.kt` | 普通版首屏增加可选简彩卡片，方案准备完成后再处理简彩部署，保留系统启用和切换 |
| `app/src/test/java/com/kingzcheung/xime/model/SetupGuideEffectGateTest.kt` | 退格跳过联想检查指向 ImeKeyRouter 当前使用的 effectiveDeleteSkipsAssociation |
| `.gitattributes` | 内置词库强制 LF，确保 Windows 打包后的字节与 `store/dictionaries/index.json` 中的摘要一致 |
| `app/build.gradle.kts` | `splits.abi` 仅打包 `arm64-v8a`（移除重复 `ndk.abiFilters`）；无 `keystore.properties` 时回落本机 `debug.keystore` 并注入 `SELF_SIGNER_SHA256`（开启 v1+v2） |
| `app/src/main/AndroidManifest.xml` | 仅将默认 `<application>` (`icon`/`roundIcon`) 与 `IconOriginal` 改为 `@mipmap/jiancai_launcher` |
| `app/src/main/java/com/kingzcheung/xime/security/InstallIntegrity.kt` | 信任构建注入的 `SELF_SIGNER_SHA256` 自签名包 |
| `app/src/main/java/com/kingzcheung/xime/settings/SettingsPreferences.kt` | 新增 `KEY_JIANCAI_SKIN`（不改原生默认值） |
| `app/src/main/java/com/kingzcheung/xime/ui/settings/ThemeSettingsScreen.kt` | 挂载 `JiancaiSettingsSection`，开启简彩时收起冲突的原生外观设置 |
| `app/src/main/java/com/kingzcheung/xime/ui/settings/SettingsSearch.kt` | 搜索结果使用简彩动态索引，不改动上游静态索引 |
| `app/src/main/java/com/kingzcheung/xime/ui/settings/InputExperienceSettings.kt` | 简彩开启时退格项改为跳转提示，标明长按空格原生选项的适用范围 |
| `app/src/main/java/com/kingzcheung/xime/ui/settings/SettingsMainScreen.kt` | 首页状态提示当前简彩皮肤状态 |
| `app/src/main/java/com/kingzcheung/xime/ui/settings/LayoutDisplaySettingsScreen.kt` | 顶部展示 `JiancaiTakeoverBanner`（键盘布局/候选词接管提示） |
| `app/src/main/java/com/kingzcheung/xime/ui/settings/KeyGestureSettings.kt` | 顶部展示 `JiancaiTakeoverBanner`（按键与手势接管提示） |
| `app/src/main/java/com/kingzcheung/xime/ui/keyboard/KeyboardView.kt` | 切入简彩配色/候选栏/主键盘/二级面板/浮层；屏蔽原生 `PreeditEditorBar` 避免双层重叠并透传编辑态 `preeditFrame`；缓存隐藏原生候选栏的 `zeroLayoutModifier` 且跳过 `onEditPreedit` 闭包；为 `JiancaiTopBar` 接入长按候选词复用原生 `DeletePendingWord` 弹窗；简彩编辑箭头发送数字步数，复用整盘光标手势处理字母横滑；按实际屏幕方向识别横屏悬浮小窗 |
| `app/src/main/java/com/kingzcheung/xime/ui/settings/WebDavSettingsScreen.kt` | 将「保存并测试」结果文案移至按钮正下方并区分成功/错误颜色，输入变更时清空旧结果 |
| `app/src/main/java/com/kingzcheung/xime/ui/keyboard/CandidateBar.kt` | 支持 `colorfulToolbar` 样式，横屏悬浮时把编辑格用作移动把手 |
| `app/src/main/java/com/kingzcheung/xime/ui/keyboard/FloatingKeyboardContainer.kt` | 支持 `forceFlatTop` 平顶样式。简彩横屏悬浮时四角同圆，工具栏和底部共用拖动手势，长按锁定仅保留在底栏 |
| `app/src/main/java/com/kingzcheung/xime/ui/keyboard/ReorderableToolbar.kt` | 移动把手跳过长按排序，排列模式仍允许调整编辑格位置 |
| `app/src/test/java/com/kingzcheung/xime/ui/keyboard/FloatingToolbarMoveTest.kt` | 覆盖长按拖动、点击、相邻按钮、普通编辑与排列模式 |
| `app/src/main/java/com/kingzcheung/xime/service/ImeKeyRouter.kt` | 全拼联想防闪延迟、读取 `JiancaiPreferences.effectiveDeleteSkipsAssociation` |
| `app/src/main/java/com/kingzcheung/xime/service/FeedbackManager.kt` | 按键反馈延迟优化 |
| `app/src/main/java/com/kingzcheung/xime/service/EditorPaste.kt` | `CHECK_MS` 降至 `180L`，新增会话级 `directCommitPackages`（上限 64）缓存兜底包名以实现后续 `0ms` 直粘；图片/空剪贴板仍交还宿主 |
| `app/src/main/java/com/kingzcheung/xime/service/ImeSchemaController.kt` | 简彩开启且非内部/终端输入框时，纯文本剪贴板直接 `commitPastedText`（解决未授剪贴板权限延迟与微信失效） |
| `app/src/main/java/com/kingzcheung/xime/platform/AndroidPlatform.kt` | 登记 Android 10 候选栏弹窗屏幕定位能力 |
| `app/src/main/java/com/kingzcheung/xime/service/VoiceKeyboardContainer.kt` | 弹出时短暂调整绘制位置，保持布局坐标 |
| `app/src/main/java/com/kingzcheung/xime/ui/keyboard/ClipboardPanelExpansion.kt`、`ClipboardPanelGeometry.kt` | 全屏浏览临时状态、返回处理和可用高度，保留普通上拉比例。Gemini 图片输入框在剪贴板收起高度时延后预留拖动空间，首次上拉以容器底边为坐标原点 |
| `app/src/main/java/com/kingzcheung/xime/ui/menubar/ClipboardBoardView.kt` | 剪贴板全屏/还原按钮、简彩配色、图片预览斜纹开关与单条全文入口 |
| `app/src/main/java/com/kingzcheung/xime/ui/menubar/ClipboardReader.kt` | 新增普通文字全文阅读层，支持选取、复制、编辑、整条粘贴和字号记忆（`jiancai_reader_size`）。敏感记录不提供入口 |
| `app/build-logic/tasks-offline-translate.gradle.kts` | Release 单独准备已核验的 arm64 翻译库并校验 APK 内容 |
| `app/src/main/java/com/kingzcheung/xime/clipboard/ClipboardBoard.kt` | 自动预览行数使用实际行高，原版 23 sp，简彩雾蓝灰与暖灰 24 sp |
| `app/src/test/java/com/kingzcheung/xime/ui/keyboard/ClipboardPanelExpansionTest.kt`、`ui/menubar/ClipboardFeedbackTest.kt` | 剪贴板全屏尺寸、Gemini 预留高度条件、扩容时的拖动坐标、返回、收起、反馈、全文阅读和长文本分段测试 |
| `app/src/main/java/com/kingzcheung/xime/service/ImeWindowInsets.kt` | 新增 `resolveHostDisplayHeightPx()`，横屏过滤残留竖屏长边同时保留 DeX 外接屏兼容 |
| `app/src/main/java/com/kingzcheung/xime/service/XimeInputMethodService.kt` | 全屏剪贴板显示与触摸范围，固定剪贴板容器按宿主和拖动状态预留高度；窗口显示、隐藏、重建与销毁时管理简彩回弹补偿；新增 `plainClipboardTextForPaste()`；在 `loadDarkModePreference()`、Compose 根节点与窗口刷新 3 处统一调用 `resolveHostDisplayHeightPx()` 修复横屏首开悬浮键盘偏大；按简彩横屏字母布局计算悬浮默认宽度 |
| `app/src/test/java/com/kingzcheung/xime/service/EditorPasteTest.kt` | 新增 2 项测试覆盖包名缓存直粘与图片/空剪贴板回落 |
| `app/src/main/java/com/kingzcheung/xime/settings/CellDictionaryStore.kt`、`viewmodel/CellDictionaryViewModel.kt`、`ui/settings/CellDictionarySettingsScreen.kt` | 本地词库置顶并可重命名，按 ID 保存名称，保留启用状态。精确合计拼音、英文、笔画和混合词，性能估算仅用拼音条数 |
| `app/src/test/java/com/kingzcheung/xime/settings/CellDictionaryTest.kt` | 校验重命名、重新导入、状态及分类计数，内置词表测试兼容 CRLF |
| `app/src/main/java/com/kingzcheung/xime/ui/menubar/QuickPhraseBoardView.kt` | 常用语共用剪贴板配色和全屏浏览，长按或更多菜单可查看单条全文 |
| `app/src/main/java/com/kingzcheung/xime/settings/BackupManager.kt`、`app/src/test/java/com/kingzcheung/xime/settings/BackupManagerTest.kt` | ZIP 与 WebDAV 备份恢复包含 `jiancai_reader_size`，保留上游笔画与混合词表备份 |
| `app/src/test/java/com/kingzcheung/xime/ui/render/QuickPhraseBoardRenderTest.kt` | 测试常用语雾蓝灰面板、全屏开关、单条阅读和返回 |

## 1.16.14 合并核验

- 上游提交 `bd4631c52`。固定模式普通剪贴板默认沿用上游预留拖动高度，全屏时改用简彩覆盖方案。Google 应用和 Gemini 中声明接收图片的输入框，普通剪贴板打开时维持键盘原高，开始上拉或展开后才预留高度，避免切到无法接收图片的全屏输入框。保留小米竖屏回弹补偿、手写防误触、彩色工具栏与上游语音就绪图标。
- 常用语从工具栏进入，用户自行决定是否从「我的短语」导入。无需自动迁移或清理原短语。
- 新导入文本词库优先使用文件名，重复导入保留已有名称。精确合计拼音、英文、笔画和中英混合词条，拼音性能估算仍只看拼音。已安装词库可从更多菜单查看各类条数、搜索词条或拼音，最多显示 50 条。
- 核对官方 APK 签名与摘要后更新下载地址。1.16.14 和 1.16.13 的 arm64 翻译库 SHA-256 相同。严禁提交个人备份、测试词表或安装包。

## 退格与按键反馈

- `JiancaiSpaceAndDelete.kt` 与 `ui/keyboard/RepeatingKeyGesture.kt` 将每次连删的按下回调和动作放在同一个 `keyboard/RepeatInput.kt` 上下文。简彩退格点按高亮至少 70 ms，松手照常停止删除。
- `service/ImeKeyRouter.kt` 与 `service/XimeInputMethodService.kt` 只根据已有光标和选区状态判断正文开头，不额外读取宿主文字。队列忙、等待引擎、拼音删空触及正文边界、已知光标到头和松手后的连删不补响、不补振。宿主没有报告光标时保留反馈。
- `service/FeedbackManager.kt` 在音频线程限制长按退格的播放频率，间隔随速度档位变化，最短 90 ms。`service/HardwareKeySound.kt` 说明实体键盘重复退格沿用相同间隔。`service/ImeKeyboardCallbacks.kt` 在抬手时结束连删振动计时，独立点按仍逐次反馈，尊重按键音和振动开关。
- `service/KeyFeedbackType.kt` 和 `JiancaiQwertyLayout.kt` 让清空键使用删除音。普通返回键不变。`JiancaiCandidateBar.kt` 和 `JiancaiExpandedCandidatesPanel.kt` 的选词、联想反馈只交给服务层一次。
- 回归测试见 `service/DeleteSoundTest.kt`、`service/FeedbackManagerTest.kt`。

## 简彩横屏悬浮键盘

- 小窗四角沿用悬浮卡片圆角。按住工具栏的四向箭头即可移动，松手保存位置，轻点显示四角调节标记。按编辑按钮的标识匹配，调整工具栏顺序后仍然有效。
- 底部拖条仍可移动、长按锁定或解锁。锁定时两个入口都不能移动。竖屏和固定键盘仍点击四向箭头打开编辑面板。

- 简彩横屏悬浮各键盘共用默认宽度，取屏宽的 72%（自动增宽上限 640 dp），不覆盖已保存宽度。三排按 QWERT / YUIOP、ASDFG / GHJKL、移位键与 ZXCV / BNM 与删除键分开，两个 G 复用同一键定义。中缝随可用宽度缩小，键区不足 360 dp 时恢复整排。空格连续，保留光标滑动。
- `KeyboardView.kt`、`JiancaiTheme.kt` 和 `JiancaiSpaceAndDelete.kt` 仅降低底板、键帽和阴影的不透明度，字母和角标亮度不变。数字、九键、笔画、符号、编辑、展开候选面板沿用同一底板。侧栏跟随键帽透明度，蒙层下的按键不透出。
- `JiancaiCandidateBar.kt` 与 `FloatingKeyboardContainer.kt` 按实际拼音状态衔接。小签与窗口左边沿齐平，签下左上角补齐。编辑条占满宽度，下方两角补齐。关闭拼音条后恢复四角。

## 简彩候选栏与阅读锁定

- 候选词设置页的 `LayoutDisplaySettingsScreen.kt`、`CandidateBarSample.kt` 增加「简彩双按钮」预览。独立键 `jiancai_dual_candidate_buttons` 默认开启，选择原生卡片时使用原生候选条和展开页，保留简彩拼音编辑。简彩单行和展开页按「显示纠错标记」显示引擎返回的改正读音，沿用双拼显示规则，不改变候选顺序或上屏内容。
- 数字面板的 5 在开启滑动提示时标明四向输出。沿用原来的映射和手势，其他数字键不增加标记。
- `ToolbarButton.kt` 与 `SettingsPreferences.kt` 接入「锁定」，简彩已保存的菜单只补入一次，可拖入工具栏或移出。经 `KeyboardCallbacks.kt`、`ImeKeyboardCallbacks.kt` 连到 `service/KeyboardReadingLock.kt`。仅作用于当前输入会话，屏蔽简彩的滑动收起。应用隐藏键盘时，仅在原编辑器仍有效且屏幕已解锁的情况下请求恢复，连续拒绝时停止。点右侧收起键、结束输入、熄屏均解除。和底部拖条的悬浮位置锁定互相独立。
- `JiancaiReadingTest.kt` 覆盖小签和编辑条的圆角像素、纠错提示与点击索引、5 键标记、菜单排序、锁定恢复和主动取消。`CandidateRightKeySettingTest.kt` 分别测试简彩双按钮和原生三种模式。设置 `CYIME_RENDER_OUT` 后可输出候选与数字键的组件渲染图。

## 首次设置里的简彩模板

- 只在普通版首次向导点「一键应用简彩」时写入。未选时照常走设备推荐，升级已完成设置的手机不自动套用。模板属于显式批量设置，原版偏好的默认值和单独的皮肤总开关保持原状。应用后仍可在设置中修改。
- 维护时只允许逐项列出可移植的偏好、内置方案和公开资源 ID。禁止将手机导出的原始配置、WebDAV、插件凭据、短语、配对信息、词库、学习记录、截图、剪贴板内容、硬件标识或运行日志放入模板或提交。系统权限仍由 Android 控制。
- 固定键盘按新设备屏宽分桶，横屏保留悬浮尺寸。首次准备结束后再设置全拼与九键方案、应用模糊音并重新部署。部署成功才清除待处理标记。插件与模型互相独立，模型复用 DefaultModelInstaller，遵循计费网络限制。翻译走内置市场索引和校验，Windows 剪贴板走自带安装包，均保留已安装的兼容版本。插件开关不等于开启剪贴板同步。
- 跟进上游时用 `--tests "*JiancaiTemplateTest" --tests "*SetupGuide*Test" --tests "*SetupWizard*Test"` 核对设置键名、手势存储、模型 ID 与内置插件文件。设置 `CYIME_RENDER_OUT` 可输出 `jiancai-wizard.png`。不要为验证首装而清除已有手机数据。

## 键盘弹出回弹实测

保留「主题与外观」中的「减轻键盘弹出回弹」开关（`jiancai_show_rebound`）及现有补偿曲线。识别到 HyperOS 4 时默认开启，用户可以手动关闭。

- 在小米 HyperOS 4 真机（1280 × 2772）上，用 `0bcabe3f4` 版在 CyIME 设置页竖屏重复弹出固定键盘。以发送键下缘的稳定位置为基准，关闭时 5 次上冲峰值均为 6 px，开启时 3 次分别为 5、3、3 px。两组最终位置相同，仍有少量回弹。
- 开启时实测输入法窗口底边延伸到屏幕下方 8 px。用户在微信中确认键盘弹出时未再看到底部白边。后续调整窗口或绘制逻辑时，分别复测微信底边和设置页按键位移。

- 小米侧边栏搜索回归路径：竖屏先弹出普通固定键盘再收起，长按侧滑返回，点四方格，点「搜索应用」。窗口从屏幕 y=160..2780 变成 y=8..2780 时，旧版补边仍在局部 y=2612..2619，落到屏幕 y=2620..2627，横穿底排。补边应跟随窗口贴到局部 y=2764..2771，不改变回弹曲线和按键位置。真机从普通固定键盘切换到侧边栏搜索，修复前两次复现，修复后三次均无横线。设置搜索和试打框也无横线，空格下缘仍为 y=2753。

## 本地构建与校验规则（Windows PowerShell 5.1）

1. **环境变量与 ASCII 路径**（规避中文路径 `输入法` 对 CMake/NDK 的影响）：
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\openjdk\jdk-21.0.8"
   $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
   if (Test-Path Y:) { subst Y: /D }
   subst Y: "d:\File\Code\输入法"
   Push-Location Y:\CyIME
   ```
   构建结束务必执行 `Pop-Location; subst Y: /D`。
2. **跳过上游多架构翻译库任务**：所有 Gradle 命令均附带 `-x prepareOfflineTranslateLibraries`。该任务负责引擎库，语言模型由用户在应用内下载。独立任务 `prepareJiancaiEngine` 随 `preReleaseBuild` 运行，优先复用 `app/build/generated/translate-jniLibs/arm64-v8a/libcytranslate.so`。缺失或校验不符时，从上游 1.16.14 官方 arm64 APK 提取，校验 APK 及其中已剥离符号的库的 SHA-256。更新基线时同步核对上游签名、发布摘要、JNI 接口和库摘要。禁止提交 APK、运行库或个人词库。
3. **测试与打包分开执行**（勿将 `--tests` 与 `:app:assembleRelease` 混在同一条命令）：
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest --tests "com.kingzcheung.xime.ui.skin.jiancai.JiancaiPreferencesAndBridgeTest" -x prepareOfflineTranslateLibraries --no-daemon
   .\gradlew.bat :app:assembleRelease -x prepareOfflineTranslateLibraries --no-daemon
   ```
4. **产物与签名校验**：
   - 产物：`app/build/outputs/apk/release/CyIME-<version>-arm64-v8a.apk`
   - `:app:assembleRelease` 结束时必须校验 `lib/arm64-v8a/libcytranslate.so` 及其摘要，缺失或不匹配时构建失败。
   - 本地无 `app/keystore.properties` 时回落 `%USERPROFILE%\.android\debug.keystore`（与 CI 临时密钥不同，不可跨环境覆盖安装）。
   - 因 `minSdk = 28`，校验 v1+v2 须带 `--min-sdk-version 21`：
     `apksigner verify --verbose --print-certs --min-sdk-version 21 <apk>`
5. **网络代理**：`git fetch upstream` / `git push origin jiancai-skin` 前设置 `HTTP_PROXY` / `HTTPS_PROXY` 为 `http://127.0.0.1:7897`。

## 跟随上游更新

- **本地同步**：执行 `.\scripts\sync_upstream.ps1`（使用 `git merge --no-edit` 策略，冲突仅限上表极少数 Hook 行）。遇到旧版源码补丁时先备份本地差异，在临时副本确认与旧补丁完全一致再逆向撤销旧补丁，按新版本重建。`patches/cyime-librime.patch` 与 `RimeDictionary.patch` 如内容相同只应用一次。
- **GitHub Actions**：`.github/workflows/jiancai-sync-build.yml` 使用 Java 21，push 仅跑核心及简彩回归测试。手动 `build_release` 或 `sync_upstream` 才构建和校验 arm64 Release，后者在临时分支合并，全部验证通过再推送。
