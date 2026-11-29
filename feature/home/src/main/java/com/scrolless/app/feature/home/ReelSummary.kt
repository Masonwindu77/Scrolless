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

import androidx.compose.runtime.Immutable
import com.scrolless.app.core.model.BlockableApp
import com.scrolless.app.core.model.DailyReelCount
import java.time.LocalDate
import kotlin.math.roundToInt

/** Reel counts shown on the home screen. */
@Immutable
data class ReelSummary(
    val todayByApp: Map<BlockableApp, Int> = emptyMap(),
    /** Today and the six days before it, newest first. */
    val last7Days: List<ReelDayTotal> = emptyList(),
) {
    val todayTotal: Int get() = todayByApp.values.sum()

    /** Average per day, today included. Days before the first recorded one are left out. */
    val dailyAverage: Int
        get() {
            val totals = last7Days.map { it.total }.dropLastWhile { it == 0 }
            return if (totals.isEmpty()) 0 else totals.average().roundToInt()
        }
}

@Immutable
data class ReelDayTotal(val date: LocalDate, val total: Int)

internal fun buildReelSummary(today: LocalDate, counts: List<DailyReelCount>): ReelSummary {
    val rowsByDate = counts.groupBy { it.date }
    return ReelSummary(
        todayByApp = rowsByDate[today].orEmpty().associate { it.app to it.count },
        last7Days = (0L..6L).map { daysAgo ->
            val date = today.minusDays(daysAgo)
            ReelDayTotal(date, rowsByDate[date].orEmpty().sumOf { it.count })
        },
    )
}
