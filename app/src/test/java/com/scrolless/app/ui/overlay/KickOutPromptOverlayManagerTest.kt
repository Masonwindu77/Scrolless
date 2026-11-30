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
package com.scrolless.app.ui.overlay

import android.os.Looper
import android.widget.TextView
import androidx.core.view.children
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class KickOutPromptOverlayManagerTest {

    private val manager = KickOutPromptOverlayManager()
    private var leaveCount = 0

    @Before
    fun setUp() {
        manager.attachServiceContext(RuntimeEnvironment.getApplication())
        manager.show { leaveCount++ }
    }

    private fun tap(label: String) {
        manager.bar!!.children.filterIsInstance<TextView>().single { it.text == label }.performClick()
    }

    private fun advance(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    @Test
    fun `leave now closes the bar and leaves`() {
        tap("Leave now")

        assertEquals(1, leaveCount)
        assertNull(manager.bar)
    }

    @Test
    fun `after this reel closes the bar without leaving`() {
        tap("After this reel")

        assertEquals(0, leaveCount)
        assertNull(manager.bar)
    }

    @Test
    fun `the bar closes itself after 5 seconds without leaving`() {
        advance(4_999)
        assertNotNull(manager.bar)

        advance(1)
        assertNull(manager.bar)
        assertEquals(0, leaveCount)
    }

    @Test
    fun `an earlier bar's timeout does not close a newer one`() {
        advance(4_000)
        manager.hide()
        manager.show { leaveCount++ }

        advance(4_000)

        assertNotNull(manager.bar)
    }
}
