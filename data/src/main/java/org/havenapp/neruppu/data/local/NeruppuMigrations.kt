/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object NeruppuMigrations {
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE events ADD COLUMN uploadStatusValue INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE events ADD COLUMN uploadTarget TEXT")
            db.execSQL("ALTER TABLE events ADD COLUMN uploadedAt INTEGER")
            db.execSQL("ALTER TABLE events ADD COLUMN failureReason TEXT")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_events_upload_status ON events (uploadStatusValue)")
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE events ADD COLUMN photoDeletedReason INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE events ADD COLUMN videoDeletedReason INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE events ADD COLUMN audioDeletedReason INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            val columns = mutableSetOf<String>()
            db.query("PRAGMA table_info(events)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex >= 0) columns.add(cursor.getString(nameIndex))
                }
            }
            if ("videoUri" !in columns) db.execSQL("ALTER TABLE events ADD COLUMN videoUri TEXT")
            if ("photoDeletedReason" !in columns) db.execSQL("ALTER TABLE events ADD COLUMN photoDeletedReason INTEGER NOT NULL DEFAULT 0")
            if ("videoDeletedReason" !in columns) db.execSQL("ALTER TABLE events ADD COLUMN videoDeletedReason INTEGER NOT NULL DEFAULT 0")
            if ("audioDeletedReason" !in columns) db.execSQL("ALTER TABLE events ADD COLUMN audioDeletedReason INTEGER NOT NULL DEFAULT 0")
        }
    }
}
