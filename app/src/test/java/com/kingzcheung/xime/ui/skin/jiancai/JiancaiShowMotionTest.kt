package com.kingzcheung.xime.ui.skin.jiancai

import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class JiancaiShowMotionTest {
    private val decor = FrameLayout(ApplicationProvider.getApplicationContext())
    private val edge = ColorDrawable(0xff090909.toInt())

    @Test fun sidebarSearchChangesStatusBarInsetAfterFirstDraw() {
        decor.layout(0, 0, 1280, 2620)
        val remove = attachJiancaiBottomEdge(decor, edge, 8)
        assertEquals(Rect(0, 2612, 1280, 2620), edge.bounds)
        decor.layout(0, 0, 1280, 2772)
        assertEquals(Rect(0, 2764, 1280, 2772), edge.bounds)
        decor.layout(0, 0, 1280, 2620)
        assertEquals(Rect(0, 2612, 1280, 2620), edge.bounds)
        remove()
    }

    @Test fun cleanupStopsTrackingAndNextShowUsesItsOwnMeasuredExtra() {
        decor.layout(0, 0, 1280, 2620)
        attachJiancaiBottomEdge(decor, edge, 8).invoke()
        val next = ColorDrawable()
        val remove = attachJiancaiBottomEdge(decor, next, 4)
        decor.layout(0, 0, 1080, 2400)
        assertEquals(Rect(0, 2612, 1280, 2620), edge.bounds)
        assertEquals(Rect(0, 2396, 1080, 2400), next.bounds)
        remove()
    }
}
