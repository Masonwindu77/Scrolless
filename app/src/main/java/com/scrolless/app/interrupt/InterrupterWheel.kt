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
internal class InterrupterWheel(val items: List<WheelItem>, private val random: Random = Random.Default) {

    private val unseen = items.toMutableList()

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

    private fun land(): WheelItem {
        val next = unseen.random(random)
        unseen.remove(next)
        landed = next
        return next
    }

    private companion object {
        const val RESPINS = 2
        val TOILET = WheelItem.BuiltIn(Interrupter.FINISH_YOUR_SHIT)
    }
}
