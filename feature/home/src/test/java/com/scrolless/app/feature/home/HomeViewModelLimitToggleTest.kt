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

import com.scrolless.app.core.blocking.time.SystemTimeProvider
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingConfig
import com.scrolless.app.core.model.ReelCountStyle
import com.scrolless.app.core.repository.BlockingConfigRepository
import com.scrolless.app.core.repository.UserSettingsStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelLimitToggleTest {

    private val userSettingsStore = mockk<UserSettingsStore>(relaxed = true) {
        every { getReelCountStyle() } returns flowOf(ReelCountStyle.SmallText)
    }
    private val blockingConfigRepository = mockk<BlockingConfigRepository>(relaxed = true)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() =
        HomeViewModel(userSettingsStore, blockingConfigRepository, mockk(relaxed = true), mockk(relaxed = true), SystemTimeProvider)

    @Test
    fun `switching the last limit off ends a pause`() {
        coEvery { blockingConfigRepository.getConfig() } returns BlockingConfig()

        viewModel().onLimitToggled(BlockOption.DailyLimit, enabled = false)

        coVerify { blockingConfigRepository.setLimitEnabled(BlockOption.DailyLimit, false) }
        coVerify { userSettingsStore.setPauseUntil(0L) }
    }

    @Test
    fun `switching one of several limits off keeps a pause`() {
        coEvery { blockingConfigRepository.getConfig() } returns BlockingConfig(enabledLimits = setOf(BlockOption.ReelLimit))

        viewModel().onLimitToggled(BlockOption.DailyLimit, enabled = false)

        coVerify(exactly = 0) { userSettingsStore.setPauseUntil(any()) }
    }
}
