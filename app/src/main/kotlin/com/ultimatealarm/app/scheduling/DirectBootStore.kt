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

/** The ring in progress, kept so a restarted service can resume it (ADR-021). */
@Serializable
data class RingingRecord(
    val alarmId: Long,
    val kind: AlarmEventKind,
    val startedAtMillis: Long,
    val eventId: Long? = null,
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

    fun write(events: List<MirroredEvent>) = mutate { events }

    /**
     * Atomic read-modify-write. Several components keep their own instance (service, receivers, coordinator),
     * so the lock is process-wide; without it a concurrent upsert and reschedule could drop each other's events.
     */
    fun mutate(transform: (List<MirroredEvent>) -> List<MirroredEvent>) =
        synchronized(LOCK) {
            prefs.edit().putString(KEY, json.encodeToString(serializer, transform(read()))).commit()
        }

    fun read(): List<MirroredEvent> =
        prefs.getString(KEY, null)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() } ?: emptyList()

    fun upsert(event: MirroredEvent) {
        mutate { events -> events.filterNot { it.alarmId == event.alarmId && it.kind == event.kind } + event }
    }

    fun remove(
        alarmId: Long,
        kind: AlarmEventKind,
    ) {
        mutate { events -> events.filterNot { it.alarmId == alarmId && it.kind == kind } }
    }

    /**
     * The event that is ringing right now, if any. A sticky restart of the ringing service gets a null intent;
     * this record lets it ring the right alarm (and later disable a one-shot) instead of an anonymous one.
     */
    var ringing: RingingRecord?
        get() = prefs.getString(KEY_RINGING, null)?.let { decodeRinging(it) }
        set(value) {
            val edit = prefs.edit()
            if (value == null) {
                edit.remove(KEY_RINGING)
            } else {
                edit.putString(KEY_RINGING, json.encodeToString(RingingRecord.serializer(), value))
            }
            edit.commit()
        }

    private fun decodeRinging(text: String): RingingRecord? =
        runCatching { json.decodeFromString(RingingRecord.serializer(), text) }.getOrNull()

    /** Runs [block] under the mirror's process-wide lock, so a cancel and a reschedule's re-arm cannot interleave. */
    fun <T> locked(block: () -> T): T = synchronized(LOCK, block)

    private companion object {
        const val PREFS = "direct_boot_mirror"
        const val KEY = "events"
        const val KEY_RINGING = "ringing"
        val LOCK = Any()
    }
}
