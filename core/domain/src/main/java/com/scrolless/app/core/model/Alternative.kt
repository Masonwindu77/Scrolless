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
package com.scrolless.app.core.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek

/**
 * One thing to do instead of watching reels, and the [days] it is offered on.
 *
 * A custom item has a [label]. A built-in item is named by [builtin] and keeps its label in the app. It only
 * has a row once the user changes it, so a built-in with no row is on every day.
 */
@Immutable
data class Alternative(
    val id: Long = 0,
    val builtin: String? = null,
    val label: String = "",
    val enabled: Boolean = true,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
)
