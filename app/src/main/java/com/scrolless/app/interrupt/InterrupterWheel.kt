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

import kotlin.random.Random

/** One screen's wheel: a first spin and two more, never landing on the same item twice. */
internal class InterrupterWheel(
    val items: List<WheelItem>,
    private val random: Random = Random.Default,
    private val weights: List<Double> = items.map { 1.0 },
) {

    /** How many degrees each slice of [items] takes up, in the same order. */
    val sweeps: List<Float> = weights.map { (it / weights.sum() * FULL_CIRCLE).toFloat() }

    private val unseen = items.indices.toMutableList()

    var landed: WheelItem? = null
        private set

    var respinsLeft = RESPINS
        private set

    /** A short list can run out of new items before it runs out of re-spins. */
    val canSpin: Boolean get() = unseen.isNotEmpty() && (landed == null || respinsLeft > 0)

    val canSwapToilet: Boolean get() = landed == TOILET && unseen.isNotEmpty()

    fun spin(): WheelItem {
        val previous = landed
        if (previous != null) {
            if (!canSpin) return previous
            respinsLeft--
        }
        return land()
    }

    /** Swaps out the toilet one without using up a re-spin. */
    fun notShitting(): WheelItem? = if (canSwapToilet) land() else landed

    /** How far round the wheel, in degrees, the middle of [item]'s slice is from the top. */
    fun centerOf(item: WheelItem): Float {
        val index = items.indexOf(item)
        return sweeps.take(index).sum() + sweeps[index] / 2
    }

    /** A bigger slice is more likely to be landed on. */
    private fun land(): WheelItem {
        var roll = random.nextDouble() * unseen.sumOf { weights[it] }
        val next = unseen.firstOrNull {
            roll -= weights[it]
            roll < 0
        } ?: unseen.last()
        unseen.remove(next)
        return items[next].also { landed = it }
    }

    private companion object {
        const val RESPINS = 2
        const val FULL_CIRCLE = 360.0
        val TOILET = WheelItem.BuiltIn(Interrupter.FINISH_YOUR_SHIT)
    }
}
