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

import androidx.annotation.StringRes
import com.scrolless.app.R

private val ALL_DAY = 0..23
private val DAYTIME = 5..21
private val EARLY_MORNING = 5..8
private val NIGHT = (22..23) + (0..4)

/** Something to do instead of watching the next reel, offered during [hours] of the day. */
internal enum class Interrupter(val emoji: String, @StringRes val textId: Int, private val hours: Iterable<Int> = ALL_DAY) {
    WALK("🚶", R.string.interrupter_walk),
    MOVE("🤸", R.string.interrupter_move),
    LOOK_AT_GREEN("🌿", R.string.interrupter_look_at_green),
    BREATHE("🌬️", R.string.interrupter_breathe),
    PHONE_DOWN("📵", R.string.interrupter_phone_down),
    DRINK_WATER("💧", R.string.interrupter_drink_water),
    GET_OUT_OF_BED("🛏️", R.string.interrupter_get_out_of_bed, EARLY_MORNING),
    FINISH_YOUR_SHIT("💩", R.string.interrupter_finish_your_shit, DAYTIME),
    GO_TO_SLEEP("😴", R.string.interrupter_go_to_sleep, NIGHT),
    ;

    fun isOfferedAt(hourOfDay: Int): Boolean = hourOfDay in hours
}
