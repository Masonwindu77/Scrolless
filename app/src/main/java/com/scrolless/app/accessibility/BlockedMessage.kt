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

import android.content.Context
import com.scrolless.app.R
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingConfig
import com.scrolless.app.core.model.reachedLimits
import com.scrolless.app.designsystem.util.formatMinutes
import com.scrolless.app.feature.settings.R as SettingsR

/**
 * What to tell the user after blocking them, naming the limit that keeps them blocked longest. [config]
 * is null when the settings couldn't be read. The viewing that was just blocked must not be saved yet.
 */
internal fun blockedMessage(
    context: Context,
    config: BlockingConfig?,
    dailyUsageMillis: Long,
    reelsToday: Int,
    reelsCounted: Boolean,
    isStories: Boolean,
    viewingStartedAtMillis: Long,
    nowMillis: Long,
): String {
    val reached = config?.reachedLimits(dailyUsageMillis, reelsToday, reelsCounted, viewingStartedAtMillis, nowMillis)
    val reason = when (reached?.firstOrNull()) {
        BlockOption.DailyLimit -> context.getString(R.string.blocked_message_daily_limit)

        BlockOption.ReelLimit -> context.getString(R.string.blocked_message_reel_limit)

        BlockOption.IntervalTimer -> {
            val length = config.settings.intervalLengthMillis
            val remaining = config.intervalUsage
                .plusSession(viewingStartedAtMillis, nowMillis, length)
                .remainingMillisAt(nowMillis, length)
            val minutesRoundedUp = ((remaining + 59_999L) / 60_000L).toInt()
            context.getString(R.string.blocked_message_interval, minutesRoundedUp.formatMinutes())
        }

        BlockOption.BlockAll, null -> context.getString(R.string.blocked_message_default)
    }
    if (!isStories) return reason
    val settingName = context.getString(SettingsR.string.settings_include_stories_title)
    return "$reason ${context.getString(R.string.blocked_message_stories_hint, settingName)}"
}
