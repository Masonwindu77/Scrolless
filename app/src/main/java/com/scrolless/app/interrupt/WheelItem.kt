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

private const val CUSTOM_EMOJI = "⭐"

/** One slice of the wheel: a built-in [Interrupter] or something the user wrote. */
internal sealed class WheelItem(val emoji: String) {
    data class BuiltIn(val interrupter: Interrupter) : WheelItem(interrupter.emoji)

    /** Not a data class, so two items with the same words are still two slices. */
    class Custom(val label: String) : WheelItem(CUSTOM_EMOJI)
}

/**
 * What goes on the wheel at [hourOfDay] on [day]: what the user wants there (see [wantedItems]), topped up with built-ins
 * to [MIN_ON_WHEEL] if they left too little, and cut to [MAX_ON_WHEEL]. The settings screen already refuses lists that break
 * those limits, so this only matters for a list saved before the limits.
 */
internal fun offeredItems(hourOfDay: Int, day: DayOfWeek, alternatives: List<Alternative>): List<WheelItem> {
    val wanted = wantedItems(hourOfDay, day, alternatives)
    val spare = offeredBuiltIns(hourOfDay) - wanted.toSet()
    return (wanted + spare.take((MIN_ON_WHEEL - wanted.size).coerceAtLeast(0))).take(MAX_ON_WHEEL)
}

/** The built-ins whose time rule fits and that the user hasn't turned off for [day], then the user's own items for [day]. */
internal fun wantedItems(hourOfDay: Int, day: DayOfWeek, alternatives: List<Alternative>): List<WheelItem> {
    val changes = alternatives.filter { it.builtin != null }.associateBy { it.builtin }
    val today = offeredBuiltIns(hourOfDay).filter { item -> changes[item.interrupter.name]?.isOn(day) ?: true }
    val own = alternatives.filter { it.builtin == null && it.isOn(day) }.map { WheelItem.Custom(limitedLabel(it.label)) }
    return today + own
}

private fun offeredBuiltIns(hourOfDay: Int) = Interrupter.entries.filter { it.isOfferedAt(hourOfDay) }.map(WheelItem::BuiltIn)

/**
 * How wide each of [items]'s slices is, in the same order, and so how likely it is to be landed on. Every slice is the same size
 * except "Go to sleep", which starts the night as big as the rest and grows each hour to half the wheel in the last hour before 5 am.
 */
internal fun sliceWeights(items: List<WheelItem>, hourOfDay: Int): List<Double> {
    val sleep = WheelItem.BuiltIn(Interrupter.GO_TO_SLEEP)
    val hoursIntoNight = (hourOfDay + 2) % 24
    if (sleep !in items || items.size == 1 || hoursIntoNight > LAST_HOUR_OF_NIGHT) return items.map { 1.0 }
    val equalShare = 1.0 / items.size
    val share = equalShare + (HALF - equalShare) * hoursIntoNight / LAST_HOUR_OF_NIGHT
    return items.map { if (it == sleep) share * (items.size - 1) / (1 - share) else 1.0 }
}

private const val HALF = 0.5
private const val LAST_HOUR_OF_NIGHT = 6

private fun Alternative.isOn(day: DayOfWeek) = enabled && day in days
