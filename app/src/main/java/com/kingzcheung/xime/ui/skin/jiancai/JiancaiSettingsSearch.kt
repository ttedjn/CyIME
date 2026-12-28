package com.kingzcheung.xime.ui.skin.jiancai

import com.kingzcheung.xime.ui.settings.SettingsRoutes
import com.kingzcheung.xime.ui.settings.SettingsSearchEntry
import com.kingzcheung.xime.ui.settings.SettingsSearchIndex

/** 仅切换搜索结果和定位目标，保留上游索引供原生页面间跳转使用。 */
internal fun jiancaiSearchIndex(enabled: Boolean, reboundSupported: Boolean = supportsJiancaiRebound): List<SettingsSearchEntry> {
    val theme = SettingsRoutes.Theme
    val path = "外观 › 主题与外观"
    val skin = SettingsSearchEntry("简彩丨深 Amk 皮肤", path, theme, "简彩 jiancai 百度 皮肤 开关 恢复原生")
    if (!enabled) return listOf(skin) + SettingsSearchIndex

    fun option(title: String, keywords: String) =
        SettingsSearchEntry(title, "$path › 简彩", theme, "简彩 jiancai $keywords")

    return buildList {
        add(skin)
        if (reboundSupported) add(option("减轻键盘弹出回弹", "小米 HyperOS 动画 过冲 弹出过高 回落"))
        add(option("剪贴板配色", "雾蓝灰 暖灰 跟随原版 背景 颜色"))
        add(option("剪贴板图片斜纹", "斜条 斜线 缩略图 预览"))
        add(option("工具栏彩色图标", "彩色工具栏 单色"))
        add(option("点按弹出气泡", "气泡 预览 弹出 按键放大"))
        add(option("键面上下滑角标", "键上显示的角标 提示 符号"))
        add(option("打拼音时 Shift / 123 变形", "分词 清空 Esc"))
        add(option("Shift 点按循环三态", "大小写 双击 锁定大写"))
        add(option("长按空格触发语音", "按住说话 语音输入 上滑取消"))
        add(option("退格直接删编码/字（跳过联想）", "退格直接删字 删除键 收起联想 清空 跳过联想"))
        for (entry in SettingsSearchIndex) {
            when {
                entry.title == "退格直接删字" || entry.title == "点按弹出气泡" -> continue
                entry.target == theme && entry.anchor != null && entry.title != "图标设置" ->
                    add(entry.copy(path = "$path › 需先关闭皮肤", anchor = skin.anchor, section = null))
                else -> add(entry)
            }
        }
    }
}
