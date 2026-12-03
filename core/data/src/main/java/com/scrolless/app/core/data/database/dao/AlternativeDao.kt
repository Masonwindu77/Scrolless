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
package com.scrolless.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.scrolless.app.core.data.database.model.AlternativeEntity
import kotlinx.coroutines.flow.Flow

/**
 * [androidx.room.Room] DAO for [AlternativeEntity] related operations.
 */
@Dao
abstract class AlternativeDao : BaseDao<AlternativeEntity> {

    @Query("SELECT * FROM alternatives ORDER BY id ASC")
    abstract fun observeAll(): Flow<List<AlternativeEntity>>

    @Query("SELECT * FROM alternatives ORDER BY id ASC")
    abstract suspend fun getAll(): List<AlternativeEntity>

    @Query("SELECT id FROM alternatives WHERE builtin = :builtin")
    abstract suspend fun idOfBuiltin(builtin: String): Long?

    @Query("DELETE FROM alternatives WHERE id = :id")
    abstract suspend fun deleteById(id: Long)
}
