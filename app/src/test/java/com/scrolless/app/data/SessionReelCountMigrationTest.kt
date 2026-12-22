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
class SessionReelCountMigrationTest {

    private val context = RuntimeEnvironment.getApplication()

    private fun openDatabase() = Room.databaseBuilder(context, ScrollessDatabase::class.java, "migration.db")
        .addMigrations(
            ScrollessDatabase.MIGRATION_14_15,
            ScrollessDatabase.MIGRATION_15_16,
            ScrollessDatabase.MIGRATION_16_17,
            ScrollessDatabase.MIGRATION_17_18,
            ScrollessDatabase.MIGRATION_18_19,
        )
        .allowMainThreadQueries()
        .build()

    @Test
    fun `upgrading from 14 keeps timeline entries with no reel count`() = runBlocking {
        openDatabase().apply {
            val db = openHelper.writableDatabase
            db.execSQL("DROP TABLE session_segments")
            db.replaceUserSettingsWithVersion(14)
            ScrollessDatabase.MIGRATION_4_5.migrate(db)
            db.execSQL("INSERT INTO session_segments (app, durationMillis, startDateTime) VALUES ('REELS', 5000, '2026-01-02T10:00:00')")
            db.version = 14
            close()
        }

        val upgraded = openDatabase()
        val date = LocalDate.of(2026, 1, 2)
        val entry = upgraded.sessionSegmentDao().getSessionSegments(date, date.plusDays(1)).first().single()
        upgraded.close()

        assertEquals(BlockableApp.REELS, entry.app)
        assertEquals(5000L, entry.durationMillis)
        assertEquals(0, entry.reelCount)
    }
}
