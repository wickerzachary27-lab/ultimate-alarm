package com.ultimatealarm.app.di

import android.content.Context
import androidx.room.Room
import com.ultimatealarm.app.data.AlarmDao
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.data.AppDatabase
import com.ultimatealarm.app.data.SettingsStore
import com.ultimatealarm.app.data.StatsDao
import com.ultimatealarm.app.data.StatsRecorder
import com.ultimatealarm.app.scheduling.AlarmCoordinator
import com.ultimatealarm.app.scheduling.AlarmScheduler
import com.ultimatealarm.app.scheduling.AndroidAlarmScheduler
import com.ultimatealarm.app.scheduling.BootId
import com.ultimatealarm.app.scheduling.DirectBootStore
import com.ultimatealarm.app.surfaces.NextAlarmSurfaces
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides fun alarmDao(db: AppDatabase): AlarmDao = db.alarmDao()

    @Provides fun statsDao(db: AppDatabase): StatsDao = db.statsDao()

    @Provides @Singleton
    fun repository(dao: AlarmDao): AlarmRepository = AlarmRepository(dao)

    @Provides @Singleton
    fun stats(dao: StatsDao): StatsRecorder = StatsRecorder(dao)

    @Provides @Singleton
    fun scheduler(
        @ApplicationContext context: Context,
    ): AlarmScheduler = AndroidAlarmScheduler(context)

    @Provides @Singleton
    fun mirror(
        @ApplicationContext context: Context,
    ): DirectBootStore = DirectBootStore(context)

    /** System clock in the device's *current* zone, read on every call so zone changes apply (R-107). */
    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides @Singleton
    fun coordinator(
        @ApplicationContext context: Context,
        repo: AlarmRepository,
        scheduler: AlarmScheduler,
        mirror: DirectBootStore,
        clock: javax.inject.Provider<Clock>,
        settings: javax.inject.Provider<SettingsStore>,
    ): AlarmCoordinator =
        AlarmCoordinator(
            repo,
            scheduler,
            mirror,
            clockProvider = { clock.get() },
            bedtimeSleepMinutes = { settings.get().bedtimeSleepMinutesOrNull() },
            onChanged = { NextAlarmSurfaces.refresh(context) },
            bootId = { BootId.current(context) },
        )

    @Provides @Singleton
    fun settings(
        @ApplicationContext context: Context,
    ): SettingsStore = SettingsStore(context)
}
