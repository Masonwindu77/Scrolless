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
import com.scrolless.app.interrupt.Interrupter.DRINK_WATER
import com.scrolless.app.interrupt.Interrupter.GO_TO_SLEEP
import com.scrolless.app.interrupt.Interrupter.WALK
import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelItemsTest {

    private val noon = 12
    private val builtIns = { hour: Int -> Interrupter.entries.filter { it.isOfferedAt(hour) }.map(WheelItem::BuiltIn) }

    private fun builtIn(interrupter: Interrupter, enabled: Boolean = true, days: Set<DayOfWeek> = DayOfWeek.entries.toSet()) =
        Alternative(builtin = interrupter.name, enabled = enabled, days = days)

    private fun custom(label: String, enabled: Boolean = true, days: Set<DayOfWeek> = DayOfWeek.entries.toSet()) =
        Alternative(id = 1, label = label, enabled = enabled, days = days)

    private fun labels(items: List<WheelItem>) = items.filterIsInstance<WheelItem.Custom>().map { it.label }

    @Test
    fun `with no changes the wheel is the built-in list for the hour`() {
        assertEquals(builtIns(noon), offeredItems(noon, MONDAY, emptyList()))
        assertEquals(builtIns(23), offeredItems(23, MONDAY, emptyList()))
    }

    @Test
    fun `a built-in turned off is left out`() {
        val items = offeredItems(noon, MONDAY, listOf(builtIn(WALK, enabled = false)))

        assertFalse(WheelItem.BuiltIn(WALK) in items)
        assertEquals(builtIns(noon) - WheelItem.BuiltIn(WALK), items)
    }

    @Test
    fun `a built-in is left out on the days it is not set for`() {
        val weekdays = DayOfWeek.entries.toSet() - SATURDAY
        val alternatives = listOf(builtIn(WALK, days = weekdays))

        assertTrue(WheelItem.BuiltIn(WALK) in offeredItems(noon, MONDAY, alternatives))
        assertFalse(WheelItem.BuiltIn(WALK) in offeredItems(noon, SATURDAY, alternatives))
    }

    @Test
    fun `the time rules still apply to a built-in that is on every day`() {
        val alternatives = listOf(builtIn(GO_TO_SLEEP))

        assertFalse(WheelItem.BuiltIn(GO_TO_SLEEP) in offeredItems(noon, MONDAY, alternatives))
        assertTrue(WheelItem.BuiltIn(GO_TO_SLEEP) in offeredItems(23, MONDAY, alternatives))
    }

    @Test
    fun `a custom item joins the wheel on its days`() {
        val alternatives = listOf(custom("Stretch", days = setOf(MONDAY)))

        assertEquals(listOf("Stretch"), labels(offeredItems(noon, MONDAY, alternatives)))
        assertEquals(emptyList<String>(), labels(offeredItems(noon, SATURDAY, alternatives)))
    }

    @Test
    fun `a custom item turned off is left out`() {
        assertEquals(emptyList<String>(), labels(offeredItems(noon, MONDAY, listOf(custom("Stretch", enabled = false)))))
    }

    @Test
    fun `a custom item is offered at any hour`() {
        val alternatives = listOf(custom("Stretch"))

        assertTrue("Stretch" in labels(offeredItems(3, MONDAY, alternatives)))
    }

    @Test
    fun `with every built-in off the wheel is just the custom items`() {
        val own = listOf(custom("Stretch"), custom("Tidy up"), custom("Call a friend"))
        val alternatives = Interrupter.entries.map { builtIn(it, enabled = false) } + own

        assertEquals(listOf("Stretch", "Tidy up", "Call a friend"), labels(offeredItems(noon, MONDAY, alternatives)))
        assertEquals(3, offeredItems(noon, MONDAY, alternatives).size)
    }

    @Test
    fun `with too little left the wheel is topped up with built-ins rather than going short`() {
        val alternatives = Interrupter.entries.map { builtIn(it, enabled = false) } + custom("Stretch")

        val items = offeredItems(noon, MONDAY, alternatives)

        assertEquals(MIN_ON_WHEEL, items.size)
        assertEquals(listOf("Stretch"), labels(items))
        assertTrue(items.filterIsInstance<WheelItem.BuiltIn>().all { it in builtIns(noon) })
    }

    @Test
    fun `with nothing left the wheel is built-ins rather than going empty`() {
        val alternatives = Interrupter.entries.map { builtIn(it, enabled = false) } + custom("Stretch", enabled = false)

        val items = offeredItems(noon, MONDAY, alternatives)

        assertEquals(MIN_ON_WHEEL, items.size)
        assertTrue(items.all { it in builtIns(noon) })
    }

    @Test
    fun `the wheel never has more than the most`() {
        val alternatives = List(MAX_ON_WHEEL) { custom("Item $it") }

        assertEquals(MAX_ON_WHEEL, offeredItems(noon, MONDAY, alternatives).size)
    }

    private fun sleepShare(hour: Int): Double {
        val items = offeredItems(hour, MONDAY, emptyList())
        val weights = sliceWeights(items, hour)
        return weights[items.indexOf(WheelItem.BuiltIn(GO_TO_SLEEP))] / weights.sum()
    }

    @Test
    fun `every slice is the same size when there is no sleep slice`() {
        val items = offeredItems(noon, MONDAY, emptyList())

        assertEquals(List(items.size) { 1.0 }, sliceWeights(items, noon))
    }

    @Test
    fun `the sleep slice starts the night the same size as the rest`() {
        assertEquals(1.0 / offeredItems(22, MONDAY, emptyList()).size, sleepShare(22), 1e-9)
    }

    @Test
    fun `the sleep slice is half the wheel by the last hour of the night`() {
        assertEquals(0.5, sleepShare(4), 1e-9)
    }

    @Test
    fun `the sleep slice grows every hour from 10 pm to 5 am`() {
        val shares = listOf(22, 23, 0, 1, 2, 3, 4).map(::sleepShare)

        assertEquals(shares.sorted(), shares)
        assertEquals(shares.size, shares.toSet().size)
    }

    @Test
    fun `the other slices stay equal to each other while the sleep slice grows`() {
        val items = offeredItems(2, MONDAY, emptyList())
        val others = sliceWeights(items, 2).filterIndexed { index, _ -> items[index] != WheelItem.BuiltIn(GO_TO_SLEEP) }

        assertEquals(List(others.size) { 1.0 }, others)
    }

    @Test
    fun `a wheel of only the sleep slice stays whole`() {
        assertEquals(listOf(1.0), sliceWeights(listOf(WheelItem.BuiltIn(GO_TO_SLEEP)), 3))
    }
}
