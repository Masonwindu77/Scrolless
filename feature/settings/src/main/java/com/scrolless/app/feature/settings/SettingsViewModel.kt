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
package com.scrolless.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrolless.app.core.model.ReelCountStyle
import com.scrolless.app.core.repository.UserSettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(private val userSettingsStore: UserSettingsStore) : ViewModel() {

    private val viewingSettings = combine(
        userSettingsStore.getPauseDuration(),
        userSettingsStore.getAllowVideosSentByDm(),
        userSettingsStore.getTimerOverlayEnabled(),
        userSettingsStore.getIncludeStories(),
        userSettingsStore.getFinishCurrentReel(),
    ) { pauseDurationMillis, allowVideosSentByDm, timerOverlayEnabled, includeStories, finishCurrentReel ->
        SettingsUiState(
            pauseDurationMinutes = (pauseDurationMillis / 60_000L).toInt().coerceIn(1, 60),
            allowVideosSentByDm = allowVideosSentByDm,
            timerOverlayEnabled = timerOverlayEnabled,
            includeStories = includeStories,
            finishCurrentReel = finishCurrentReel,
        )
    }

    val uiState: StateFlow<SettingsUiState> = viewingSettings
        .combine(userSettingsStore.getReelCountStyle()) { settings, reelCountStyle -> settings.copy(reelCountStyle = reelCountStyle) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun onIncludeStoriesChange(enabled: Boolean) {
        viewModelScope.launch {
            userSettingsStore.setIncludeStories(enabled)
        }
    }

    fun onPauseDurationChange(minutes: Int) {
        viewModelScope.launch {
            userSettingsStore.setPauseDuration(minutes * 60_000L)
        }
    }

    fun onAllowVideosSentByDmChange(checked: Boolean) {
        viewModelScope.launch {
            userSettingsStore.setAllowVideosSentByDm(checked)
        }
    }

    fun onTimerOverlayEnabledChange(checked: Boolean) {
        viewModelScope.launch {
            userSettingsStore.setTimerOverlayToggle(checked)
        }
    }

    fun onReelCountStyleChange(style: ReelCountStyle) {
        viewModelScope.launch {
            userSettingsStore.setReelCountStyle(style)
        }
    }

    fun onFinishCurrentReelChange(enabled: Boolean) {
        viewModelScope.launch {
            userSettingsStore.setFinishCurrentReel(enabled)
        }
    }
}

data class SettingsUiState(
    val includeStories: Boolean = false,
    val pauseDurationMinutes: Int = 5,
    val allowVideosSentByDm: Boolean = false,
    val timerOverlayEnabled: Boolean = true,
    val finishCurrentReel: Boolean = true,
    val reelCountStyle: ReelCountStyle = ReelCountStyle.SmallText,
)
