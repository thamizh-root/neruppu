package org.havenapp.neruppu.data.local

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class NeruppuMigrationsTest {

    @Test
    fun `migration 4 to 5 adds missing media columns`() {
        val cursor = mockk<Cursor>(relaxed = true)
        every { cursor.getColumnIndex("name") } returns 0
        every { cursor.moveToNext() } returns false
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        every { db.query("PRAGMA table_info(events)") } returns cursor

        NeruppuMigrations.MIGRATION_4_5.migrate(db)

        verify { db.execSQL("ALTER TABLE events ADD COLUMN videoUri TEXT") }
        verify { db.execSQL("ALTER TABLE events ADD COLUMN photoDeletedReason INTEGER NOT NULL DEFAULT 0") }
        verify { db.execSQL("ALTER TABLE events ADD COLUMN videoDeletedReason INTEGER NOT NULL DEFAULT 0") }
        verify { db.execSQL("ALTER TABLE events ADD COLUMN audioDeletedReason INTEGER NOT NULL DEFAULT 0") }
    }

    @Test
    fun `migration 4 to 5 skips columns that already exist`() {
        val cursor = mockk<Cursor>(relaxed = true)
        every { cursor.getColumnIndex("name") } returns 0
        every { cursor.moveToNext() } returnsMany listOf(true, true, true, true, false)
        every { cursor.getString(0) } returnsMany listOf(
            "videoUri",
            "photoDeletedReason",
            "videoDeletedReason",
            "audioDeletedReason"
        )
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        every { db.query("PRAGMA table_info(events)") } returns cursor

        NeruppuMigrations.MIGRATION_4_5.migrate(db)

        verify(exactly = 0) { db.execSQL(any()) }
    }
}
