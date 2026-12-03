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

import com.scrolless.app.interrupt.Interrupter.DRINK_WATER
import com.scrolless.app.interrupt.Interrupter.FINISH_YOUR_SHIT
import com.scrolless.app.interrupt.Interrupter.GET_OUT_OF_BED
import com.scrolless.app.interrupt.Interrupter.GO_TO_SLEEP
import java.time.DayOfWeek.MONDAY
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterrupterWheelTest {

    private val noon = 12

    private fun wheel(hourOfDay: Int = noon, seed: Int = 1) = InterrupterWheel(offeredItems(hourOfDay, MONDAY, emptyList()), Random(seed))

    private fun hoursOffering(interrupter: Interrupter) = (0..23).filter { WheelItem.BuiltIn(interrupter) in wheel(it).items }

    private fun wheelLandedOn(interrupter: Interrupter) =
        (0..1000).asSequence().map { wheel(seed = it) }.first { it.spin() == WheelItem.BuiltIn(interrupter) }

    @Test
    fun `go to sleep is offered from 10 pm to 5 am`() {
        assertEquals(listOf(0, 1, 2, 3, 4, 22, 23), hoursOffering(GO_TO_SLEEP))
    }

    @Test
    fun `get out of bed is offered from 5 am to 9 am`() {
        assertEquals((5..8).toList(), hoursOffering(GET_OUT_OF_BED))
    }

    @Test
    fun `the toilet one is offered only in the daytime`() {
        assertEquals((5..21).toList(), hoursOffering(FINISH_YOUR_SHIT))
    }

    @Test
    fun `the others are offered all day`() {
        assertEquals((0..23).toList(), hoursOffering(DRINK_WATER))
    }

    @Test
    fun `a spin lands on an item on the wheel`() {
        val wheel = wheel()

        val landed = wheel.spin()

        assertTrue(landed in wheel.items)
        assertEquals(landed, wheel.landed)
    }

    @Test
    fun `two re-spins and no more`() {
        val wheel = wheel()
        wheel.spin()

        wheel.spin()
        assertTrue(wheel.canSpin)
        wheel.spin()

        assertFalse(wheel.canSpin)
        val last = wheel.landed
        assertEquals(last, wheel.spin())
    }

    @Test
    fun `a screen never lands on the same item twice`() {
        repeat(200) { seed ->
            val wheel = wheel(seed = seed)
            val landed = List(3) { wheel.spin() }

            assertEquals(landed.toSet().size, 3)
        }
    }

    @Test
    fun `not shitting spins again for free`() {
        val wheel = wheelLandedOn(FINISH_YOUR_SHIT)

        val next = wheel.notShitting()

        assertTrue(next != WheelItem.BuiltIn(FINISH_YOUR_SHIT))
        assertEquals(2, wheel.respinsLeft)
    }

    @Test
    fun `not shitting still works with no re-spins left`() {
        val wheel = (0..1000).asSequence().map { wheel(seed = it) }
            .first { wheel -> List(3) { wheel.spin() }.last() == WheelItem.BuiltIn(FINISH_YOUR_SHIT) }

        assertTrue(wheel.notShitting() != WheelItem.BuiltIn(FINISH_YOUR_SHIT))
    }

    @Test
    fun `not shitting does nothing for another item`() {
        val wheel = wheelLandedOn(DRINK_WATER)

        assertEquals(WheelItem.BuiltIn(DRINK_WATER), wheel.notShitting())
    }

    @Test
    fun `a short wheel runs out of new items instead of repeating or crashing`() {
        val wheel = InterrupterWheel(listOf(WheelItem.Custom("Stretch"), WheelItem.Custom("Tidy up")), Random(1))

        wheel.spin()
        wheel.spin()

        assertFalse(wheel.canSpin)
    }

    @Test
    fun `not shitting does nothing when there is nothing else to land on`() {
        val toilet = WheelItem.BuiltIn(FINISH_YOUR_SHIT)
        val wheel = InterrupterWheel(listOf(toilet), Random(1))
        wheel.spin()

        assertEquals(toilet, wheel.notShitting())
        assertFalse(wheel.canSwapToilet)
    }

    @Test
    fun `slices are as wide as their weight and fill the circle`() {
        val items = listOf(WheelItem.Custom("A"), WheelItem.Custom("B"), WheelItem.Custom("C"))
        val wheel = InterrupterWheel(items, Random(1), weights = listOf(1.0, 2.0, 1.0))

        assertEquals(listOf(90f, 180f, 90f), wheel.sweeps)
        assertEquals(listOf(45f, 180f, 315f), items.map { wheel.centerOf(it) })
    }

    @Test
    fun `the chance of landing follows the slice size`() {
        val small = WheelItem.Custom("small")
        val big = WheelItem.Custom("big")

        val bigLandings = (0 until 4000).count { seed ->
            InterrupterWheel(listOf(small, big), Random(seed), weights = listOf(1.0, 3.0)).spin() === big
        }

        assertEquals(0.75, bigLandings / 4000.0, 0.03)
    }

    @Test
    fun `a bigger slice still never lands twice on a screen`() {
        repeat(200) { seed ->
            val items = List(4) { WheelItem.Custom("item $it") }
            val wheel = InterrupterWheel(items, Random(seed), weights = listOf(1.0, 1.0, 1.0, 5.0))

            assertEquals(3, List(3) { wheel.spin() }.toSet().size)
        }
    }
}
