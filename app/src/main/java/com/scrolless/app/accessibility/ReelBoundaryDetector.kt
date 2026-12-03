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

/** The parts of a scroll event that reel counting reads. Holds no on-screen text. */
internal data class ScrollSignal(
    val packageName: String?,
    val className: String?,
    val viewId: String?,
    /** Height of the scrolling view as a fraction of the screen height. */
    val sourceHeightFraction: Float,
    val fromIndex: Int,
)

/**
 * Decides when the user lands on a new reel. A new reel is a pager position (`fromIndex`) not seen
 * during this visit, so swiping back and forward again adds nothing. Ads count as reels. Scroll
 * distance and timing between swipes are ignored.
 *
 * Only apps with a usable position are counted:
 * - Instagram: the `clips_viewer_view_pager` view. It also reports the position of the opening reel,
 *   sometimes just before the visit starts, so that report is held briefly.
 * - Facebook: its reels list has no usable view ID, so a nearly full screen `RecyclerView` is accepted
 *   during a visit. Its opening reel has no position, so it is counted when the visit starts, and
 *   positions below the first one reported are treated as seen.
 *
 * A visit that ends and starts again within [RESUME_WINDOW_MILLIS] carries on: opening comments can
 * end the viewing session. State therefore outlives any single [ContentSession].
 */
internal class ReelBoundaryDetector {

    private class Visit {
        var active = false
        var endedAtMillis: Long? = null
        val seen = mutableSetOf<Int>()
        var firstPosition: Int? = null
        var current: Int? = null
        var heldPosition: Int? = null
        var heldAtMillis = 0L
    }

    private val visits = mapOf(BlockableApp.REELS to Visit(), BlockableApp.FACEBOOK to Visit())

    /** Call when the user is allowed to view [app]'s reels. Returns true if a reel should be counted now. */
    fun onVisitStarted(app: BlockableApp, nowMillis: Long): Boolean {
        val visit = visits[app] ?: return false
        if (visit.active) return false
        val resumed = visit.endedAtMillis?.let { nowMillis - it <= RESUME_WINDOW_MILLIS } == true
        if (!resumed) {
            visit.seen.clear()
            visit.firstPosition = null
        }
        // Instagram's current position may be the opening report held from just before this start.
        if (app == BlockableApp.FACEBOOK) visit.current = null
        visit.active = true

        val held = visit.heldPosition?.takeIf { nowMillis - visit.heldAtMillis <= HOLD_MILLIS }
        visit.heldPosition = null
        return if (app == BlockableApp.FACEBOOK) !resumed else held != null && visit.seen.add(held)
    }

    /** Returns the app that just showed a new reel, or null if this scroll doesn't add one. */
    fun onScroll(signal: ScrollSignal, nowMillis: Long): BlockableApp? {
        val app = pagerApp(signal) ?: return null
        val visit = visits.getValue(app)
        val position = signal.fromIndex
        if (!visit.active) {
            if (app == BlockableApp.REELS) {
                visit.heldPosition = position
                visit.heldAtMillis = nowMillis
            }
            return null
        }
        if (app == BlockableApp.FACEBOOK) {
            val firstPosition = visit.firstPosition ?: position.also { visit.firstPosition = it }
            if (position < firstPosition) return null
        }
        return app.takeIf { visit.seen.add(position) }
    }

    /**
     * Returns the app whose current reel this scroll moved away from, in either direction. Unlike
     * [onScroll], reels already seen count too.
     */
    fun reelLeftBy(signal: ScrollSignal): BlockableApp? {
        val app = pagerApp(signal) ?: return null
        val visit = visits.getValue(app)
        val previous = visit.current
        visit.current = signal.fromIndex
        // Facebook reports no position for its opening reel, so its first report is already a swipe.
        val moved = if (previous == null) app == BlockableApp.FACEBOOK else previous != signal.fromIndex
        return app.takeIf { visit.active && moved }
    }

    fun countsReels(app: BlockableApp): Boolean = app in visits

    /** False when [app]'s window is too short for its pager to pass the height filter. */
    fun canSeeSwipes(app: BlockableApp, windowHeightFraction: Float): Boolean =
        app != BlockableApp.FACEBOOK || windowHeightFraction >= FACEBOOK_MIN_HEIGHT_FRACTION

    fun onVisitEnded(app: BlockableApp, nowMillis: Long) {
        val visit = visits[app]?.takeIf { it.active } ?: return
        visit.active = false
        visit.endedAtMillis = nowMillis
    }

    /** Call when [app]'s reels are blocked on entry, so nothing seen on the way in is counted later. */
    fun onVisitBlocked(app: BlockableApp) {
        visits[app]?.heldPosition = null
    }

    /** The counted app whose reel pager sent [signal], or null for any other source. */
    private fun pagerApp(signal: ScrollSignal): BlockableApp? = when {
        signal.fromIndex < 0 -> null

        signal.packageName == INSTAGRAM_PACKAGE && signal.viewId == INSTAGRAM_PAGER_ID -> BlockableApp.REELS

        signal.packageName == FACEBOOK_PACKAGE &&
            signal.className == FACEBOOK_PAGER_CLASS &&
            signal.viewId == FACEBOOK_PAGER_ID &&
            signal.sourceHeightFraction >= FACEBOOK_MIN_HEIGHT_FRACTION -> BlockableApp.FACEBOOK

        else -> null
    }

    private companion object {
        const val RESUME_WINDOW_MILLIS = 60_000L
        const val HOLD_MILLIS = 2_000L

        const val INSTAGRAM_PACKAGE = "com.instagram.android"
        const val INSTAGRAM_PAGER_ID = "com.instagram.android:id/clips_viewer_view_pager"

        const val FACEBOOK_PACKAGE = "com.facebook.katana"
        const val FACEBOOK_PAGER_CLASS = "androidx.recyclerview.widget.RecyclerView"
        const val FACEBOOK_PAGER_ID = "com.facebook.katana:id/(name removed)"
        const val FACEBOOK_MIN_HEIGHT_FRACTION = 0.75f
    }
}
