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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KickOutGateTest {

    private val gate = KickOutGate()

    private fun arm(app: BlockableApp = BlockableApp.REELS, isStories: Boolean = false, enabled: Boolean = true, nowMillis: Long = 1_000) =
        gate.arm(app, isStories, enabled, nowMillis)

    @Test
    fun `instagram and facebook reels can wait for the next swipe`() {
        assertTrue(arm(BlockableApp.REELS))
        gate.clear()
        assertTrue(arm(BlockableApp.FACEBOOK))
    }

    @Test
    fun `apps without a swipe signal can't wait`() {
        val others = BlockableApp.entries - setOf(BlockableApp.REELS, BlockableApp.FACEBOOK)

        others.forEach { assertFalse(it.name, arm(it)) }
        assertFalse(gate.isArmed)
    }

    @Test
    fun `stories can't wait`() {
        assertFalse(arm(isStories = true))
        assertFalse(gate.isArmed)
    }

    @Test
    fun `nothing waits when the setting is off`() {
        assertFalse(arm(enabled = false))
        assertFalse(gate.isArmed)
    }

    @Test
    fun `the next new reel kicks out once`() {
        arm()

        assertTrue(gate.onNewReel(BlockableApp.REELS))
        assertFalse(gate.isArmed)
        assertFalse(gate.onNewReel(BlockableApp.REELS))
    }

    @Test
    fun `a new reel does nothing when not armed`() {
        assertFalse(gate.onNewReel(BlockableApp.REELS))
    }

    @Test
    fun `a new reel in another app does not kick out`() {
        arm(BlockableApp.REELS)

        assertFalse(gate.onNewReel(BlockableApp.FACEBOOK))
        assertTrue(gate.isArmed)
    }

    @Test
    fun `the deadline is 90 seconds after arming`() {
        arm(nowMillis = 1_000)

        assertFalse(gate.isExpired(90_999))
        assertTrue(gate.isExpired(91_000))
    }

    @Test
    fun `arming again does not push the deadline back`() {
        arm(nowMillis = 1_000)
        arm(nowMillis = 60_000)

        assertTrue(gate.isExpired(91_000))
    }

    @Test
    fun `clearing disarms`() {
        arm()

        gate.clear()

        assertFalse(gate.isArmed)
        assertFalse(gate.isExpired(Long.MAX_VALUE))
        assertFalse(gate.onNewReel(BlockableApp.REELS))
    }
}
