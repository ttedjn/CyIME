package com.kingzcheung.xime.ui.skin.jiancai

import android.app.Application
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.settings.LetterSwipeBindings
import com.kingzcheung.xime.settings.QwertySwipeSymbols
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.settings.SetupStatus
import com.kingzcheung.xime.ui.settings.SetupWizardContent
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w390dp-h844dp-port-xhdpi")
class JiancaiTemplateTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun keepsPersonalSettingsAndAppliesKeyboard() {
        val p = SettingsPreferences.getPrefsPublic(context)
        p.edit().putString("webdav_password", "test").putBoolean("jiancai_skin_enabled", false)
            .putInt("keyboard_height_dp", 190).putBoolean("show_correction_marks", true).commit()
        val board = context.getSharedPreferences("clipboard_board", 0)
        board.edit().putString("private_item", "untouched").commit()
        JiancaiTemplate.writeKeyboard(context)
        assertEquals("test", p.getString("webdav_password", null))
        assertEquals("untouched", board.getString("private_item", null))
        assertFalse(p.contains("setup_completed"))
        assertFalse(p.contains("plugin_net_pending_com.kingzcheung.xime.plugin.translate"))
        assertTrue(SettingsPreferences.isJiancaiSkinEnabled(context))
        assertFalse(p.getBoolean("show_correction_marks", true))
        assertEquals(295, SettingsPreferences.getKeyboardHeightDp(context))
        assertFalse(SettingsPreferences.isFloatingMode(context))
        assertTrue(SettingsPreferences.isFloatingMode(context, true))
        assertEquals(464, SettingsPreferences.getFloatingWidthDp(context, true))
        assertEquals(19, SettingsPreferences.getCandidateTextSize(context))
        assertEquals(listOf("schema","emoji","edit","clipboard","handwriting_lookup"), SettingsPreferences.getToolbarButtons(context))
        assertTrue("reading_lock" in SettingsPreferences.getMenuButtons(context))
        assertEquals("clipboard", LetterSwipeBindings.load(context, false)["b.down"])
        val symbols = QwertySwipeSymbols.load(context, false)
        assertEquals(52, symbols.size)
        assertEquals("1", symbols["up.q"])
        assertEquals("[", symbols["up.b"])
        assertEquals("]", symbols["up.n"])
        assertEquals(8, com.kingzcheung.xime.settings.SpellingPatches.fuzzy(context).size)
        assertFalse(SettingsPreferences.isClipboardSyncEnabled(context))
        assertEquals("rime_ice", SettingsPreferences.getCurrentSchema(context))
        assertEquals(20, board.getInt("jiancai_reader_size", 0))
    }

    @Test fun allTargetsExistAndAreDownloadable() {
        val models = JiancaiTemplate.models
        assertEquals(10, models.size)
        for (id in models) {
            val model = com.kingzcheung.xime.model.ModelManager.getModel(id)
            assertTrue(id, model?.downloadableVersions?.isNotEmpty() == true)
        }
        assertEquals(setOf("t9-ngram-small"), models.filter { it.startsWith("t9-") }.toSet())
    }

    @Test fun matchingPluginsArePackaged() {
        context.assets.open("builtin-plugins/windows-clipboard.xipk").use { assertTrue(it.read() >= 0) }
        val translate = com.kingzcheung.xime.settings.XimeIndexSource.bundledPlugins(context)
            .plugins.first { it.id == JiancaiTemplatePlugins.TRANSLATE }
        val version = translate.versions.first { it.version == translate.currentVersion }
        val file = version.downloadUrls.first().url.substringAfterLast('/')
        context.assets.open("plugin-market/packages/$file").use { assertTrue(it.read() >= 0) }
    }

    @Test fun failureOfOnePluginDoesNotSkipTheOther() = runBlocking {
        val seen = mutableListOf<String>()
        val pending = JiancaiTemplatePlugins.pending {
            seen.add(it)
            if (it == JiancaiTemplatePlugins.WINDOWS) error("missing")
            true
        }
        assertEquals(listOf("Windows 剪贴板"), pending)
        assertEquals(listOf(JiancaiTemplatePlugins.WINDOWS, JiancaiTemplatePlugins.TRANSLATE), seen)
        assertTrue(JiancaiTemplatePlugins.pending { true }.isEmpty())
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun templateIsAnExplicitChoiceOnTheFirstScreen() {
        lateinit var view: android.view.View
        var applied by mutableStateOf(false)
        rule.setContent {
            view = LocalView.current
            MaterialTheme {
                SetupWizardContent(
                    status = SetupStatus(), onEnable = {}, onSchemas = {}, onRetry = {}, onSwitch = {}, onFinish = {},
                    templateApplied = applied, template = {
                        JiancaiTemplateCard(false, applied, { applied = true }, {})
                    },
                )
            }
        }
        rule.waitForIdle()
        assertFalse(applied)
        System.getenv("CYIME_RENDER_OUT")?.let { out ->
            rule.runOnIdle {
                val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
                view.draw(android.graphics.Canvas(bitmap))
                java.io.File(out, "jiancai-wizard.png").outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
        rule.onNodeWithText("一键应用简彩").performClick()
        rule.onNodeWithText("简彩 · 已应用").assertExists()
        rule.onNodeWithText("去系统设置启用").assertExists()
    }
}
