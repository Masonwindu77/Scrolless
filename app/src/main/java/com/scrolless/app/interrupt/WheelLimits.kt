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
package com.scrolless.app.interrupt

import com.scrolless.app.core.model.Alternative
import java.time.DayOfWeek

/** Enough for a first spin and two more without landing on the same item. */
internal const val MIN_ON_WHEEL = 3

/** The most items that can be switched on at once. Any more and the slices get too small to read. */
internal const val MAX_ON_WHEEL = 12

/** The most items in the list, on or off, built-ins included. */
internal const val MAX_IN_LIST = 20

/** Too short to mean anything. */
internal const val MIN_LABEL_LENGTH = 3

/** Long enough for a sentence, short enough to fit a row and the wheel's result line. */
internal const val MAX_LABEL_LENGTH = 40

/** What a text box should keep of what was typed or pasted. */
internal fun limitedLabel(typed: String): String = typed.take(MAX_LABEL_LENGTH)

/** The label to add for what was typed, or null if it is too short. */
internal fun newLabelOrNull(typed: String): String? = limitedLabel(typed.trim()).takeIf { it.length >= MIN_LABEL_LENGTH }

internal enum class WheelLimit { TOO_FEW, TOO_MANY, LIST_FULL }

/** The fewest items the wheel has at any hour of any day with this list. */
internal fun wheelSizes(alternatives: List<Alternative>): IntRange {
    val sizes = DayOfWeek.entries.flatMap { day -> (0..23).map { hour -> wantedItems(hour, day, alternatives).size } }
    return sizes.min()..sizes.max()
}

/** How many items are switched on: every built-in the user hasn't turned off, and each of their own that is on. */
internal fun onCount(alternatives: List<Alternative>): Int {
    val changes = alternatives.filter { it.builtin != null }.associateBy { it.builtin }
    val builtIns = Interrupter.entries.count { changes[it.name]?.enabled ?: true }
    return builtIns + alternatives.count { it.builtin == null && it.enabled }
}

/** How many items are in the list, on or off: all the built-ins and each of the user's own. */
internal fun listSize(alternatives: List<Alternative>): Int = Interrupter.entries.size + alternatives.count { it.builtin == null }

/**
 * Why changing the list from [before] to [after] is refused, or null if it is fine. A list that already broke a limit may
 * be improved, just not made worse.
 */
internal fun wheelLimitRefusal(before: List<Alternative>, after: List<Alternative>): WheelLimit? {
    val fewest = wheelSizes(after).first
    return when {
        fewest < MIN_ON_WHEEL && fewest < wheelSizes(before).first -> WheelLimit.TOO_FEW
        onCount(after) > MAX_ON_WHEEL && onCount(after) > onCount(before) -> WheelLimit.TOO_MANY
        listSize(after) > MAX_IN_LIST && listSize(after) > listSize(before) -> WheelLimit.LIST_FULL
        else -> null
    }
}

/** The list with [change] applied: it replaces the same built-in or the same custom item, and a new item is added. */
internal fun List<Alternative>.with(change: Alternative): List<Alternative> {
    val isSame = { other: Alternative ->
        if (change.builtin != null) other.builtin == change.builtin else other.builtin == null && other.id == change.id
    }
    val isNew = (change.builtin == null && change.id == 0L) || none(isSame)
    return if (isNew) this + change else map { if (isSame(it)) change else it }
}
