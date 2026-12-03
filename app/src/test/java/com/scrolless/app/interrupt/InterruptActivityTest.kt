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

import android.content.Intent
import com.scrolless.app.interrupt.Interrupter.WALK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class InterruptActivityTest {

    private fun open() = Robolectric.buildActivity(
        InterruptActivity::class.java,
        InterruptActivity.intent(RuntimeEnvironment.getApplication(), "Reels are blocked."),
    ).setup()

    @Test
    fun `back goes to the home screen, not back to the reels`() {
        val activity = open().get()

        activity.onBackPressedDispatcher.onBackPressed()

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, started.action)
        assertTrue(started.hasCategory(Intent.CATEGORY_HOME))
        assertTrue(activity.isFinishing)
    }

    @Test
    fun `a wheel left behind closes, so the next block gets a fresh one`() {
        val controller = open()

        controller.pause().stop()

        assertTrue(controller.get().isFinishing)
    }

    @Test
    fun `the items the service picked travel with the intent, in order`() {
        val items = listOf(WheelItem.BuiltIn(WALK), WheelItem.Custom("Stretch"), WheelItem.Custom("Stretch"))

        val read = InterruptActivity.items(InterruptActivity.intent(RuntimeEnvironment.getApplication(), "Blocked", items))

        val names = read.map { (it as? WheelItem.BuiltIn)?.interrupter?.name ?: (it as WheelItem.Custom).label }
        assertEquals(listOf("WALK", "Stretch", "Stretch"), names)
        assertTrue(read[1] !== read[2])
    }

    @Test
    fun `with no items given the wheel is the built-in list`() {
        val intent = InterruptActivity.intent(RuntimeEnvironment.getApplication(), "Blocked")

        val wheel = InterruptViewModel().wheelOf(InterruptActivity.items(intent))

        assertTrue(wheel.items.isNotEmpty())
        assertTrue(wheel.items.all { it is WheelItem.BuiltIn })
    }

    @Test
    fun `the wheel stays the same while the screen is open`() {
        val viewModel = InterruptViewModel()

        assertTrue(viewModel.wheelOf(listOf(WheelItem.Custom("Stretch"))) === viewModel.wheelOf(emptyList()))
    }
}
