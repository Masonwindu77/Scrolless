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
import com.scrolless.app.core.model.intervalRunsOutFirst
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntervalRunsOutFirstTest {

    private val now = 100_000_000L
    private val settings = BlockingSettings(
        dailyLimitMillis = 3_600_000L,
        intervalAllowanceMillis = 300_000L,
        intervalLengthMillis = 3_600_000L,
    )

    private fun config(vararg limits: BlockOption, interval: IntervalUsage = IntervalUsage.NOT_STARTED) =
        BlockingConfig(enabledLimits = limits.toSet(), settings = settings, intervalUsage = interval)

    @Test
    fun `with neither time limit on the day is shown`() {
        assertFalse(config().intervalRunsOutFirst(dailyUsageMillis = 0L, nowMillis = now))
        assertFalse(config(BlockOption.ReelLimit).intervalRunsOutFirst(dailyUsageMillis = 0L, nowMillis = now))
    }

    @Test
    fun `the only time limit on is the one shown`() {
        assertTrue(config(BlockOption.IntervalTimer).intervalRunsOutFirst(dailyUsageMillis = 0L, nowMillis = now))
        assertFalse(config(BlockOption.DailyLimit).intervalRunsOutFirst(dailyUsageMillis = 0L, nowMillis = now))
    }

    @Test
    fun `with both on the one with less left is shown`() {
        val both = config(BlockOption.DailyLimit, BlockOption.IntervalTimer)

        assertTrue(both.intervalRunsOutFirst(dailyUsageMillis = 0L, nowMillis = now))
        assertFalse(both.intervalRunsOutFirst(dailyUsageMillis = 3_500_000L, nowMillis = now))
    }

    @Test
    fun `usage from an interval that has ended no longer counts`() {
        val ended = IntervalUsage(startMillis = now - 4_000_000L, usageMillis = 290_000L)
        val both = config(BlockOption.DailyLimit, BlockOption.IntervalTimer, interval = ended)

        assertFalse(both.intervalRunsOutFirst(dailyUsageMillis = 3_400_000L, nowMillis = now))
    }
}
