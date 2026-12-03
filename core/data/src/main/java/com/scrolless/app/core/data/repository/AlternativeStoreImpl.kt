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
import com.scrolless.app.core.repository.AlternativeStore
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AlternativeStoreImpl @Inject constructor(private val alternativeDao: AlternativeDao) : AlternativeStore {

    override fun observeAll(): Flow<List<Alternative>> = alternativeDao.observeAll().map { rows -> rows.map { it.toAlternative() } }

    override suspend fun getAll(): List<Alternative> = alternativeDao.getAll().map { it.toAlternative() }

    override suspend fun save(alternative: Alternative) {
        val id = alternative.builtin?.let { alternativeDao.idOfBuiltin(it) } ?: alternative.id
        alternativeDao.insert(
            AlternativeEntity(
                id = id,
                builtin = alternative.builtin,
                label = alternative.label,
                enabled = alternative.enabled,
                days = alternative.days.fold(0) { bits, day -> bits or (1 shl day.ordinal) },
            ),
        )
    }

    override suspend fun remove(id: Long) {
        alternativeDao.deleteById(id)
    }

    private fun AlternativeEntity.toAlternative() = Alternative(
        id = id,
        builtin = builtin,
        label = label,
        enabled = enabled,
        days = DayOfWeek.entries.filter { days and (1 shl it.ordinal) != 0 }.toSet(),
    )
}
