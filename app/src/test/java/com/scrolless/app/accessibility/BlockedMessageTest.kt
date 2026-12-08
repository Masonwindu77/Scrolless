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

import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingConfig
import com.scrolless.app.core.model.BlockingSettings
import com.scrolless.app.core.model.IntervalUsage
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BlockedMessageTest {

    private val hour = 3_600_000L
    private val minute = 60_000L
    private val noon = LocalDate.of(2026, 1, 2).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val settings = BlockingSettings(
        dailyLimitMillis = hour,
        intervalAllowanceMillis = 5 * minute,
        intervalLengthMillis = hour,
        reelLimit = 100,
    )

    private fun config(vararg limits: BlockOption, interval: IntervalUsage = IntervalUsage.NOT_STARTED) =
        BlockingConfig(enabledLimits = limits.toSet(), settings = settings, intervalUsage = interval)

    private fun message(
        config: BlockingConfig?,
        dailyUsageMillis: Long = 0L,
        reelsToday: Int = 0,
        reelsCounted: Boolean = true,
        nowMillis: Long = noon,
        startedAtMillis: Long = nowMillis,
        isStories: Boolean = false,
    ) = blockedMessage(
        RuntimeEnvironment.getApplication(),
        config,
        dailyUsageMillis,
        reelsToday,
        reelsCounted,
        isStories,
        startedAtMillis,
        nowMillis,
    )

    @Test
    fun `daily limit`() {
        assertEquals("You've reached today's limit.", message(config(BlockOption.DailyLimit), dailyUsageMillis = hour))
    }

    @Test
    fun `reel limit`() {
        assertEquals("You've reached today's reel limit.", message(config(BlockOption.ReelLimit), reelsToday = 100))
    }

    @Test
    fun `block all`() {
        assertEquals("Reels are blocked.", message(config(BlockOption.BlockAll, BlockOption.DailyLimit), dailyUsageMillis = hour))
    }

    @Test
    fun `unreadable settings still say something`() {
        assertEquals("Reels are blocked.", message(null))
    }

    @Test
    fun `time interval says when it resets, rounded up to a minute`() {
        val config = config(BlockOption.IntervalTimer, interval = IntervalUsage(startMillis = noon, usageMillis = 5 * minute))

        assertEquals("Time's up for now. Resets in 12m.", message(config, nowMillis = noon + 48 * minute + 30_000))
    }

    @Test
    fun `time interval that this viewing started and has not saved yet`() {
        val message = message(config(BlockOption.IntervalTimer), startedAtMillis = noon, nowMillis = noon + 5 * minute)

        assertEquals("Time's up for now. Resets in 55m.", message)
    }

    @Test
    fun `with several reached it names the daily limit over the interval`() {
        val config = config(
            BlockOption.DailyLimit,
            BlockOption.IntervalTimer,
            interval = IntervalUsage(startMillis = noon, usageMillis = 5 * minute),
        )

        assertEquals("You've reached today's limit.", message(config, dailyUsageMillis = hour))
    }

    @Test
    fun `with several on it names the one that was reached`() {
        val config = config(BlockOption.DailyLimit, BlockOption.ReelLimit)

        assertEquals("You've reached today's reel limit.", message(config, reelsToday = 100))
    }

    @Test
    fun `the reel limit is not named where reels are not counted`() {
        val config = config(BlockOption.DailyLimit, BlockOption.ReelLimit)

        assertEquals(
            "You've reached today's limit.",
            message(config, dailyUsageMillis = hour, reelsToday = 100, reelsCounted = false),
        )
    }

    @Test
    fun `a blocked story says how to keep viewing Stories`() {
        assertEquals(
            "You've reached today's limit. To keep viewing Stories, turn off Include Stories in Scrolless settings.",
            message(config(BlockOption.DailyLimit), dailyUsageMillis = hour, isStories = true),
        )
    }
}
