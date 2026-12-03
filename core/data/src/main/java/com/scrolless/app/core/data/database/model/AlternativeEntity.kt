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
package com.scrolless.app.core.data.database.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One thing to do instead of watching reels.
 *
 * A custom item has a [label]. A built-in item has no row until the user changes it: [builtin] names it and
 * [label] stays empty. [days] has one bit per day of the week, Monday first.
 */
@Entity(tableName = "alternatives")
@Immutable
data class AlternativeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val builtin: String?,
    val label: String,
    val enabled: Boolean,
    val days: Int,
)
