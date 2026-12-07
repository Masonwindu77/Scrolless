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
package com.scrolless.app.core.domain.handler

import com.scrolless.app.core.blocking.handler.BlockOptionHandler
import com.scrolless.app.core.blocking.handler.CombinedBlockHandler
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CombinedBlockHandlerTest {

    private val daily = FakeHandler()
    private val interval = FakeHandler()
    private val reels = FakeHandler()
    private val blockAll = FakeHandler(blocks = true, result = BlockingResult.Continue)

    private val limits = CombinedBlockHandler(
        mapOf(BlockOption.DailyLimit to daily, BlockOption.IntervalTimer to interval, BlockOption.ReelLimit to reels),
    )

    @Test
    fun `with no limits on nothing is blocked`() = runTest {
        val none = CombinedBlockHandler(emptyMap())

        assertFalse(none.onEnterContent(currentDailyUsage = 0L, reelsCounted = true))
        assertFalse(none.shouldBlockContent(currentDailyUsage = 0L, reelsCounted = true))
        assertEquals(BlockingResult.Continue, none.onPeriodicCheck(currentDailyUsage = 0L, elapsedTime = 0L, reelsCounted = true))
    }

    @Test
    fun `any limit that says block blocks`() = runTest {
        assertFalse(limits.onEnterContent(currentDailyUsage = 0L, reelsCounted = true))

        interval.blocks = true

        assertTrue(limits.onEnterContent(currentDailyUsage = 0L, reelsCounted = true))
        assertTrue(limits.shouldBlockContent(currentDailyUsage = 0L, reelsCounted = true))
    }

    @Test
    fun `blocking now beats checking later`() = runTest {
        daily.result = BlockingResult.CheckLater(500L)
        reels.result = BlockingResult.BlockNow

        assertEquals(BlockingResult.BlockNow, limits.onPeriodicCheck(currentDailyUsage = 0L, elapsedTime = 0L, reelsCounted = true))
    }

    @Test
    fun `the earliest requested check wins and beats continuing`() = runTest {
        daily.result = BlockingResult.CheckLater(60_000L)
        interval.result = BlockingResult.CheckLater(5_000L)
        reels.result = BlockingResult.Continue

        assertEquals(
            BlockingResult.CheckLater(5_000L),
            limits.onPeriodicCheck(currentDailyUsage = 0L, elapsedTime = 0L, reelsCounted = true),
        )
    }

    @Test
    fun `every limit hears about a finished session`() = runTest {
        limits.onExitContent(sessionStartMillis = 10L, sessionEndMillis = 20L)

        listOf(daily, interval, reels).forEach { assertEquals(listOf(10L to 20L), it.exits) }
    }

    @Test
    fun `the reel limit is ignored where reels are not counted`() = runTest {
        reels.blocks = true
        reels.result = BlockingResult.BlockNow
        daily.result = BlockingResult.CheckLater(60_000L)

        assertFalse(limits.onEnterContent(currentDailyUsage = 0L, reelsCounted = false))
        assertFalse(limits.shouldBlockContent(currentDailyUsage = 0L, reelsCounted = false))
        assertEquals(
            BlockingResult.CheckLater(60_000L),
            limits.onPeriodicCheck(currentDailyUsage = 0L, elapsedTime = 0L, reelsCounted = false),
        )
    }

    @Test
    fun `the other limits still block where reels are not counted`() = runTest {
        daily.blocks = true

        assertTrue(limits.onEnterContent(currentDailyUsage = 0L, reelsCounted = false))
    }

    @Test
    fun `block all decides alone so it can hold back repeated blocks`() = runTest {
        daily.result = BlockingResult.BlockNow
        val everything = CombinedBlockHandler(mapOf(BlockOption.BlockAll to blockAll, BlockOption.DailyLimit to daily))

        assertTrue(everything.onEnterContent(currentDailyUsage = 0L, reelsCounted = false))
        assertEquals(BlockingResult.Continue, everything.onPeriodicCheck(currentDailyUsage = 0L, elapsedTime = 0L, reelsCounted = true))
    }

    @Test
    fun `limits under block all still hear about a finished session`() = runTest {
        val everything = CombinedBlockHandler(mapOf(BlockOption.BlockAll to blockAll, BlockOption.IntervalTimer to interval))

        everything.onExitContent(sessionStartMillis = 10L, sessionEndMillis = 20L)

        assertEquals(listOf(10L to 20L), interval.exits)
        assertEquals(listOf(10L to 20L), blockAll.exits)
    }

    private class FakeHandler(var blocks: Boolean = false, var result: BlockingResult = BlockingResult.Continue) : BlockOptionHandler {
        val exits = mutableListOf<Pair<Long, Long>>()

        override suspend fun shouldBlockContent(currentDailyUsage: Long): Boolean = blocks

        override suspend fun onPeriodicCheck(currentDailyUsage: Long, elapsedTime: Long): BlockingResult = result

        override suspend fun onExitContent(sessionStartMillis: Long, sessionEndMillis: Long) {
            exits += sessionStartMillis to sessionEndMillis
        }
    }
}
