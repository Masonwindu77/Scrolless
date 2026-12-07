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
package com.scrolless.app.core.blocking.handler

import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingResult

/**
 * Applies every limit that is on. Content is blocked as soon as any one of them says so, and all of
 * them hear about each finished session. Block All, when on, decides alone.
 *
 * `reelsCounted` is false in apps whose reels can't be counted, where the reel limit is ignored.
 */
class CombinedBlockHandler(private val handlers: Map<BlockOption, BlockOptionHandler>) {

    suspend fun onEnterContent(currentDailyUsage: Long, reelsCounted: Boolean): Boolean =
        deciding(reelsCounted).map { it.onEnterContent(currentDailyUsage) }.any { it }

    suspend fun shouldBlockContent(currentDailyUsage: Long, reelsCounted: Boolean): Boolean =
        deciding(reelsCounted).any { it.shouldBlockContent(currentDailyUsage) }

    suspend fun onPeriodicCheck(currentDailyUsage: Long, elapsedTime: Long, reelsCounted: Boolean): BlockingResult {
        val results = deciding(reelsCounted).map { it.onPeriodicCheck(currentDailyUsage, elapsedTime) }
        if (BlockingResult.BlockNow in results) return BlockingResult.BlockNow
        return results.filterIsInstance<BlockingResult.CheckLater>().minByOrNull { it.delayMillis } ?: BlockingResult.Continue
    }

    suspend fun onExitContent(sessionStartMillis: Long, sessionEndMillis: Long) {
        handlers.values.forEach { it.onExitContent(sessionStartMillis, sessionEndMillis) }
    }

    private fun deciding(reelsCounted: Boolean): Collection<BlockOptionHandler> {
        handlers[BlockOption.BlockAll]?.let { return listOf(it) }
        return handlers.filterKeys { reelsCounted || it != BlockOption.ReelLimit }.values
    }
}
