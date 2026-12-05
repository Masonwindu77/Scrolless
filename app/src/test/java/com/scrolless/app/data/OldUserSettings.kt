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
package com.scrolless.app.data

import androidx.sqlite.db.SupportSQLiteDatabase

private const val COLUMNS_UP_TO_16 =
    "`id` INTEGER NOT NULL, `active_block_option` TEXT NOT NULL, `daily_limit` INTEGER NOT NULL, " +
        "`interval_allowance` INTEGER NOT NULL, `interval_length` INTEGER NOT NULL, " +
        "`interval_window_start_at` INTEGER NOT NULL, `interval_usage` INTEGER NOT NULL, " +
        "`timer_overlay_enabled` INTEGER NOT NULL, `timer_overlay_x` INTEGER NOT NULL, `timer_overlay_y` INTEGER NOT NULL, " +
        "`waiting_for_accessibility` INTEGER NOT NULL, `has_seen_accessibility_explainer` INTEGER NOT NULL, " +
        "`pause_until_at` INTEGER NOT NULL, `first_launch_at` INTEGER NOT NULL DEFAULT 0, " +
        "`has_seen_review_prompt` INTEGER NOT NULL DEFAULT 0, `review_prompt_attempt_count` INTEGER NOT NULL DEFAULT 0, " +
        "`review_prompt_last_attempt_at` INTEGER NOT NULL DEFAULT 0, `pause_duration_millis` INTEGER NOT NULL DEFAULT 300000, " +
        "`include_stories` INTEGER NOT NULL DEFAULT 0, `except_reels_sent_by_dm` INTEGER NOT NULL DEFAULT 0, " +
        "`has_seen_background_setup` INTEGER NOT NULL DEFAULT 0, `finish_current_reel` INTEGER NOT NULL DEFAULT 1"

private const val REEL_LIMIT_COLUMN_17 = "`reel_limit` INTEGER NOT NULL DEFAULT 0"

/** Swaps in the `user_settings` table as it was at [version] (14 to 17), holding one row. */
internal fun SupportSQLiteDatabase.replaceUserSettingsWithVersion(version: Int, activeOption: String = "NothingSelected") {
    val columns = listOfNotNull(COLUMNS_UP_TO_16, REEL_LIMIT_COLUMN_17.takeIf { version >= 17 }).joinToString(", ")
    execSQL("DROP TABLE user_settings")
    execSQL("CREATE TABLE user_settings ($columns, PRIMARY KEY(`id`))")
    execSQL("CREATE UNIQUE INDEX `index_user_settings_id` ON `user_settings` (`id`)")
    execSQL(
        """
        INSERT INTO user_settings (id, active_block_option, daily_limit, interval_allowance, interval_length,
            interval_window_start_at, interval_usage, timer_overlay_enabled, timer_overlay_x, timer_overlay_y,
            waiting_for_accessibility, has_seen_accessibility_explainer, pause_until_at, first_launch_at,
            has_seen_review_prompt, review_prompt_attempt_count, review_prompt_last_attempt_at, pause_duration_millis,
            include_stories, except_reels_sent_by_dm, has_seen_background_setup, finish_current_reel)
        VALUES (1, '$activeOption', 90000, 60000, 3600000, 1000, 2000, 0, 11, 12, 1, 1, 13, 14, 1, 2, 15, 16, 1, 1, 1, 0)
        """.trimIndent(),
    )
    if (version >= 17) execSQL("UPDATE user_settings SET reel_limit = 40")
}
