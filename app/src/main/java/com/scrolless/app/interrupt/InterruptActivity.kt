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
package com.scrolless.app.interrupt

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import com.scrolless.app.designsystem.theme.ScrollessTheme
import java.time.LocalDateTime

/** Keeps one wheel, with its used spins, while the screen is open. */
internal class InterruptViewModel : ViewModel() {
    private var wheel: InterrupterWheel? = null

    fun wheelOf(items: List<WheelItem>): InterrupterWheel = wheel ?: newWheel(items).also { wheel = it }

    private fun newWheel(items: List<WheelItem>): InterrupterWheel {
        val now = LocalDateTime.now()
        val onWheel = items.ifEmpty { offeredItems(now.hour, now.dayOfWeek, emptyList()) }
        return InterrupterWheel(onWheel, weights = sliceWeights(onWheel, now.hour))
    }
}

/** Shown after a block: a wheel of things to do instead. Every way out leads to the home screen. */
class InterruptActivity : ComponentActivity() {

    private val viewModel: InterruptViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this) { goHome() }
        val reason = intent.getStringExtra(EXTRA_REASON).orEmpty()
        setContent {
            ScrollessTheme {
                InterruptScreen(reason = reason, wheel = viewModel.wheelOf(items(intent)), onLeave = ::goHome)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) finish()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        private const val EXTRA_REASON = "reason"
        private const val EXTRA_BUILT_INS = "built_ins"
        private const val EXTRA_CUSTOM = "custom"

        /** [items] are what goes on the wheel. Left empty, the screen picks the built-in list for the time of day. */
        internal fun intent(context: Context, reason: String, items: List<WheelItem> = emptyList()): Intent =
            Intent(context, InterruptActivity::class.java)
                .putExtra(EXTRA_REASON, reason)
                .putStringArrayListExtra(
                    EXTRA_BUILT_INS,
                    ArrayList(items.filterIsInstance<WheelItem.BuiltIn>().map { it.interrupter.name }),
                )
                .putStringArrayListExtra(EXTRA_CUSTOM, ArrayList(items.filterIsInstance<WheelItem.Custom>().map { it.label }))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        internal fun items(intent: Intent): List<WheelItem> {
            val builtIns = intent.getStringArrayListExtra(EXTRA_BUILT_INS).orEmpty().map { WheelItem.BuiltIn(Interrupter.valueOf(it)) }
            val custom = intent.getStringArrayListExtra(EXTRA_CUSTOM).orEmpty().map { WheelItem.Custom(it) }
            return builtIns + custom
        }
    }
}
