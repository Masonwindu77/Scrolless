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
import java.util.Calendar

/** Keeps one wheel, with its used spins, while the screen is open. */
internal class InterruptViewModel : ViewModel() {
    val wheel = InterrupterWheel(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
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
                InterruptScreen(reason = reason, wheel = viewModel.wheel, onLeave = ::goHome)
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

        fun intent(context: Context, reason: String): Intent = Intent(context, InterruptActivity::class.java)
            .putExtra(EXTRA_REASON, reason)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
