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
package com.scrolless.app.feature.home

import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingConfig
import com.scrolless.app.core.model.BlockingSettings
import com.scrolless.app.core.model.IntervalUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LimitStatusTest {

    private val minute = 60_000L
    private val now = 1_000 * minute
    private val settings = BlockingSettings(
        dailyLimitMillis = 60 * minute,
        intervalAllowanceMillis = 10 * minute,
        intervalLengthMillis = 60 * minute,
        reelLimit = 100,
    )

    private fun status(
        vararg limits: BlockOption,
        usage: Long = 0L,
        reels: Int = 0,
        intervalUsed: Long = 0L,
        settings: BlockingSettings = this.settings,
    ) = limitStatus(
        config = BlockingConfig(
            enabledLimits = limits.toSet(),
            settings = settings,
            intervalUsage = IntervalUsage(startMillis = now - minute, usageMillis = intervalUsed),
        ),
        dailyUsageMillis = usage,
        reelsToday = reels,
        nowMillis = now,
    )

    @Test
    fun `nothing on shows nothing`() {
        assertEquals(LimitStatus(), status())
    }

    @Test
    fun `a single limit is the ring`() {
        val status = status(BlockOption.DailyLimit, usage = 30 * minute)

        assertEquals(BlockOption.DailyLimit, status.ring)
        assertEquals(50, status.ringProgress)
        assertEquals(emptyList<BlockOption>(), status.others)
    }

    @Test
    fun `the ring takes the limit with the highest share used and the rest follow`() {
        val status = status(
            BlockOption.DailyLimit,
            BlockOption.IntervalTimer,
            BlockOption.ReelLimit,
            usage = 30 * minute,
            intervalUsed = 2 * minute,
            reels = 80,
        )

        assertEquals(BlockOption.ReelLimit, status.ring)
        assertEquals(80, status.ringProgress)
        assertEquals(listOf(BlockOption.DailyLimit, BlockOption.IntervalTimer), status.others)
        assertEquals(50, status.timeProgress)
    }

    @Test
    fun `with several reached the ring takes the one that blocks longest`() {
        val status = status(BlockOption.DailyLimit, BlockOption.IntervalTimer, usage = 60 * minute, intervalUsed = 30 * minute)

        assertEquals(BlockOption.DailyLimit, status.ring)
        assertEquals(listOf(BlockOption.DailyLimit, BlockOption.IntervalTimer), status.reached)
    }

    @Test
    fun `block all takes the ring and the other limits stay listed`() {
        val status = status(BlockOption.BlockAll, BlockOption.DailyLimit)

        assertEquals(BlockOption.BlockAll, status.ring)
        assertEquals(0, status.ringProgress)
        assertEquals(listOf(BlockOption.DailyLimit), status.others)
        assertEquals(listOf(BlockOption.BlockAll), status.reached)
    }

    @Test
    fun `a limit that was never configured is left out`() {
        val status = status(BlockOption.ReelLimit, settings = BlockingSettings())

        assertNull(status.ring)
        assertEquals(emptyList<BlockOption>(), status.others)
    }

    @Test
    fun `usage too small to round up still shows`() {
        assertEquals(1, status(BlockOption.DailyLimit, usage = 1L).ringProgress)
    }

    @Test
    fun `without a time limit there is no time progress`() {
        assertNull(status(BlockOption.ReelLimit, reels = 10).timeProgress)
    }
}
