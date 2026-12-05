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
package com.scrolless.app.core.domain.model

import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingConfig
import com.scrolless.app.core.model.BlockingSettings
import com.scrolless.app.core.model.IntervalUsage
import com.scrolless.app.core.model.reachedLimits
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class ReachedLimitsTest {

    private val zone = ZoneOffset.UTC
    private val noon = millisAt(12, 0)

    private val settings = BlockingSettings(
        dailyLimitMillis = minutes(60),
        intervalAllowanceMillis = minutes(5),
        intervalLengthMillis = minutes(60),
        reelLimit = 100,
    )

    @Test
    fun `nothing is reached while every limit has room`() {
        val config = config(BlockOption.DailyLimit, BlockOption.IntervalTimer, BlockOption.ReelLimit)

        assertEquals(emptyList<BlockOption>(), reached(config, dailyUsage = minutes(10), reels = 10))
    }

    @Test
    fun `each limit is reached on its own`() {
        assertEquals(listOf(BlockOption.DailyLimit), reached(config(BlockOption.DailyLimit), dailyUsage = minutes(60)))
        assertEquals(listOf(BlockOption.ReelLimit), reached(config(BlockOption.ReelLimit), reels = 100))
        assertEquals(
            listOf(BlockOption.IntervalTimer),
            reached(config(BlockOption.IntervalTimer, interval = IntervalUsage(noon - minutes(10), minutes(5)))),
        )
        assertEquals(listOf(BlockOption.BlockAll), reached(config(BlockOption.BlockAll)))
    }

    @Test
    fun `a limit that is off is never reached`() {
        assertEquals(emptyList<BlockOption>(), reached(config(), dailyUsage = minutes(600), reels = 600))
    }

    @Test
    fun `a limit that was never configured is never reached`() {
        val config = BlockingConfig(enabledLimits = setOf(BlockOption.ReelLimit), settings = BlockingSettings())

        assertEquals(emptyList<BlockOption>(), reached(config))
    }

    @Test
    fun `the viewing not yet saved counts toward time limits`() {
        val daily = reached(config(BlockOption.DailyLimit), dailyUsage = minutes(55), viewingStart = noon - minutes(5))
        val interval = reached(config(BlockOption.IntervalTimer), viewingStart = noon - minutes(5))

        assertEquals(listOf(BlockOption.DailyLimit), daily)
        assertEquals(listOf(BlockOption.IntervalTimer), interval)
    }

    @Test
    fun `an interval whose window has ended is not reached`() {
        val config = config(BlockOption.IntervalTimer, interval = IntervalUsage(noon - minutes(90), minutes(5)))

        assertEquals(emptyList<BlockOption>(), reached(config))
    }

    @Test
    fun `the reel limit is not reached where reels are not counted`() {
        assertEquals(emptyList<BlockOption>(), reached(config(BlockOption.ReelLimit), reels = 100, reelsCounted = false))
    }

    @Test
    fun `block all comes first, then the daily limit, the reel limit and the interval`() {
        val config = config(
            BlockOption.IntervalTimer,
            BlockOption.ReelLimit,
            BlockOption.DailyLimit,
            BlockOption.BlockAll,
            interval = IntervalUsage(noon - minutes(10), minutes(5)),
        )

        assertEquals(
            listOf(BlockOption.BlockAll, BlockOption.DailyLimit, BlockOption.ReelLimit, BlockOption.IntervalTimer),
            reached(config, dailyUsage = minutes(60), reels = 100),
        )
    }

    @Test
    fun `an interval that resets after midnight outlasts the daily limit`() {
        val late = millisAt(23, 50)
        val config = config(BlockOption.DailyLimit, BlockOption.IntervalTimer, interval = IntervalUsage(late - minutes(10), minutes(5)))

        assertEquals(
            listOf(BlockOption.IntervalTimer, BlockOption.DailyLimit),
            reached(config, dailyUsage = minutes(60), now = late),
        )
    }

    private fun config(vararg limits: BlockOption, interval: IntervalUsage = IntervalUsage.NOT_STARTED) =
        BlockingConfig(enabledLimits = limits.toSet(), settings = settings, intervalUsage = interval)

    private fun reached(
        config: BlockingConfig,
        dailyUsage: Long = 0L,
        reels: Int = 0,
        reelsCounted: Boolean = true,
        now: Long = noon,
        viewingStart: Long = now,
    ) = config.reachedLimits(
        dailyUsageMillis = dailyUsage,
        reelsToday = reels,
        reelsCounted = reelsCounted,
        viewingStartedAtMillis = viewingStart,
        nowMillis = now,
        zone = zone,
    )

    private fun minutes(count: Int) = count * 60_000L

    private fun millisAt(hour: Int, minute: Int) = LocalDateTime.of(2026, 1, 2, hour, minute).toInstant(zone).toEpochMilli()
}
