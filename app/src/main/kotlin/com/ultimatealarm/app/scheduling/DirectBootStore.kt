package com.ultimatealarm.app.scheduling

import android.content.Context
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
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
    private val pendingSerializer = ListSerializer(PendingDismiss.serializer())
    private val ringingListSerializer = ListSerializer(RingingRecord.serializer())
    private val wakeChecksSerializer = MapSerializer(Long.serializer(), Int.serializer())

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
        prefs.getString(KEY, null)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }.orEmpty()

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

    /** The boot whose missed rings were already handled (ADR-027); null before the first reschedule records one. */
    var lastBoot: Long?
        get() = if (prefs.contains(KEY_LAST_BOOT)) prefs.getLong(KEY_LAST_BOOT, 0) else null
        set(value) {
            val edit = prefs.edit()
            if (value == null) edit.remove(KEY_LAST_BOOT) else edit.putLong(KEY_LAST_BOOT, value)
            edit.commit()
        }

    /** Each alarm's wake-up check delay in minutes ([wakeCheckMinutes]), readable before first unlock (R-403). */
    var wakeCheckMinutes: Map<Long, Int>
        get() = prefs.getString(KEY_WAKE_CHECKS, null)?.let { decodeWakeChecks(it) } ?: emptyMap()
        set(value) {
            prefs.edit().putString(KEY_WAKE_CHECKS, json.encodeToString(wakeChecksSerializer, value)).commit()
        }

    private fun decodeWakeChecks(text: String): Map<Long, Int>? =
        runCatching { json.decodeFromString(wakeChecksSerializer, text) }.getOrNull()

    private fun decodeRinging(text: String): RingingRecord? =
        runCatching { json.decodeFromString(RingingRecord.serializer(), text) }.getOrNull()

    /** Dismissals not yet applied to their alarm (R-101); see [PendingDismiss]. */
    fun pendingDismissals(): List<PendingDismiss> = readList(KEY_PENDING_DISMISS, pendingSerializer)

    fun addPendingDismiss(dismiss: PendingDismiss) =
        mutateList(KEY_PENDING_DISMISS, pendingSerializer) { list -> list.filterNot { it.alarmId == dismiss.alarmId } + dismiss }

    fun removePendingDismissals(applied: List<PendingDismiss>) = mutateList(KEY_PENDING_DISMISS, pendingSerializer) { it - applied.toSet() }

    /** Rings that fired while another alarm was ringing, oldest first; each rings after the current one ends. */
    fun queuedRings(): List<RingingRecord> = readList(KEY_QUEUED, ringingListSerializer)

    fun enqueueRing(record: RingingRecord) = mutateList(KEY_QUEUED, ringingListSerializer) { enqueueRing(it, record) }

    /** Removes and returns the queued ring of [alarmId], if any. */
    fun claimQueuedRing(alarmId: Long): RingingRecord? {
        var claimed: RingingRecord? = null
        mutateList(KEY_QUEUED, ringingListSerializer) { queue ->
            claimed = queue.firstOrNull { it.alarmId == alarmId }
            queue.filterNot { it.alarmId == alarmId }
        }
        return claimed
    }

    private fun <T> readList(
        key: String,
        serializer: KSerializer<List<T>>,
    ): List<T> = prefs.getString(key, null)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }.orEmpty()

    private fun <T> mutateList(
        key: String,
        serializer: KSerializer<List<T>>,
        transform: (List<T>) -> List<T>,
    ) = synchronized(LOCK) {
        prefs.edit().putString(key, json.encodeToString(serializer, transform(readList(key, serializer)))).commit()
    }

    /** Runs [block] under the mirror's process-wide lock, so a cancel and a reschedule's re-arm cannot interleave. */
    fun <T> locked(block: () -> T): T = synchronized(LOCK, block)

    private companion object {
        const val PREFS = "direct_boot_mirror"
        const val KEY = "events"
        const val KEY_RINGING = "ringing"
        const val KEY_PENDING_DISMISS = "pending_dismiss"
        const val KEY_QUEUED = "queued_rings"
        const val KEY_LAST_BOOT = "last_boot"
        const val KEY_WAKE_CHECKS = "wake_checks"
        val LOCK = Any()
    }
}

/** The queue with [record] added at the end, unless its alarm is already waiting. */
fun enqueueRing(
    queue: List<RingingRecord>,
    record: RingingRecord,
): List<RingingRecord> = if (queue.any { it.alarmId == record.alarmId }) queue else queue + record

/**
 * The ring to start after [finishedId]'s ring ends: the oldest queued one of another alarm. A queue entry of the
 * alarm that just rang is left over from a claim that was not stored; ringing it again would only repeat it.
 */
fun nextQueuedRing(
    queue: List<RingingRecord>,
    finishedId: Long?,
): RingingRecord? = queue.firstOrNull { it.alarmId != finishedId }
