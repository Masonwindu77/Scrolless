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
package com.scrolless.app.feature.home

import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingConfig
import com.scrolless.app.core.model.reachedLimits

/**
 * How the limits that are on stand today.
 *
 * @property ring The limit the progress ring shows: Block All, else the reached limit that blocks
 * longest, else the one with the highest share used.
 * @property ringProgress Percent of the ring's limit used.
 * @property others The other configured limits that are on, listed under the ring.
 * @property reached The limits that block right now, longest first.
 * @property timeProgress Highest percent used among the time limits, or null when none is on.
 */
data class LimitStatus(
    val ring: BlockOption? = null,
    val ringProgress: Int = 0,
    val others: List<BlockOption> = emptyList(),
    val reached: List<BlockOption> = emptyList(),
    val timeProgress: Int? = null,
)

internal fun limitStatus(config: BlockingConfig, dailyUsageMillis: Long, reelsToday: Int, nowMillis: Long): LimitStatus {
    val settings = config.settings
    val used = BlockOption.entries.filter { it in config.enabledLimits }.mapNotNull { limit ->
        val (usage, allowed) = when (limit) {
            BlockOption.DailyLimit -> dailyUsageMillis to settings.dailyLimitMillis

            BlockOption.IntervalTimer ->
                config.intervalUsage.activeIntervalAt(nowMillis, settings.intervalLengthMillis).usageMillis to
                    settings.intervalAllowanceMillis

            BlockOption.ReelLimit -> reelsToday.toLong() to settings.reelLimit.toLong()

            BlockOption.BlockAll -> return@mapNotNull null
        }
        if (allowed <= 0L) null else limit to usage.toDouble() / allowed
    }.toMap()
    val reached = config.reachedLimits(
        dailyUsageMillis = dailyUsageMillis,
        reelsToday = reelsToday,
        reelsCounted = true,
        viewingStartedAtMillis = nowMillis,
        nowMillis = nowMillis,
    )
    val ring = BlockOption.BlockAll.takeIf { it in config.enabledLimits }
        ?: reached.firstOrNull()
        ?: used.maxByOrNull { it.value }?.key
    return LimitStatus(
        ring = ring,
        ringProgress = used[ring]?.let(::percent) ?: 0,
        others = used.keys.filter { it != ring },
        reached = reached,
        timeProgress = listOfNotNull(used[BlockOption.DailyLimit], used[BlockOption.IntervalTimer]).maxOrNull()?.let(::percent),
    )
}

/** Keeps non-zero progress visible even when it is less than one percent. */
private fun percent(share: Double): Int = when {
    share <= 0.0 -> 0
    share >= 1.0 -> 100
    else -> (share * 100).toInt().coerceIn(1, 99)
}
