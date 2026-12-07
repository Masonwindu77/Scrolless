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
package com.scrolless.app.core.data.repository

import com.scrolless.app.core.blocking.time.TimeProvider
import com.scrolless.app.core.data.database.dao.UserSettingsDao
import com.scrolless.app.core.data.database.model.UserSettingsEntity
import com.scrolless.app.core.model.BlockOption
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockingConfigRepositoryImplTest {

    private val dao = mockk<UserSettingsDao>(relaxed = true)
    private var nowMillis = 5_000L
    private val timeProvider = object : TimeProvider {
        override fun currentTimeInMillis(): Long = nowMillis
        override fun localDateNow(): LocalDate = LocalDate.EPOCH
        override fun localDateTimeNow(): LocalDateTime = LocalDateTime.MIN
    }
    private val repository = BlockingConfigRepositoryImpl(dao, timeProvider)

    @Test
    fun `changing the interval settings keeps the running window`() = runTest {
        nowMillis = 5_000L
        coEvery { dao.getUserSettings() } returns config(windowStartMillis = 1_000L, usageMillis = 4_000L)

        repository.configureIntervalTimer(allowanceMillis = 2 * MINUTE_MILLIS, intervalLengthMillis = 60 * MINUTE_MILLIS)

        coVerify(exactly = 1) {
            dao.configureIntervalTimer(
                allowanceMillis = 2 * MINUTE_MILLIS,
                intervalLengthMillis = 60 * MINUTE_MILLIS,
                windowStart = 1_000L,
                usage = 4_000L,
            )
        }
    }

    @Test
    fun `lengthening the interval does not resurrect the usage of an expired window`() = runTest {
        // Window 1_000..11_000 with 4s used, already over by the time the length is changed.
        nowMillis = 25_000L
        coEvery { dao.getUserSettings() } returns config(
            intervalLengthMillis = 10_000L,
            windowStartMillis = 1_000L,
            usageMillis = 4_000L,
        )

        repository.configureIntervalTimer(allowanceMillis = 2 * MINUTE_MILLIS, intervalLengthMillis = 60 * MINUTE_MILLIS)

        // Expired window returns NOT_STARTED, so the new interval starts idle at 0L instead of
        // resurrecting the stale window or synthesizing an artificial ongoing window.
        coVerify(exactly = 1) {
            dao.configureIntervalTimer(
                allowanceMillis = 2 * MINUTE_MILLIS,
                intervalLengthMillis = 60 * MINUTE_MILLIS,
                windowStart = 0L,
                usage = 0L,
            )
        }
    }

    @Test
    fun `switching a limit changes only its own switch and none of the settings`() = runTest {
        repository.setLimitEnabled(BlockOption.DailyLimit, enabled = true)

        coVerify(exactly = 1) { dao.setDailyLimitEnabled(true) }
        coVerify(exactly = 0) { dao.setBlockAllEnabled(any()) }
        coVerify(exactly = 0) { dao.setIntervalTimerEnabled(any()) }
        coVerify(exactly = 0) { dao.setReelLimitEnabled(any()) }
        coVerify(exactly = 0) { dao.configureDailyLimit(any()) }
    }

    @Test
    fun `every switch that is on reaches the config`() = runTest {
        coEvery { dao.getUserSettings() } returns config().copy(blockAllEnabled = true, reelLimitEnabled = true)

        assertEquals(
            setOf(BlockOption.BlockAll, BlockOption.IntervalTimer, BlockOption.ReelLimit),
            repository.getConfig().enabledLimits,
        )
    }

    @Test
    fun `recording usage keeps the previous usage of the running window`() = runTest {
        coEvery { dao.getUserSettings() } returns config(windowStartMillis = 1_000L, usageMillis = 10_000L)

        val updated = repository.recordIntervalUsage(sessionStartMillis = 11_000L, sessionEndMillis = 21_000L)

        assertEquals(1_000L, updated.startMillis)
        assertEquals(20_000L, updated.usageMillis)
        coVerify { dao.updateIntervalState(windowStart = 1_000L, usage = 20_000L) }
    }

    @Test
    fun `recording a session across a boundary only counts the new window`() = runTest {
        coEvery { dao.getUserSettings() } returns config(
            intervalLengthMillis = 10_000L,
            windowStartMillis = 1_000L,
            usageMillis = 4_000L,
        )

        val updated = repository.recordIntervalUsage(sessionStartMillis = 9_000L, sessionEndMillis = 13_000L)

        assertEquals(11_000L, updated.startMillis)
        assertEquals(2_000L, updated.usageMillis)
        coVerify { dao.updateIntervalState(windowStart = 11_000L, usage = 2_000L) }
    }

    @Test
    fun `a session that started with the interval on is recorded after it is switched off`() = runTest {
        coEvery { dao.getUserSettings() } returns config(
            intervalOn = false,
            windowStartMillis = 1_000L,
            usageMillis = 10_000L,
        )

        val updated = repository.recordIntervalUsage(sessionStartMillis = 11_000L, sessionEndMillis = 21_000L)

        assertEquals(20_000L, updated.usageMillis)
        coVerify { dao.updateIntervalState(windowStart = 1_000L, usage = 20_000L) }
    }

    @Test
    fun `configuring the reel limit saves it`() = runTest {
        repository.configureReelLimit(reels = 25)

        coVerify(exactly = 1) { dao.configureReelLimit(25) }
    }

    @Test
    fun `a reel limit of zero is rejected`() = runTest {
        val failure = runCatching { repository.configureReelLimit(reels = 0) }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        coVerify(exactly = 0) { dao.configureReelLimit(any()) }
    }

    @Test
    fun `the saved reel limit reaches the blocking settings`() = runTest {
        coEvery { dao.getUserSettings() } returns config().copy(reelLimit = 25)

        assertEquals(25, repository.getConfig().settings.reelLimit)
    }

    @Test
    fun `reading the config never writes the window it rolled forward`() = runTest {
        coEvery { dao.getUserSettings() } returns config(
            intervalLengthMillis = 10_000L,
            windowStartMillis = 1_000L,
            usageMillis = 4_000L,
        )

        val saved = repository.getConfig().intervalUsage

        assertEquals(1_000L, saved.startMillis)
        assertEquals(4_000L, saved.usageMillis)
        assertEquals(0L, saved.activeIntervalAt(nowMillis = 25_000L, lengthMillis = 10_000L).startMillis)
        assertEquals(0L, saved.activeIntervalAt(nowMillis = 25_000L, lengthMillis = 10_000L).usageMillis)
        coVerify(exactly = 0) { dao.updateIntervalState(any(), any()) }
    }

    @Test
    fun `usage changes do not emit new blocking settings`() = runTest {
        every { dao.observeUserSettings() } returns flowOf(
            config(usageMillis = 0L),
            config(usageMillis = 10_000L),
            config(allowanceMillis = 2 * MINUTE_MILLIS, usageMillis = 10_000L),
        )

        // The accessibility service rebuilds its handler off exactly this projection.
        val settings = repository.observeConfig()
            .map { it.enabledLimits to it.settings }
            .distinctUntilChanged()
            .toList()

        assertEquals(2, settings.size)
    }

    private fun config(
        intervalOn: Boolean = true,
        dailyLimitMillis: Long = 5 * MINUTE_MILLIS,
        allowanceMillis: Long = MINUTE_MILLIS,
        intervalLengthMillis: Long = 30 * MINUTE_MILLIS,
        windowStartMillis: Long = 1_000L,
        usageMillis: Long = 0L,
    ) = UserSettingsEntity(
        intervalTimerEnabled = intervalOn,
        dailyLimit = dailyLimitMillis,
        intervalAllowance = allowanceMillis,
        intervalLength = intervalLengthMillis,
        intervalWindowStartAt = windowStartMillis,
        intervalUsage = usageMillis,
        timerOverlayEnabled = false,
    )

    private companion object {
        const val MINUTE_MILLIS = 60_000L
    }
}
