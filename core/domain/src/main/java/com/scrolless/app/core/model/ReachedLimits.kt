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
package com.scrolless.app.core.model

import java.time.Instant
import java.time.ZoneId

/**
 * The limits that block right now, the one that keeps blocking longest first.
 *
 * A viewing that started at [viewingStartedAtMillis] and isn't saved yet counts toward the time limits.
 * Pass [nowMillis] for it when nothing is being watched.
 */
fun BlockingConfig.reachedLimits(
    dailyUsageMillis: Long,
    reelsToday: Int,
    reelsCounted: Boolean,
    viewingStartedAtMillis: Long,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): List<BlockOption> {
    val midnight = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val interval = intervalUsage.plusSession(viewingStartedAtMillis, nowMillis, settings.intervalLengthMillis)
    val liftsAt = enabledLimits.mapNotNull { limit ->
        val until = when (limit) {
            BlockOption.BlockAll -> Long.MAX_VALUE

            BlockOption.DailyLimit -> midnight.takeIf {
                settings.dailyLimitMillis > 0L &&
                    dailyUsageMillis + (nowMillis - viewingStartedAtMillis) >= settings.dailyLimitMillis
            }

            BlockOption.IntervalTimer -> (interval.startMillis + settings.intervalLengthMillis).takeIf {
                settings.intervalAllowanceMillis > 0L &&
                    settings.intervalLengthMillis > 0L &&
                    interval.usageMillis >= settings.intervalAllowanceMillis
            }

            BlockOption.ReelLimit -> midnight.takeIf { reelsCounted && settings.reelLimit in 1..reelsToday }
        }
        until?.let { limit to it }
    }
    return liftsAt.sortedWith(compareByDescending<Pair<BlockOption, Long>> { it.second }.thenBy { it.first }).map { it.first }
}

/** Whether the interval, rather than the day, is the time limit that will run out first. */
fun BlockingConfig.intervalRunsOutFirst(dailyUsageMillis: Long, nowMillis: Long): Boolean {
    if (BlockOption.IntervalTimer !in enabledLimits) return false
    if (settings.intervalAllowanceMillis <= 0L || settings.intervalLengthMillis <= 0L) return false
    if (BlockOption.DailyLimit !in enabledLimits || settings.dailyLimitMillis <= 0L) return true
    val used = intervalUsage.activeIntervalAt(nowMillis, settings.intervalLengthMillis).usageMillis
    return settings.intervalAllowanceMillis - used < settings.dailyLimitMillis - dailyUsageMillis
}
