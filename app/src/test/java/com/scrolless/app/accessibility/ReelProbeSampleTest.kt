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
package com.scrolless.app.accessibility

import org.junit.Assert.assertEquals
import org.junit.Test

class ReelProbeSampleTest {
    private val sample = ReelProbeSample(
        eventTimeMillis = 1_234L,
        packageName = "com.instagram.android",
        className = "androidx.viewpager.widget.ViewPager",
        viewId = "com.instagram.android:id/clips_viewer_view_pager",
        sourceHeight = 2_000,
        fromIndex = 3,
        toIndex = 3,
        itemCount = 12,
        scrollY = 0,
        maxScrollY = 0,
        scrollDeltaY = 1_800,
        session = "viewing:REELS",
    )

    @Test
    fun `formats every field as key=value in a fixed order`() {
        assertEquals(
            "t=1234 pkg=com.instagram.android cls=androidx.viewpager.widget.ViewPager " +
                "id=com.instagram.android:id/clips_viewer_view_pager h=2000 from=3 to=3 count=12 " +
                "y=0 maxY=0 dy=1800 session=viewing:REELS",
            sample.toLogLine(),
        )
    }

    @Test
    fun `missing values print as a dash and missing delta prints as na`() {
        val line = sample.copy(packageName = null, className = null, viewId = null, sourceHeight = null, scrollDeltaY = null)
            .toLogLine()

        assertEquals(
            "t=1234 pkg=- cls=- id=- h=- from=3 to=3 count=12 y=0 maxY=0 dy=na session=viewing:REELS",
            line,
        )
    }
}
