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
package com.scrolless.app.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.designsystem.theme.progressbar_red_use
import com.scrolless.app.designsystem.util.formatTime
import com.scrolless.app.designsystem.util.toIntervalLabel
import com.scrolless.app.feature.home.HomeUiState
import com.scrolless.app.feature.home.R

/** The limits that are on but not on the ring, one short line each. */
@Composable
fun OtherLimitLines(uiState: HomeUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        uiState.limits.others.forEach { limit ->
            val text = when (limit) {
                BlockOption.DailyLimit -> stringResource(
                    R.string.limit_line_daily,
                    uiState.currentUsage.formatTime(),
                    uiState.settings.dailyLimitMillis.formatTime(),
                )

                BlockOption.IntervalTimer -> intervalLine(uiState)

                BlockOption.ReelLimit -> stringResource(R.string.limit_line_reels, uiState.todayReelCount, uiState.settings.reelLimit)

                BlockOption.BlockAll -> return@forEach
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (limit in uiState.limits.reached) progressbar_red_use else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun intervalLine(uiState: HomeUiState): String {
    val remaining = rememberIntervalRemainingTime(
        isRunning = uiState.intervalUsage.isStarted,
        startMillis = uiState.intervalUsage.startMillis,
        lengthMillis = uiState.settings.intervalLengthMillis,
    )
    val line = stringResource(
        R.string.limit_line_interval,
        uiState.intervalUsage.usageMillis.formatTime(),
        uiState.settings.intervalAllowanceMillis.formatTime(),
        uiState.settings.intervalLengthMillis.toIntervalLabel(),
    )
    if (!uiState.intervalUsage.isStarted) return line
    return line + " · " + stringResource(R.string.interval_timer_next_reset_in, remaining.formatTime())
}
