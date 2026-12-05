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
package com.scrolless.app.core.blocking

import com.scrolless.app.core.blocking.handler.BlockAllBlockHandler
import com.scrolless.app.core.blocking.handler.BlockOptionHandler
import com.scrolless.app.core.blocking.handler.CombinedBlockHandler
import com.scrolless.app.core.blocking.handler.DayLimitBlockHandler
import com.scrolless.app.core.blocking.handler.IntervalTimerBlockHandler
import com.scrolless.app.core.blocking.handler.ReelLimitBlockHandler
import com.scrolless.app.core.blocking.time.TimeProvider
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingResult
import com.scrolless.app.core.model.BlockingSettings
import com.scrolless.app.core.repository.BlockingConfigRepository
import com.scrolless.app.core.repository.ReelCountStore
import com.scrolless.app.core.repository.SessionTracker
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

/**
 * Delegates viewing-session events to the handlers of the limits that are on.
 *
 * Handler changes and session events are processed one at a time.
 */
@Singleton
class BlockingManagerImpl @Inject constructor(
    private val sessionTracker: SessionTracker,
    private val blockingConfigRepository: BlockingConfigRepository,
    private val reelCountStore: ReelCountStore,
    private val timeProvider: TimeProvider,
) : BlockingManager {

    private var handler = CombinedBlockHandler(emptyMap())

    // Settings changes, timer checks, and session exits arrive from different coroutines. Finish
    // one handler operation before another starts or replaces the handler.
    private val handlerMutex = Mutex()

    override suspend fun init(limits: Set<BlockOption>, settings: BlockingSettings) = handlerMutex.withLock {
        Timber.i("Initializing blocking manager with %s", limits)
        val handlers = limits.mapNotNull { limit -> createHandler(limit, settings)?.let { limit to it } }
        handler = CombinedBlockHandler(handlers.toMap())
    }

    /**
     * Builds the handler that applies [option] during viewing sessions.
     *
     * A limit the user never configured has nothing to enforce, so it has no handler.
     */
    private fun createHandler(option: BlockOption, settings: BlockingSettings): BlockOptionHandler? = when (option) {
        BlockOption.BlockAll -> BlockAllBlockHandler(timeProvider)

        BlockOption.DailyLimit -> if (settings.dailyLimitMillis > 0L) {
            DayLimitBlockHandler(settings.dailyLimitMillis)
        } else {
            null
        }

        BlockOption.IntervalTimer -> if (settings.intervalAllowanceMillis > 0L && settings.intervalLengthMillis > 0L) {
            IntervalTimerBlockHandler(
                allowanceMillis = settings.intervalAllowanceMillis,
                intervalLengthMillis = settings.intervalLengthMillis,
                blockingConfigRepository = blockingConfigRepository,
                timeProvider = timeProvider,
            )
        } else {
            null
        }

        BlockOption.ReelLimit -> if (settings.reelLimit > 0) {
            ReelLimitBlockHandler(settings.reelLimit, reelsToday = ::reelsCountedToday)
        } else {
            null
        }
    }

    private suspend fun reelsCountedToday(): Int = reelCountStore.observeDay(timeProvider.localDateNow()).first().values.sum()

    override suspend fun onEnterBlockedContent(dailyUsageMillis: Long, reelsCounted: Boolean): Boolean = handlerMutex.withLock {
        val shouldBlock = handler.onEnterContent(dailyUsageMillis, reelsCounted)

        Timber.d("onEnterBlockedContent: daily=%d -> shouldBlock=%s", dailyUsageMillis, shouldBlock)
        shouldBlock
    }

    override suspend fun shouldBlockContent(reelsCounted: Boolean): Boolean = handlerMutex.withLock {
        handler.shouldBlockContent(sessionTracker.getDailyUsage(), reelsCounted)
    }

    override suspend fun onPeriodicCheck(elapsedTime: Long, reelsCounted: Boolean): BlockingResult = handlerMutex.withLock {
        val currentDailyUsage = sessionTracker.getDailyUsage()
        val result = handler.onPeriodicCheck(currentDailyUsage, elapsedTime, reelsCounted)

        Timber.v("onPeriodicCheck: daily=%d, elapsed=%d -> result=%s", currentDailyUsage, elapsedTime, result)
        result
    }

    override suspend fun onExitBlockedContent(sessionStartMillis: Long, sessionEndMillis: Long) = handlerMutex.withLock {
        Timber.d("onExitBlockedContent: session=%d", sessionEndMillis - sessionStartMillis)
        handler.onExitContent(sessionStartMillis, sessionEndMillis)
    }
}
