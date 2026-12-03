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
 * Holds a kick-out until the next swipe. When time runs out mid-reel the user finishes it: the block
 * happens when they leave that reel, in either direction. If no swipe is recognised within
 * [MAX_WAIT_MILLIS], the wait is over so the limit still applies.
 */
internal class KickOutGate {

    private var armedApp: BlockableApp? = null
    private var armedAtMillis = 0L

    val isArmed: Boolean get() = armedApp != null

    /**
     * Call when time runs out while viewing. Returns false if this viewing can't wait and must be
     * blocked now.
     */
    fun arm(app: BlockableApp, isStories: Boolean, enabled: Boolean, nowMillis: Long): Boolean {
        if (!enabled || isStories || app !in APPS_WITH_SWIPE_SIGNAL) return false
        armedApp = app
        armedAtMillis = nowMillis
        return true
    }

    fun hasWaitedTooLong(nowMillis: Long): Boolean = isArmed && nowMillis - armedAtMillis >= MAX_WAIT_MILLIS

    /** Returns true if this swipe away from the current reel should be blocked. */
    fun onSwipe(app: BlockableApp): Boolean {
        if (armedApp != app) return false
        clear()
        return true
    }

    fun clear() {
        armedApp = null
    }

    internal companion object {
        const val MAX_WAIT_MILLIS = 60_000L

        private val APPS_WITH_SWIPE_SIGNAL =
            setOf(BlockableApp.REELS, BlockableApp.FACEBOOK, BlockableApp.TIKTOK, BlockableApp.SHORTS, BlockableApp.SNAPCHAT)
    }
}
