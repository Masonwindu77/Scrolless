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

import com.scrolless.app.core.model.BlockableApp
import com.scrolless.app.core.model.ResolvedBlockableApp
import com.scrolless.app.ui.overlay.ContentCover
import com.scrolless.app.ui.overlay.ContentCoverTarget
import com.scrolless.app.ui.overlay.FeedScrollMotion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedHiderTest {
    private val instagram = ResolvedBlockableApp(BlockableApp.REELS, "com.instagram.android")
    private val video = ContentCover(ContentCoverTarget.Screen(ContentBounds(0, 100, 1080, 900)), 1, 2, true)
    private var timeUp = false
    private var onScreen: ContentCover? = video
    private var scans = 0
    private val askedFor = mutableListOf<ResolvedBlockableApp>()
    private val screen = RecordingScreen()

    @Test
    fun `whether time is up is asked for the watched app`() = hiderTest { hider ->
        hider.watch(instagram)
        runCurrent()

        assertEquals(instagram, askedFor.last())
        hider.watch(null)
    }

    @Test
    fun `videos play while time is left`() = hiderTest { hider ->
        hider.watch(instagram)
        advanceTimeBy(3_000)

        assertNull(screen.shown)
        assertEquals(0, scans)
        assertFalse(hider.isTimeUp)
    }

    @Test
    fun `videos are hidden once time runs out and shown again when more is allowed`() = hiderTest { hider ->
        hider.watch(instagram)
        runCurrent()
        timeUp = true
        advanceTimeBy(1_001)
        assertEquals(video, screen.shown)
        assertTrue(hider.isTimeUp)

        timeUp = false
        advanceTimeBy(1_000)
        assertNull(screen.shown)
    }

    @Test
    fun `a cover is removed when its video is gone`() = hiderTest { hider ->
        timeUp = true
        hider.watch(instagram)
        runCurrent()
        onScreen = null
        hider.onContentChanged()
        runCurrent()

        assertNull(screen.shown)
    }

    @Test
    fun `leaving the feed removes the cover and stops checking`() = hiderTest { hider ->
        timeUp = true
        hider.watch(instagram)
        runCurrent()
        hider.watch(null)
        val scansSoFar = scans
        advanceTimeBy(3_000)

        assertNull(screen.shown)
        assertEquals(scansSoFar, scans)
        assertFalse(hider.isTimeUp)
    }

    @Test
    fun `leaving does not touch a screen with no feed cover`() = hiderTest { hider ->
        hider.watch(instagram)
        runCurrent()
        hider.watch(null)

        assertEquals(0, screen.hides)
    }

    @Test
    fun `scrolling moves the covers until the feed settles`() = hiderTest { hider ->
        timeUp = true
        hider.watch(instagram)
        runCurrent()
        hider.onScroll(40, 500)
        runCurrent()
        assertEquals(listOf(40), screen.scrolls)
        assertEquals(0, screen.stops)

        advanceTimeBy(FeedScrollMotion.IDLE_MILLIS + 1)
        assertEquals(1, screen.stops)
    }

    @Test
    fun `scrolling does nothing while time is left`() = hiderTest { hider ->
        hider.watch(instagram)
        runCurrent()
        hider.onScroll(40, 500)
        hider.onContentChanged()
        runCurrent()

        assertTrue(screen.scrolls.isEmpty())
        assertEquals(0, scans)
    }

    private fun hiderTest(block: suspend TestScope.(FeedHider) -> Unit) = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val hider = FeedHider(
            scope = TestScope(dispatcher),
            screen = screen,
            checkTimeUp = { app ->
                askedFor += app
                timeUp
            },
            scanFor = { _, _ ->
                {
                    scans++
                    onScreen
                }
            },
            worker = dispatcher,
        )
        block(hider)
        hider.watch(null)
    }

    private class RecordingScreen : FeedCoverScreen {
        var shown: ContentCover? = null
        var hides = 0
        var stops = 0
        val scrolls = mutableListOf<Int>()

        override fun show(cover: ContentCover): Boolean {
            shown = cover
            return true
        }

        override fun hide() {
            hides++
            shown = null
        }

        override fun onScroll(deltaY: Int, eventTime: Long) {
            scrolls += deltaY
        }

        override fun stopScroll() {
            stops++
        }
    }
}
