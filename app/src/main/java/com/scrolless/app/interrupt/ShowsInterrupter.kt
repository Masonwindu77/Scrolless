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

import com.scrolless.app.core.model.BlockableApp

/** Whether a block that sends the user back shows the wheel instead of the plain message. */
internal fun showsInterrupter(app: BlockableApp, isStories: Boolean): Boolean = !isStories && app in APPS_WITH_WHEEL

internal fun wheelDelayMillis(app: BlockableApp): Long = if (app in APPS_WITH_SLOW_BACK) SLOW_BACK_MILLIS else 0L

private const val SLOW_BACK_MILLIS = 1_000L

private val APPS_WITH_SLOW_BACK = setOf(BlockableApp.SHORTS, BlockableApp.SNAPCHAT)

private val APPS_WITH_WHEEL = setOf(BlockableApp.REELS, BlockableApp.FACEBOOK, BlockableApp.SHORTS, BlockableApp.SNAPCHAT)
