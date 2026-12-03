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

private val REEL_LIMIT_COLUMN = Regex(",\\s*`reel_limit`[^,)]*")

internal fun SupportSQLiteDatabase.rebuildUserSettingsWithoutReelLimit() {
    val createSql = query("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'user_settings'").use {
        it.moveToFirst()
        it.getString(0)
    }
    val columns = query("PRAGMA table_info(user_settings)").use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }
    }.filter { it != "reel_limit" }.joinToString(", ") { "`$it`" }

    execSQL("ALTER TABLE user_settings RENAME TO user_settings_v17")
    execSQL(createSql.replace(REEL_LIMIT_COLUMN, ""))
    execSQL("INSERT INTO user_settings ($columns) SELECT $columns FROM user_settings_v17")
    execSQL("DROP TABLE user_settings_v17")
    execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_user_settings_id` ON `user_settings` (`id`)")
}
