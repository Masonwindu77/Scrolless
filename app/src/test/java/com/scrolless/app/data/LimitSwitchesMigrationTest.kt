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
package com.scrolless.app.data

import com.scrolless.app.core.data.database.model.UserSettingsEntity
import com.scrolless.app.core.data.di.DataDiModule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class LimitSwitchesMigrationTest {

    private val context = RuntimeEnvironment.getApplication()

    private val saved = UserSettingsEntity(
        dailyLimit = 90_000L,
        intervalAllowance = 60_000L,
        intervalLength = 3_600_000L,
        intervalWindowStartAt = 1_000L,
        intervalUsage = 2_000L,
        timerOverlayEnabled = false,
        timerOverlayX = 11,
        timerOverlayY = 12,
        waitingForAccessibility = true,
        hasSeenAccessibilityExplainer = true,
        pauseUntilAt = 13L,
        firstLaunchAt = 14L,
        hasSeenReviewPrompt = true,
        reviewPromptAttemptCount = 2,
        reviewPromptLastAttemptAt = 15L,
        pauseDurationMillis = 16L,
        includeStories = true,
        allowVideosSentByDm = true,
        hasSeenBackgroundSetup = true,
        finishCurrentReel = false,
        reelLimit = 40,
    )

    private fun upgradedFrom17(activeOption: String): UserSettingsEntity = runBlocking {
        context.deleteDatabase("data.db")
        DataDiModule.provideDatabase(context).apply {
            openHelper.writableDatabase.replaceUserSettingsWithVersion(17, activeOption)
            openHelper.writableDatabase.version = 17
            close()
        }

        val upgraded = DataDiModule.provideDatabase(context)
        val settings = upgraded.userSettingsDao().getUserSettings()
        upgraded.close()
        settings
    }

    @Test
    fun `each old mode becomes its own switch and every other setting is kept`() {
        assertEquals(saved.copy(blockAllEnabled = true), upgradedFrom17("BlockAll"))
        assertEquals(saved.copy(dailyLimitEnabled = true), upgradedFrom17("DailyLimit"))
        assertEquals(saved.copy(intervalTimerEnabled = true), upgradedFrom17("IntervalTimer"))
        assertEquals(saved.copy(reelLimitEnabled = true), upgradedFrom17("ReelLimit"))
        assertEquals(saved, upgradedFrom17("NothingSelected"))
    }
}
