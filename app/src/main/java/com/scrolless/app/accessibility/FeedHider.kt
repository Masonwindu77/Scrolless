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

import com.scrolless.app.core.model.ResolvedBlockableApp
import com.scrolless.app.ui.overlay.ContentCover
import com.scrolless.app.ui.overlay.FeedScrollMotion
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

internal interface FeedCoverScreen {
    fun show(cover: ContentCover): Boolean

    fun hide()

    fun onScroll(deltaY: Int, eventTime: Long)

    fun stopScroll()
}

internal class FeedHider(
    private val scope: CoroutineScope,
    private val screen: FeedCoverScreen,
    private val checkTimeUp: suspend (ResolvedBlockableApp) -> Boolean,
    private val scanFor: (ResolvedBlockableApp, ContentCover?) -> (() -> ContentCover?),
    private val onTimeUpChanged: () -> Unit = {},
    worker: CoroutineDispatcher = Dispatchers.Default,
) {
    private val scans = FeedContentScanQueue(scope, ::apply, worker)
    private var app: ResolvedBlockableApp? = null
    private var checking: Job? = null
    private var settling: Job? = null
    private var shown: ContentCover? = null

    var isTimeUp: Boolean = false
        private set

    fun watch(next: ResolvedBlockableApp?) {
        if (next == app) return
        checking?.cancel()
        app = next
        update(timeUp = false)
        if (next == null) return
        checking = scope.launch {
            while (true) {
                val timeUp = checkTimeUp(next)
                ensureActive()
                update(timeUp)
                delay(CHECK_MILLIS)
            }
        }
    }

    fun onContentChanged() {
        val watched = app ?: return
        if (isTimeUp) scans.submit(scanFor(watched, shown))
    }

    fun onScroll(deltaY: Int, eventTime: Long) {
        if (!isTimeUp) return
        screen.onScroll(deltaY, eventTime)
        settling?.cancel()
        settling = scope.launch {
            delay(FeedScrollMotion.IDLE_MILLIS)
            screen.stopScroll()
            onContentChanged()
        }
        onContentChanged()
    }

    private fun update(timeUp: Boolean) {
        val changed = timeUp != isTimeUp
        isTimeUp = timeUp
        if (timeUp) {
            onContentChanged()
        } else {
            scans.invalidate()
            settling?.cancel()
            apply(null)
        }
        if (changed) onTimeUpChanged()
    }

    private fun apply(cover: ContentCover?) {
        if (cover != null && screen.show(cover)) {
            shown = cover
        } else if (shown != null) {
            shown = null
            screen.hide()
        }
    }

    private companion object {
        const val CHECK_MILLIS = 1_000L
    }
}
