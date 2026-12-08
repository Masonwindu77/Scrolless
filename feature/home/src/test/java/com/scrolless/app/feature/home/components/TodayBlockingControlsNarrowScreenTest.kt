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

import android.graphics.Bitmap
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingSettings
import com.scrolless.app.designsystem.theme.ScrollessTheme
import com.scrolless.app.feature.home.HomeUiState
import com.scrolless.app.feature.home.R
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class TodayBlockingControlsNarrowScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun `labels and edit tabs fit a 360dp screen`() = assertFits("360")

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun `labels and edit tabs fit a 360dp screen with large text`() = assertFits("360-large-text")

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun `labels and edit tabs fit a 320dp screen`() = assertFits("320")

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 1.3f)
    fun `labels and edit tabs fit a 320dp screen with large text`() = assertFits("320-large-text")

    @Test
    @Config(qualifiers = "w411dp-h640dp-xhdpi")
    fun `labels and edit tabs fit a 411dp screen`() = assertFits("411")

    private fun assertFits(name: String) {
        compose.setContent {
            ScrollessTheme(darkTheme = true) {
                Surface {
                    TodayBlockingControls(
                        uiState = HomeUiState(
                            enabledLimits = setOf(BlockOption.DailyLimit, BlockOption.IntervalTimer, BlockOption.ReelLimit),
                            settings = BlockingSettings(dailyLimitMillis = 3_600_000L, reelLimit = 100),
                        ),
                        isBlockingActive = false,
                        isPauseActive = false,
                        pauseRemainingMillis = 0L,
                        onLimitToggled = { _, _ -> },
                        onConfigureDailyLimit = {},
                        onIntervalTimerClick = {},
                        onIntervalTimerEdit = {},
                        onPauseToggle = {},
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
        compose.waitForIdle()
        System.getenv("SCREENSHOT_DIR")?.let { directory ->
            File(directory, "home-buttons-$name.png").outputStream().use {
                compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }

        val context = RuntimeEnvironment.getApplication()
        val labels = listOf(R.string.block_all, R.string.daily_limit, R.string.time_interval, R.string.reel_limit)
        labels.map(context::getString).forEach { label ->
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(label, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            assertFalse("$label is cut off", (0 until layout.lineCount).any(layout::isLineEllipsized) || layout.hasVisualOverflow)
        }

        val tabs = listOf(
            R.string.daily_limit_configure_time_content_description,
            R.string.interval_timer_card_edit,
            R.string.reel_limit_configure_content_description,
        ).map { compose.onNodeWithContentDescription(context.getString(it)).fetchSemanticsNode().boundsInRoot }
        val minimumWidth = 38 * context.resources.displayMetrics.density
        tabs.forEach { assertTrue("Edit tab is ${it.width}px wide", it.width >= minimumWidth) }
        tabs.zipWithNext().forEach { (left, right) -> assertTrue("Edit tabs overlap", left.right <= right.left) }
    }
}
