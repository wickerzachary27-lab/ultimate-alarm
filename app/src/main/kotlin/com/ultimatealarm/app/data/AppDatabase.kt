package com.ultimatealarm.app.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [AlarmEntity::class, WakeEventEntity::class, ColorHistoryEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    abstract fun statsDao(): StatsDao

    companion object {
        const val NAME: String = "ultimate-alarm.db"
    }
}
