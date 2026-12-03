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

import com.scrolless.app.core.data.database.dao.AlternativeDao
import com.scrolless.app.core.data.database.model.AlternativeEntity
import com.scrolless.app.core.model.Alternative
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.DayOfWeek
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class AlternativeStoreImplTest : BaseTest() {

    private val dao = mockk<AlternativeDao>(relaxed = true)
    private val store = AlternativeStoreImpl(dao)

    @Test
    fun `days are stored one bit each, Monday first`() = runTest {
        store.save(Alternative(label = "Stretch", days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)))

        coVerify { dao.insert(AlternativeEntity(id = 0, builtin = null, label = "Stretch", enabled = true, days = 0b1000001)) }
    }

    @Test
    fun `rows come back with their days as a set`() = runTest {
        every { dao.observeAll() } returns flowOf(
            listOf(AlternativeEntity(id = 4, builtin = null, label = "Stretch", enabled = false, days = 0b0100100)),
        )

        assertEquals(
            listOf(Alternative(4, null, "Stretch", false, setOf(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY))),
            store.observeAll().first(),
        )
    }

    @Test
    fun `changing a built-in the first time adds its row`() = runTest {
        coEvery { dao.idOfBuiltin("WALK") } returns null

        store.save(Alternative(builtin = "WALK", enabled = false))

        coVerify { dao.insert(AlternativeEntity(id = 0, builtin = "WALK", label = "", enabled = false, days = 0b1111111)) }
    }

    @Test
    fun `changing a built-in again updates its row instead of adding another`() = runTest {
        coEvery { dao.idOfBuiltin("WALK") } returns 9

        store.save(Alternative(builtin = "WALK", enabled = false))

        coVerify { dao.insert(AlternativeEntity(id = 9, builtin = "WALK", label = "", enabled = false, days = 0b1111111)) }
    }

    @Test
    fun `removing deletes by id`() = runTest {
        store.remove(4)

        coVerify { dao.deleteById(4) }
    }
}
