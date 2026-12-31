package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import com.kingzcheung.xime.BuildConfig
import com.kingzcheung.xime.plugin.core.runtime.PluginManager
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.settings.XimeIndexParser
import com.kingzcheung.xime.settings.XimeIndexSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

internal object JiancaiTemplatePlugins {
    const val TRANSLATE = "com.kingzcheung.xime.plugin.translate"
    const val WINDOWS = "com.cyime.plugin.windows_clipboard"

    // 只补缺失的内置包，保留已安装的兼容版本和用户配置。启用插件不代表开启同步或授予联网许可。
    suspend fun prepare(context: Context): List<String> {
        if (withTimeoutOrNull(10_000) { PluginManager.awaitInitialization() } == null) {
            return listOf("插件初始化")
        }
        return pending { id ->
            if (PluginManager.getAllInstallPlugins().none { it.id == id }) {
                when (id) {
                    WINDOWS -> PluginManager.installPluginFromAssets("builtin-plugins/windows-clipboard.xipk", forceOverwrite = false)
                    TRANSLATE -> {
                        val entry = XimeIndexSource.bundledPlugins(context).plugins.first { it.id == id }
                        check(XimeIndexParser.toPluginItem(entry, BuildConfig.VERSION_NAME, emptyMap()).compatible)
                        val version = entry.versions.first { it.version == entry.currentVersion }
                        XimeIndexSource.installMarketPlugin(context, id, version)
                    }
                }
            }
            val info = PluginManager.getAllInstallPlugins().first { it.id == id }
            check(PluginManager.isPluginHostCompatible(info))
            if (!SettingsPreferences.isPluginEnabled(context, id)) SettingsPreferences.setPluginEnabled(context, id, true)
            id in PluginManager.loadedPluginsFlow.value || PluginManager.launchPlugin(id)
        }
    }

    internal suspend fun pending(activate: suspend (String) -> Boolean): List<String> = buildList {
        for ((id, name) in listOf(WINDOWS to "Windows 剪贴板", TRANSLATE to "翻译")) {
            val ready = try {
                activate(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (!ready) add(name)
        }
    }
}
