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

    private fun message(config: BlockingConfig?, startedAtMillis: Long = 0L, nowMillis: Long = 0L) =
        blockedMessage(RuntimeEnvironment.getApplication(), config, startedAtMillis, nowMillis)

    private fun interval(usage: IntervalUsage) = BlockingConfig(
        activeOption = BlockOption.IntervalTimer,
        settings = BlockingSettings(intervalAllowanceMillis = 5 * minute, intervalLengthMillis = hour),
        intervalUsage = usage,
    )

    @Test
    fun `daily limit`() {
        assertEquals("You've reached today's limit.", message(BlockingConfig(BlockOption.DailyLimit)))
    }

    @Test
    fun `reel limit`() {
        assertEquals("You've reached today's reel limit.", message(BlockingConfig(BlockOption.ReelLimit)))
    }

    @Test
    fun `block all`() {
        assertEquals("Reels are blocked.", message(BlockingConfig(BlockOption.BlockAll)))
    }

    @Test
    fun `unreadable settings still say something`() {
        assertEquals("Reels are blocked.", message(null))
    }

    @Test
    fun `time interval says when it resets, rounded up to a minute`() {
        val config = interval(IntervalUsage(startMillis = 10 * hour, usageMillis = 5 * minute))
        val now = 10 * hour + 48 * minute + 30_000

        assertEquals("Time's up for now. Resets in 12m.", message(config, startedAtMillis = now, nowMillis = now))
    }

    @Test
    fun `time interval that this viewing started and has not saved yet`() {
        val config = interval(IntervalUsage.NOT_STARTED)

        assertEquals(
            "Time's up for now. Resets in 55m.",
            message(config, startedAtMillis = 10 * hour, nowMillis = 10 * hour + 5 * minute),
        )
    }
}
