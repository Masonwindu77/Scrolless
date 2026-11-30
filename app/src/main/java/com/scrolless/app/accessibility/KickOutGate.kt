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

import com.scrolless.app.core.model.BlockableApp

/**
 * Holds a kick-out until the next reel. When time runs out mid-reel the user finishes it: the block
 * happens at the next new reel, or at a deadline if no swipe is reported.
 */
internal class KickOutGate {

    private var armedApp: BlockableApp? = null
    private var deadlineMillis = 0L

    val isArmed: Boolean get() = armedApp != null

    /**
     * Call when time runs out while viewing. Returns false if this viewing can't wait and must be
     * blocked now.
     */
    fun arm(app: BlockableApp, isStories: Boolean, enabled: Boolean, nowMillis: Long): Boolean {
        if (!enabled || isStories || app !in APPS_WITH_SWIPE_SIGNAL) return false
        if (!isArmed) {
            armedApp = app
            deadlineMillis = nowMillis + MAX_WAIT_MILLIS
        }
        return true
    }

    /** Returns true if this new reel should be blocked. */
    fun onNewReel(app: BlockableApp): Boolean {
        if (armedApp != app) return false
        clear()
        return true
    }

    fun isExpired(nowMillis: Long): Boolean = isArmed && nowMillis >= deadlineMillis

    fun clear() {
        armedApp = null
    }

    private companion object {
        const val MAX_WAIT_MILLIS = 90_000L

        /** The apps [ReelBoundaryDetector] can count. */
        val APPS_WITH_SWIPE_SIGNAL = setOf(BlockableApp.REELS, BlockableApp.FACEBOOK)
    }
}
