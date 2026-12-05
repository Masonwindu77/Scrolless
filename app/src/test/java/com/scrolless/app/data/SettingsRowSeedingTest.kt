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

import com.scrolless.app.core.data.database.model.toBlockingConfig
import com.scrolless.app.core.data.di.DataDiModule
import com.scrolless.app.core.model.BlockOption
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class SettingsRowSeedingTest {

    private val context = RuntimeEnvironment.getApplication()

    private fun openDatabase() = DataDiModule.provideDatabase(context)

    @Test
    fun `a new database has the settings row`() = runBlocking {
        val database = openDatabase()

        val settings = database.userSettingsDao().getUserSettings()
        database.close()

        assertEquals(emptySet<BlockOption>(), settings.toBlockingConfig().enabledLimits)
    }

    @Test
    fun `a database wiped by installing an older version gets the settings row back`() = runBlocking {
        openDatabase().apply {
            openHelper.writableDatabase.version = 999
            close()
        }

        val reopened = openDatabase()
        val settings = reopened.userSettingsDao().getUserSettings()
        reopened.close()

        assertEquals(emptySet<BlockOption>(), settings.toBlockingConfig().enabledLimits)
    }

    @Test
    fun `a database already left without the settings row gets it back`() = runBlocking {
        openDatabase().apply {
            openHelper.writableDatabase.execSQL("DELETE FROM user_settings")
            close()
        }

        val reopened = openDatabase()
        val settings = reopened.userSettingsDao().getUserSettings()
        reopened.close()

        assertEquals(emptySet<BlockOption>(), settings.toBlockingConfig().enabledLimits)
    }

    @Test
    fun `reopening keeps the saved settings`() = runBlocking {
        openDatabase().apply {
            userSettingsDao().configureDailyLimit(90_000L)
            close()
        }

        val reopened = openDatabase()
        val settings = reopened.userSettingsDao().getUserSettings()
        reopened.close()

        assertEquals(setOf(BlockOption.DailyLimit), settings.toBlockingConfig().enabledLimits)
        assertEquals(90_000L, settings.dailyLimit)
    }
}
