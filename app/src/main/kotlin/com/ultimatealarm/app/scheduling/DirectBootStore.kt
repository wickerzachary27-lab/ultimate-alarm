package com.ultimatealarm.app.scheduling

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** A scheduled event mirrored into device-protected storage (R-122). */
@Serializable
data class MirroredEvent(
    val alarmId: Long,
    val atMillis: Long,
    val kind: AlarmEventKind,
    val label: String = "",
)

/**
 * Device-protected mirror of upcoming events so they can be re-armed on LOCKED_BOOT_COMPLETED,
 * before the credential-encrypted Room database is available.
 */
class DirectBootStore(
    context: Context,
) {
    private val prefs = context.createDeviceProtectedStorageContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val serializer = ListSerializer(MirroredEvent.serializer())
    private val json = Json { ignoreUnknownKeys = true }

    fun write(events: List<MirroredEvent>) {
        prefs.edit().putString(KEY, json.encodeToString(serializer, events)).apply()
    }

    fun read(): List<MirroredEvent> =
        prefs.getString(KEY, null)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() } ?: emptyList()

    fun upsert(event: MirroredEvent) {
        write(read().filterNot { it.alarmId == event.alarmId && it.kind == event.kind } + event)
    }

    fun remove(
        alarmId: Long,
        kind: AlarmEventKind,
    ) {
        write(read().filterNot { it.alarmId == alarmId && it.kind == kind })
    }

    private companion object {
        const val PREFS = "direct_boot_mirror"
        const val KEY = "events"
    }
}
