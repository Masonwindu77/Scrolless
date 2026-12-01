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

import com.scrolless.app.core.model.BlockableApp
import com.scrolless.app.core.model.DailyReelCount
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ReelSummaryTest {

    private val today = LocalDate.of(2026, 3, 8)

    @Test
    fun `totals today by app and lists seven days newest first, including empty ones`() {
        val summary = buildReelSummary(
            today = today,
            counts = listOf(
                DailyReelCount(today.minusDays(6), BlockableApp.REELS, 5),
                DailyReelCount(today.minusDays(1), BlockableApp.FACEBOOK, 4),
                DailyReelCount(today, BlockableApp.REELS, 3),
                DailyReelCount(today, BlockableApp.FACEBOOK, 2),
            ),
        )

        assertEquals(5, summary.todayTotal)
        assertEquals(mapOf(BlockableApp.REELS to 3, BlockableApp.FACEBOOK to 2), summary.todayByApp)
        assertEquals((0L..6L).map { today.minusDays(it) }, summary.last7Days.map { it.date })
        assertEquals(listOf(5, 4, 0, 0, 0, 0, 5), summary.last7Days.map { it.total })
    }

    @Test
    fun `daily average runs from the first recorded day, including empty days after it`() {
        val summary = buildReelSummary(
            today = today,
            counts = listOf(
                DailyReelCount(today.minusDays(3), BlockableApp.REELS, 10),
                DailyReelCount(today.minusDays(1), BlockableApp.FACEBOOK, 5),
                DailyReelCount(today, BlockableApp.REELS, 3),
            ),
        )

        // 18 reels over 4 days is 4.5, rounded up
        assertEquals(5, summary.dailyAverage)
    }

    @Test
    fun `no counts gives zeros`() {
        val summary = buildReelSummary(today = today, counts = emptyList())

        assertEquals(0, summary.todayTotal)
        assertEquals(emptyMap<BlockableApp, Int>(), summary.todayByApp)
        assertEquals(List(7) { 0 }, summary.last7Days.map { it.total })
        assertEquals(0, summary.dailyAverage)
    }
}
