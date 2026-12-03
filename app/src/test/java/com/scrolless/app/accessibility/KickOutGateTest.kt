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

    private val countedApps =
        setOf(BlockableApp.REELS, BlockableApp.FACEBOOK, BlockableApp.TIKTOK, BlockableApp.SHORTS, BlockableApp.SNAPCHAT)

    private fun arm(app: BlockableApp = BlockableApp.REELS, isStories: Boolean = false, enabled: Boolean = true, nowMillis: Long = 0L) =
        gate.arm(app, isStories, enabled, nowMillis)

    @Test
    fun `counted apps can wait for the next swipe`() {
        countedApps.forEach {
            assertTrue(it.name, arm(it))
            gate.clear()
        }
    }

    @Test
    fun `apps without a swipe signal can't wait`() {
        val others = BlockableApp.entries - countedApps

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
    fun `the next swipe kicks out once`() {
        arm()

        assertTrue(gate.onSwipe(BlockableApp.REELS))
        assertFalse(gate.isArmed)
        assertFalse(gate.onSwipe(BlockableApp.REELS))
    }

    @Test
    fun `a swipe does nothing when not armed`() {
        assertFalse(gate.onSwipe(BlockableApp.REELS))
    }

    @Test
    fun `a swipe in another app does not kick out`() {
        arm(BlockableApp.REELS)

        assertFalse(gate.onSwipe(BlockableApp.FACEBOOK))
        assertTrue(gate.isArmed)
    }

    @Test
    fun `clearing disarms`() {
        arm()

        gate.clear()

        assertFalse(gate.isArmed)
        assertFalse(gate.onSwipe(BlockableApp.REELS))
    }

    @Test
    fun `a wait with no recognised swipe ends after the limit`() {
        arm(nowMillis = 10_000L)

        assertFalse(gate.hasWaitedTooLong(10_000L + KickOutGate.MAX_WAIT_MILLIS - 1))
        assertTrue(gate.hasWaitedTooLong(10_000L + KickOutGate.MAX_WAIT_MILLIS))
    }

    @Test
    fun `nothing has waited too long when not armed`() {
        assertFalse(gate.hasWaitedTooLong(KickOutGate.MAX_WAIT_MILLIS * 10))
    }
}
