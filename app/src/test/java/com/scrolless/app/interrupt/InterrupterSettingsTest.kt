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
import com.scrolless.app.interrupt.Interrupter.BREATHE
import com.scrolless.app.interrupt.Interrupter.WALK
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

class InterrupterSettingsTest {

    @Test
    fun `a built-in nobody changed is on, every day`() {
        val shown = builtInAlternative(WALK, emptyList())

        assertEquals(Alternative(builtin = "WALK"), shown)
        assertEquals(true, shown.enabled)
        assertEquals(DayOfWeek.entries.toSet(), shown.days)
    }

    @Test
    fun `a built-in shows the change the user saved, not another item's`() {
        val saved = Alternative(id = 3, builtin = "WALK", enabled = false)
        val other = Alternative(id = 4, builtin = "BREATHE", enabled = true, days = setOf(DayOfWeek.FRIDAY))

        assertEquals(saved, builtInAlternative(WALK, listOf(other, saved)))
        assertEquals(other, builtInAlternative(BREATHE, listOf(other, saved)))
    }

    @Test
    fun `a custom item is not mistaken for a built-in`() {
        assertEquals(Alternative(builtin = "WALK"), builtInAlternative(WALK, listOf(Alternative(id = 1, label = "Stretch"))))
    }

    @Test
    fun `turning a day off and on again`() {
        val item = Alternative(label = "Stretch")

        val withoutMonday = item.withDay(DayOfWeek.MONDAY, on = false)
        assertEquals(DayOfWeek.entries.toSet() - DayOfWeek.MONDAY, withoutMonday.days)

        assertEquals(item, withoutMonday.withDay(DayOfWeek.MONDAY, on = true))
    }
}
