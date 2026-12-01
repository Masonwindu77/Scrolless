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

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import timber.log.Timber

/** One scroll event, reduced to the numbers the reel swipe probe needs. Holds no on-screen text. */
internal data class ReelProbeSample(
    val eventTimeMillis: Long,
    val packageName: String?,
    val className: String?,
    val viewId: String?,
    val sourceHeight: Int?,
    val fromIndex: Int,
    val toIndex: Int,
    val itemCount: Int,
    val scrollY: Int,
    val maxScrollY: Int,
    /** Null below API 28, where AccessibilityEvent has no scroll delta. */
    val scrollDeltaY: Int?,
    val session: String,
) {
    fun toLogLine(): String = listOf(
        "t=$eventTimeMillis",
        "pkg=${packageName ?: "-"}",
        "cls=${className ?: "-"}",
        "id=${viewId ?: "-"}",
        "h=${sourceHeight ?: "-"}",
        "from=$fromIndex",
        "to=$toIndex",
        "count=$itemCount",
        "y=$scrollY",
        "maxY=$maxScrollY",
        "dy=${scrollDeltaY ?: "na"}",
        "session=$session",
    ).joinToString(" ")
}

/**
 * Phase 0 debug probe (specs/reel-counter/phase-0-plan.md): logs scroll events so we can find
 * which field changes exactly once per reel swipe. Called only in debug builds.
 */
internal object ReelProbeLogger {
    fun sessionLabel(session: ContentSession?): String = when {
        session == null -> "none"
        session.isCovered -> "covered:${session.app.app.name}"
        else -> "viewing:${session.app.app.name}"
    }

    fun sampleOf(event: AccessibilityEvent, session: ContentSession?): ReelProbeSample {
        val source = event.source
        return ReelProbeSample(
            eventTimeMillis = event.eventTime,
            packageName = event.packageName?.toString(),
            className = event.className?.toString(),
            viewId = source?.viewIdResourceName,
            sourceHeight = source?.let { node -> Rect().also { node.getBoundsInScreen(it) }.height() },
            fromIndex = event.fromIndex,
            toIndex = event.toIndex,
            itemCount = event.itemCount,
            scrollY = event.scrollY,
            maxScrollY = event.maxScrollY,
            scrollDeltaY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) event.scrollDeltaY else null,
            session = sessionLabel(session),
        )
    }

    private const val TAG = "ReelProbe"

    fun log(event: AccessibilityEvent, session: ContentSession?) {
        Timber.tag(TAG).d(sampleOf(event, session).toLogLine())
    }
}
