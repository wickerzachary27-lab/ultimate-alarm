package com.ultimatealarm.app.data

import com.ultimatealarm.domain.model.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Alarm persistence. Every write is followed by a reschedule by [com.ultimatealarm.app.scheduling.AlarmCoordinator]. */
class AlarmRepository(
    private val dao: AlarmDao,
) {
    fun observe(): Flow<List<Alarm>> = dao.observeAll().map { list -> list.map(AlarmMapper::toDomain) }

    suspend fun all(): List<Alarm> = dao.all().map(AlarmMapper::toDomain)

    suspend fun get(id: Long): Alarm? = dao.byId(id)?.let(AlarmMapper::toDomain)

    suspend fun save(alarm: Alarm): Long =
        if (alarm.id == 0L) dao.insert(AlarmMapper.toEntity(alarm)) else alarm.id.also { dao.update(AlarmMapper.toEntity(alarm)) }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun replaceAll(alarms: List<Alarm>) {
        dao.deleteAll()
        alarms.forEach { dao.insert(AlarmMapper.toEntity(it.copy(id = 0))) }
    }
}
