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
package com.scrolless.app.interrupt

import com.scrolless.app.core.model.BlockableApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShowsInterrupterTest {

    private val reelApps = setOf(BlockableApp.REELS, BlockableApp.FACEBOOK, BlockableApp.SHORTS, BlockableApp.SNAPCHAT)

    @Test
    fun `counted apps that send the user back get the wheel`() {
        reelApps.forEach { assertTrue(it.name, showsInterrupter(it, isStories = false)) }
    }

    @Test
    fun `other apps do not`() {
        (BlockableApp.entries - reelApps).forEach { assertFalse(it.name, showsInterrupter(it, isStories = false)) }
    }

    @Test
    fun `the wheel waits for back to finish on shorts and spotlight`() {
        assertEquals(1_000L, wheelDelayMillis(BlockableApp.SHORTS))
        assertEquals(1_000L, wheelDelayMillis(BlockableApp.SNAPCHAT))
        assertEquals(0L, wheelDelayMillis(BlockableApp.REELS))
        assertEquals(0L, wheelDelayMillis(BlockableApp.FACEBOOK))
    }

    @Test
    fun `stories do not`() {
        reelApps.forEach { assertFalse(it.name, showsInterrupter(it, isStories = true)) }
    }
}
