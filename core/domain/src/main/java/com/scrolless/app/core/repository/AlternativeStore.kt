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
package com.scrolless.app.core.repository

import com.scrolless.app.core.model.Alternative
import kotlinx.coroutines.flow.Flow

/** Stores the user's own list of things to do instead of watching reels, and their changes to the built-in ones. */
interface AlternativeStore {
    fun observeAll(): Flow<List<Alternative>>

    suspend fun getAll(): List<Alternative>

    /** Adds a custom item, or changes an existing one. A built-in is matched by its name, so it never gets a second row. */
    suspend fun save(alternative: Alternative)

    suspend fun remove(id: Long)
}
