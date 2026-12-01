/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.accessibility

import android.view.accessibility.AccessibilityEvent
import com.scrolless.app.core.model.BlockableApp
import com.scrolless.app.core.model.ResolvedBlockableApp
import com.scrolless.app.ui.overlay.ContentCover
import com.scrolless.app.ui.overlay.ContentCoverTarget
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class ReelProbeLoggerTest {
    private val app = ResolvedBlockableApp(BlockableApp.TIKTOK, "com.zhiliaoapp.musically")
    private val cover = ContentCover(ContentCoverTarget.Screen(ContentBounds(0, 0, 1080, 2160)), 1, 2)
    private val content = DetectedBlockedContent(app, false, cover)

    @Test
    fun `no session is labelled none`() {
        assertEquals("none", ReelProbeLogger.sessionLabel(null))
    }

    @Test
    fun `active session is labelled viewing with the app`() {
        assertEquals("viewing:TIKTOK", ReelProbeLogger.sessionLabel(ContentSession(content, 1_000)))
    }

    @Test
    fun `covered session is labelled covered with the app`() {
        val session = ContentSession(content, 1_000).also { it.cover(2_000) }

        assertEquals("covered:TIKTOK", ReelProbeLogger.sessionLabel(session))
    }

    @Suppress("DEPRECATION") // AccessibilityEvent(int) needs API 30; this test runs on 28.
    private fun scrollEvent() = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_VIEW_SCROLLED).apply {
        eventTime = 1_234L
        packageName = "com.instagram.android"
        className = "androidx.viewpager.widget.ViewPager"
        fromIndex = 3
        toIndex = 3
        itemCount = 12
        scrollY = 40
        maxScrollY = 900
        scrollDeltaY = 1_800
    }

    @Test
    fun `copies event fields into a sample`() {
        val sample = ReelProbeLogger.sampleOf(scrollEvent(), ContentSession(content, 1_000))

        assertEquals(
            ReelProbeSample(
                eventTimeMillis = 1_234L,
                packageName = "com.instagram.android",
                className = "androidx.viewpager.widget.ViewPager",
                viewId = null, // An obtained event has no source node.
                sourceHeight = null,
                fromIndex = 3,
                toIndex = 3,
                itemCount = 12,
                scrollY = 40,
                maxScrollY = 900,
                scrollDeltaY = 1_800,
                session = "viewing:TIKTOK",
            ),
            sample,
        )
    }
}
