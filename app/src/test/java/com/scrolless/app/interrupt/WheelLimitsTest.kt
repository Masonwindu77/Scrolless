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
import com.scrolless.app.interrupt.Interrupter.MOVE
import com.scrolless.app.interrupt.Interrupter.WALK
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WheelLimitsTest {

    private fun off(vararg kept: Interrupter) = Interrupter.entries.filter {
        it !in kept
    }.map { Alternative(builtin = it.name, enabled = false) }

    private fun custom(label: String, days: Set<DayOfWeek> = DayOfWeek.entries.toSet()) =
        Alternative(id = label.hashCode().toLong(), label = label, days = days)

    private fun customs(count: Int) = List(count) { custom("Item $it") }

    @Test
    fun `the limits are 3 and 12`() {
        assertEquals(3, MIN_ON_WHEEL)
        assertEquals(12, MAX_ON_WHEEL)
    }

    @Test
    fun `the built-in list alone has between 7 and 8 items depending on the hour`() {
        assertEquals(7..8, wheelSizes(emptyList()))
    }

    @Test
    fun `the smallest wheel is found on any day, not just today`() {
        val weekdaysOnly = DayOfWeek.entries.toSet() - DayOfWeek.SUNDAY - DayOfWeek.SATURDAY
        val alternatives = off(WALK, MOVE) + custom("Stretch", weekdaysOnly)

        assertEquals(2, wheelSizes(alternatives).first)
        assertEquals(3, wheelSizes(alternatives).last)
    }

    @Test
    fun `leaving exactly 3 on is allowed`() {
        val three = off(WALK, MOVE) + custom("Stretch")

        assertNull(wheelLimitRefusal(emptyList(), three))
    }

    @Test
    fun `leaving fewer than 3 on is refused`() {
        val two = off(WALK, MOVE)

        assertEquals(WheelLimit.TOO_FEW, wheelLimitRefusal(emptyList(), two))
    }

    @Test
    fun `taking a day away that leaves a day with fewer than 3 is refused`() {
        val before = off(WALK, MOVE) + custom("Stretch")
        val after = off(WALK, MOVE) + custom("Stretch", DayOfWeek.entries.toSet() - DayOfWeek.FRIDAY)

        assertEquals(WheelLimit.TOO_FEW, wheelLimitRefusal(before, after))
    }

    @Test
    fun `removing your own item that leaves fewer than 3 is refused`() {
        val before = off(WALK, MOVE) + custom("Stretch")

        assertEquals(WheelLimit.TOO_FEW, wheelLimitRefusal(before, before.filter { it.builtin != null }))
    }

    private fun unused(count: Int) = List(count) { custom("Off $it").copy(enabled = false) }

    @Test
    fun `the limit on switches is 12 and on the list is 20`() {
        assertEquals(12, MAX_ON_WHEEL)
        assertEquals(20, MAX_IN_LIST)
    }

    @Test
    fun `a built-in nobody changed counts as on, and one turned off or an item turned off does not`() {
        assertEquals(Interrupter.entries.size, onCount(emptyList()))
        assertEquals(2, onCount(off(WALK, MOVE)))
        assertEquals(Interrupter.entries.size, onCount(unused(3)))
        assertEquals(Interrupter.entries.size + 1, onCount(listOf(custom("Stretch"))))
    }

    @Test
    fun `the list is the built-ins and your own items, on or off`() {
        assertEquals(Interrupter.entries.size, listSize(emptyList()))
        assertEquals(Interrupter.entries.size + 3, listSize(unused(3)))
    }

    @Test
    fun `turning on up to 12 is allowed`() {
        assertNull(wheelLimitRefusal(customs(2), customs(3)))
    }

    @Test
    fun `turning on a 13th is refused`() {
        assertEquals(WheelLimit.TOO_MANY, wheelLimitRefusal(customs(3), customs(4)))
    }

    @Test
    fun `an item that is on but not shown today still counts as on`() {
        val onlyMonday = List(4) { custom("Only $it", setOf(DayOfWeek.MONDAY)) }

        assertEquals(WheelLimit.TOO_MANY, wheelLimitRefusal(emptyList(), onlyMonday))
    }

    @Test
    fun `adding up to 20 in the list is allowed even with them all off`() {
        assertNull(wheelLimitRefusal(unused(10), unused(MAX_IN_LIST - Interrupter.entries.size)))
    }

    @Test
    fun `adding a 21st to the list is refused`() {
        val full = unused(MAX_IN_LIST - Interrupter.entries.size)

        assertEquals(WheelLimit.LIST_FULL, wheelLimitRefusal(full, full + custom("One more")))
    }

    @Test
    fun `a list that was already too long can be cut down but not added to`() {
        val tooLong = unused(MAX_IN_LIST)

        assertNull(wheelLimitRefusal(tooLong, unused(MAX_IN_LIST - 1)))
        assertEquals(WheelLimit.LIST_FULL, wheelLimitRefusal(tooLong, unused(MAX_IN_LIST + 1)))
    }

    @Test
    fun `a list that was already too short can be made better but not worse`() {
        val tooShort = off(WALK, MOVE)

        assertNull(wheelLimitRefusal(tooShort, tooShort + custom("Stretch")))
        assertNull(wheelLimitRefusal(tooShort, tooShort))
        assertEquals(WheelLimit.TOO_FEW, wheelLimitRefusal(tooShort, off(WALK)))
    }

    @Test
    fun `a list that was already too long can be made better but not worse`() {
        val tooLong = customs(6)

        assertNull(wheelLimitRefusal(tooLong, customs(5)))
        assertEquals(WheelLimit.TOO_MANY, wheelLimitRefusal(tooLong, customs(7)))
    }

    @Test
    fun `a change replaces its built-in or its own item, and a new one is added`() {
        val walk = Alternative(builtin = "WALK", enabled = false)
        val stretch = custom("Stretch")

        assertEquals(listOf(walk), listOf(Alternative(builtin = "WALK")).with(walk))
        assertEquals(listOf(stretch.copy(enabled = false)), listOf(stretch).with(stretch.copy(enabled = false)))
        assertEquals(listOf(stretch, Alternative(label = "New")), listOf(stretch).with(Alternative(label = "New")))
    }

    @Test
    fun `the label limits are 3 and 40`() {
        assertEquals(3, MIN_LABEL_LENGTH)
        assertEquals(40, MAX_LABEL_LENGTH)
    }

    @Test
    fun `typing stops taking text at the longest label`() {
        assertEquals(MAX_LABEL_LENGTH, limitedLabel("x".repeat(5000)).length)
        assertEquals("short", limitedLabel("short"))
    }

    @Test
    fun `a label is added trimmed, and only if it is long enough`() {
        assertEquals("abc", newLabelOrNull("  abc "))
        assertNull(newLabelOrNull("ab"))
        assertNull(newLabelOrNull("   "))
    }

    @Test
    fun `a label of exactly the longest length is fine`() {
        assertEquals("x".repeat(MAX_LABEL_LENGTH), newLabelOrNull("x".repeat(MAX_LABEL_LENGTH)))
    }

    @Test
    fun `a saved label that is too long is cut on the wheel`() {
        val items = offeredItems(12, DayOfWeek.MONDAY, listOf(custom("y".repeat(3000))))

        assertEquals("y".repeat(MAX_LABEL_LENGTH), items.filterIsInstance<WheelItem.Custom>().single().label)
    }
}
