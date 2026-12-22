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

import androidx.room.Room
import com.scrolless.app.core.data.database.ScrollessDatabase
import com.scrolless.app.core.model.BlockableApp
import com.scrolless.app.core.model.ReelCountStyle
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class ReelLimitMigrationTest {

    private val context = RuntimeEnvironment.getApplication()

    private fun openDatabase() = Room.databaseBuilder(context, ScrollessDatabase::class.java, "reel-limit-migration.db")
        .addMigrations(
            ScrollessDatabase.MIGRATION_16_17,
            ScrollessDatabase.MIGRATION_17_18,
            ScrollessDatabase.MIGRATION_18_19,
        )
        .allowMainThreadQueries()
        .build()

    @Test
    fun `upgrading from 16 keeps the settings and the reel counts and starts with no reel limit and a small text count`() = runBlocking {
        val date = LocalDate.of(2026, 1, 2)
        openDatabase().apply {
            val db = openHelper.writableDatabase
            db.execSQL("INSERT INTO reel_counts (date, app, count) VALUES ('2026-01-02', 'REELS', 7)")
            db.replaceUserSettingsWithVersion(16, activeOption = "DailyLimit")
            db.version = 16
            close()
        }

        val upgraded = openDatabase()
        val settings = upgraded.userSettingsDao().getUserSettings()
        val counts = upgraded.reelCountDao().observeRange(date, date).first()
        upgraded.userSettingsDao().configureReelLimit(30)
        val afterConfigure = upgraded.userSettingsDao().getUserSettings()
        upgraded.userSettingsDao().setReelCountStyle(ReelCountStyle.Off)
        val chosenStyle = upgraded.userSettingsDao().getReelCountStyle().first()
        upgraded.close()

        assertEquals(true, settings.dailyLimitEnabled)
        assertEquals(90_000L, settings.dailyLimit)
        assertEquals(0, settings.reelLimit)
        assertEquals(ReelCountStyle.SmallText, settings.reelCountStyle)
        assertEquals(ReelCountStyle.Off, chosenStyle)
        assertEquals(listOf(BlockableApp.REELS to 7), counts.map { it.app to it.count })
        assertEquals(true, afterConfigure.reelLimitEnabled)
        assertEquals(30, afterConfigure.reelLimit)
    }
}
