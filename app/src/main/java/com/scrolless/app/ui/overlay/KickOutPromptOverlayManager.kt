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
package com.scrolless.app.ui.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.scrolless.app.R
import com.scrolless.app.designsystem.theme.timerOverlayBackgroundColor
import javax.inject.Inject
import timber.log.Timber

/**
 * A small bar shown when time runs out mid-reel, offering to leave now or after this reel. It only
 * takes touches on itself, so the reel stays usable.
 */
class KickOutPromptOverlayManager @Inject constructor() {

    private lateinit var serviceContext: Context
    private val handler = Handler(Looper.getMainLooper())
    private val autoClose = Runnable { hide() }

    /** The bar while it is on screen. */
    internal var bar: LinearLayout? = null
        private set

    fun attachServiceContext(context: Context) {
        serviceContext = context
    }

    /** Shows the bar. Closing it any way other than "Leave now" keeps waiting for the next reel. */
    fun show(onLeaveNow: () -> Unit) {
        if (!::serviceContext.isInitialized) {
            Timber.w("Kick-out prompt requested before service context was attached")
            return
        }
        hide()

        val view = LinearLayout(serviceContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
            background = GradientDrawable().apply {
                setColor(timerOverlayBackgroundColor.toArgb())
                cornerRadius = dp(24).toFloat()
            }
            addView(label(R.string.kick_out_prompt_title))
            addView(
                button(R.string.kick_out_prompt_leave_now) {
                    hide()
                    onLeaveNow()
                },
            )
            addView(button(R.string.kick_out_prompt_after_reel, ::hide))
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(BOTTOM_MARGIN_DP)
        }

        try {
            windowManager().addView(view, layoutParams)
            bar = view
            handler.postDelayed(autoClose, AUTO_CLOSE_MILLIS)
        } catch (e: Exception) {
            Timber.e(e, "Failed to show kick-out prompt")
        }
    }

    fun hide() {
        handler.removeCallbacks(autoClose)
        val view = bar ?: return
        bar = null
        try {
            windowManager().removeView(view)
        } catch (e: Exception) {
            Timber.e(e, "Failed to remove kick-out prompt")
        }
    }

    private fun windowManager() = serviceContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private fun label(textId: Int) = TextView(serviceContext).apply {
        setText(textId)
        textSize = 16f // sp
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER_VERTICAL
        minHeight = dp(48)
        setPadding(dp(10), dp(8), dp(10), dp(8))
    }

    private fun button(textId: Int, onClick: () -> Unit) = label(textId).apply {
        typeface = Typeface.DEFAULT_BOLD
        setOnClickListener { onClick() }
    }

    private fun dp(value: Int): Int = (value * serviceContext.resources.displayMetrics.density).toInt()

    private companion object {
        const val AUTO_CLOSE_MILLIS = 5_000L

        /** Keeps the bar above the navigation bar and the reel's caption. */
        const val BOTTOM_MARGIN_DP = 96
    }
}
