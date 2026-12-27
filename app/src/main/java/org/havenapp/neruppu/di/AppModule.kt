/*
 * Copyright (C) 2026 thamizh-root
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

package org.havenapp.neruppu.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.havenapp.neruppu.data.camera.CameraManager
import org.havenapp.neruppu.data.local.AlertTargetStore
import org.havenapp.neruppu.data.local.DeletePasswordStore
import org.havenapp.neruppu.data.local.dao.EventDao
import org.havenapp.neruppu.data.local.NeruppuDatabase
import org.havenapp.neruppu.data.matrix.MatrixAlertTransport
import org.havenapp.neruppu.data.repository.MediaUploadRepositoryImpl
import org.havenapp.neruppu.data.repository.SensorRepositoryImpl
import org.havenapp.neruppu.data.telegram.TelegramAlertTransport
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import org.havenapp.neruppu.domain.repository.DeletePasswordRepository
import org.havenapp.neruppu.domain.repository.MediaUploadRepository
import org.havenapp.neruppu.domain.repository.SensorRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideCameraManager(@ApplicationContext context: Context): CameraManager {
        return CameraManager(context)
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NeruppuDatabase {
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
                if ("videoUri" !in columns) {
                    db.execSQL("ALTER TABLE events ADD COLUMN videoUri TEXT")
                }
                if ("photoDeletedReason" !in columns) {
                    db.execSQL("ALTER TABLE events ADD COLUMN photoDeletedReason INTEGER NOT NULL DEFAULT 0")
                }
                if ("videoDeletedReason" !in columns) {
                    db.execSQL("ALTER TABLE events ADD COLUMN videoDeletedReason INTEGER NOT NULL DEFAULT 0")
                }
                if ("audioDeletedReason" !in columns) {
                    db.execSQL("ALTER TABLE events ADD COLUMN audioDeletedReason INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        return Room.databaseBuilder(
            context,
            NeruppuDatabase::class.java,
            "neruppu_db"
        )
        .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
        .build()
    }

    @Provides
    @Singleton
    fun provideEventDao(db: NeruppuDatabase): EventDao {
        return db.eventDao
    }

    @Provides
    @Singleton
    fun provideSensorRepository(
        @ApplicationContext context: Context,
        eventDao: EventDao
    ): SensorRepository {
        return SensorRepositoryImpl(context, eventDao)
    }

    @Provides
    @Singleton
    fun provideAlertTargetRepository(
        @ApplicationContext context: Context
    ): AlertTargetRepository {
        return AlertTargetStore(context)
    }

    @Provides
    @Singleton
    fun provideMediaUploadRepository(
        @ApplicationContext context: Context,
        sensorRepository: SensorRepository,
        alertTargetRepository: AlertTargetRepository,
        telegramTransport: TelegramAlertTransport,
        matrixTransport: MatrixAlertTransport
    ): MediaUploadRepository {
        return MediaUploadRepositoryImpl(
            context = context,
            sensorRepository = sensorRepository,
            alertTargetRepository = alertTargetRepository,
            telegramTransport = telegramTransport,
            matrixTransport = matrixTransport
        )
    }

    @Provides
    @Singleton
    fun provideDeletePasswordRepository(
        @ApplicationContext context: Context
    ): DeletePasswordRepository {
        return DeletePasswordStore(context)
    }
}
