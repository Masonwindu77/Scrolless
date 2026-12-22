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

import com.scrolless.app.core.blocking.time.TimeProvider
import com.scrolless.app.core.model.BlockableApp
import com.scrolless.app.core.model.ReelCountStyle
import com.scrolless.app.core.repository.BlockingConfigRepository
import com.scrolless.app.core.repository.ReelCountStore
import com.scrolless.app.core.repository.SessionSegmentStore
import com.scrolless.app.core.repository.UserSettingsStore
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelNewDayTest {

    private val monday = LocalDate.of(2026, 6, 15)
    private val tuesday = monday.plusDays(1)
    private val sunday = monday.minusDays(1)

    private val timeProvider = MutableTimeProvider(monday)

    private val userSettingsStore = mockk<UserSettingsStore> {
        every { getFirstLaunchAt() } returns flowOf(0L)
        every { getFirstLaunchDate() } returns flowOf(monday.minusDays(7))
        every { getHasSeenReviewPrompt() } returns flowOf(true)
        every { getReviewPromptAttemptCount() } returns flowOf(0)
        every { getReviewPromptLastAttemptAt() } returns flowOf(0L)
        every { getHasSeenAccessibilityExplainer() } returns flowOf(true)
        every { getHasSeenBackgroundSetup() } returns flowOf(true)
        every { getPauseUntil() } returns flowOf(0L)
        every { getReelCountStyle() } returns flowOf(ReelCountStyle.SmallText)
        every { getPauseDuration() } returns flowOf(0L)
    }
    private val blockingConfigRepository = mockk<BlockingConfigRepository> {
        every { observeConfig() } returns flowOf(mockk(relaxed = true))
    }
    private val sessionSegmentStore = mockk<SessionSegmentStore> {
        every { observeTotalDuration(any()) } returns flowOf(0L)
        every { getListSessionSegments(any(), any()) } returns flowOf(emptyList())
        every { getDailyUsageTotals(any(), any()) } returns flowOf(emptyList())
    }
    private val reelCountStore = mockk<ReelCountStore> {
        every { observeDay(any()) } returns flowOf(emptyMap())
        every { observeDay(monday) } returns flowOf(mapOf(BlockableApp.REELS to 12))
        every { observeRange(any(), any()) } returns flowOf(emptyList())
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `resuming on a new day moves from the old today to the new one`() = runBlocking {
        val viewModel = createViewModel()
        awaitState(viewModel) { it.todayReelCount == 12 && it.usageAnalytics.dayReelCount == 12 }

        timeProvider.date = tuesday
        viewModel.onScreenResumed()

        val state = awaitState(viewModel) { it.usageAnalytics.today == tuesday && it.usageAnalytics.selectedDate == tuesday }
        assertEquals(0, state.todayReelCount)
        assertEquals(0, state.usageAnalytics.dayReelCount)
    }

    @Test
    fun `resuming on a new day keeps an earlier day the user picked`() = runBlocking {
        val viewModel = createViewModel()
        viewModel.onUsageAnalyticsDateSelected(sunday)
        awaitState(viewModel) { it.usageAnalytics.selectedDate == sunday }

        timeProvider.date = tuesday
        viewModel.onScreenResumed()

        val state = awaitState(viewModel) { it.usageAnalytics.today == tuesday }
        assertEquals(sunday, state.usageAnalytics.selectedDate)
    }

    private fun createViewModel() =
        HomeViewModel(userSettingsStore, blockingConfigRepository, sessionSegmentStore, reelCountStore, timeProvider)

    private suspend fun awaitState(viewModel: HomeViewModel, predicate: (HomeUiState) -> Boolean): HomeUiState =
        withTimeout(5_000) { viewModel.uiState.first(predicate) }

    private class MutableTimeProvider(var date: LocalDate) : TimeProvider {
        override fun currentTimeInMillis(): Long = 0L
        override fun localDateNow(): LocalDate = date
        override fun localDateTimeNow(): LocalDateTime = date.atTime(23, 0)
    }
}
