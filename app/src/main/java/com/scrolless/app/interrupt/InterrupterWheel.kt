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
internal class InterrupterWheel(hourOfDay: Int, private val random: Random = Random.Default) {

    val items: List<Interrupter> = Interrupter.entries.filter { it.isOfferedAt(hourOfDay) }

    private val unseen = items.toMutableList()

    var landed: Interrupter? = null
        private set

    var respinsLeft = RESPINS
        private set

    val canSpin: Boolean get() = landed == null || respinsLeft > 0

    fun spin(): Interrupter {
        val previous = landed
        if (previous != null) {
            if (respinsLeft == 0) return previous
            respinsLeft--
        }
        return land()
    }

    /** Swaps out the toilet one without using up a re-spin. */
    fun notShitting(): Interrupter? = if (landed == Interrupter.FINISH_YOUR_SHIT) land() else landed

    private fun land(): Interrupter {
        val next = unseen.random(random)
        unseen.remove(next)
        landed = next
        return next
    }

    private companion object {
        const val RESPINS = 2
    }
}
